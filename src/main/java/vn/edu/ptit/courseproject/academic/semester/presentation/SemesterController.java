package vn.edu.ptit.courseproject.academic.semester.presentation;

import jakarta.servlet.http.HttpServletResponse;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.hibernate.exception.ConstraintViolationException;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.edu.ptit.courseproject.academic.account.application.dto.FieldValidationException;
import vn.edu.ptit.courseproject.academic.account.presentation.AcademicAdminNavigation;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.semester.application.SemesterService;
import vn.edu.ptit.courseproject.academic.semester.application.dto.SemesterCommand;
import vn.edu.ptit.courseproject.academic.semester.domain.Semester;
import vn.edu.ptit.courseproject.academic.semester.presentation.form.SemesterForm;
import vn.edu.ptit.courseproject.shared.pagination.PageRequest;
import vn.edu.ptit.courseproject.shared.pagination.PageResult;
import vn.edu.ptit.courseproject.shared.web.PageLinks;
import vn.edu.ptit.courseproject.shared.web.PageShell;

@NullMarked
@Controller
@Conditional(AcademicDatabaseCondition.class)
@RequestMapping(AcademicAdminNavigation.SEMESTERS_PATH)
public class SemesterController {
    private static final int PAGE_SIZE = 20;

    private final SemesterService service;

    public SemesterController(SemesterService service) {
        this.service = service;
    }

    @GetMapping
    public String list(@RequestParam(name = "page", defaultValue = "0") int page, Model model) {
        AccountRecord admin = service.requireAdmin();
        PageRequest pageRequest = new PageRequest(Math.max(page, 0), PAGE_SIZE, null, true);
        PageResult<Semester> result = service.list(pageRequest);
        model.addAttribute("shell", AcademicAdminNavigation.adminShell(
                admin,
                AcademicAdminNavigation.SEMESTERS_PATH,
                List.of(new PageShell.Link("Học kỳ", null, null))));
        model.addAttribute("semesters", result.items());
        model.addAttribute("paging", PageLinks.of(pageRequest, result, p -> AcademicAdminNavigation.SEMESTERS_PATH + "?page=" + p));
        model.addAttribute("basePath", AcademicAdminNavigation.SEMESTERS_PATH);
        return "academic/semester/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        AccountRecord admin = service.requireAdmin();
        populateForm(model, admin, null, new SemesterForm(null, null, null, null), Map.of());
        return "academic/semester/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        AccountRecord admin = service.requireAdmin();
        Semester semester = service.get(id);
        populateForm(model, admin, id,
                new SemesterForm(semester.code(), semester.name(), semester.startsOn(), semester.endsOn()),
                Map.of());
        return "academic/semester/form";
    }

    @PostMapping
    public String create(
            @ModelAttribute SemesterForm form,
            BindingResult binding,
            Model model,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes) {
        return save(null, form, binding, model, response, redirectAttributes);
    }

    @PostMapping("/{id}")
    public String update(
            @PathVariable Long id,
            @ModelAttribute SemesterForm form,
            BindingResult binding,
            Model model,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes) {
        return save(id, form, binding, model, response, redirectAttributes);
    }

    private String save(
            @Nullable Long id,
            SemesterForm form,
            BindingResult binding,
            Model model,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes) {
        AccountRecord admin = service.requireAdmin();
        if (id != null) {
            service.get(id);
        }
        Map<String, String> errors = new LinkedHashMap<>();
        binding.getFieldErrors().forEach(err -> errors.put(err.getField(), "Giá trị không hợp lệ."));
        if (errors.isEmpty()) {
            try {
                var command = new SemesterCommand(form.code(), form.name(), form.startsOn(), form.endsOn());
                if (id == null) {
                    service.create(command);
                    redirectAttributes.addFlashAttribute("statusMessage", "Đã tạo học kỳ thành công.");
                } else {
                    service.update(id, command);
                    redirectAttributes.addFlashAttribute("statusMessage", "Đã cập nhật học kỳ thành công.");
                }
                return "redirect:" + AcademicAdminNavigation.SEMESTERS_PATH;
            } catch (FieldValidationException ex) {
                errors.putAll(ex.fieldErrors());
            } catch (DataIntegrityViolationException ex) {
                if (!isDuplicateCode(ex)) {
                    throw ex;
                }
                errors.put("code", "Mã học kỳ đã tồn tại.");
            }
        }
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        populateForm(model, admin, id, form, errors);
        return "academic/semester/form";
    }

    private static void populateForm(
            Model model,
            AccountRecord admin,
            @Nullable Long id,
            SemesterForm form,
            Map<String, String> errors) {
        String heading = id == null ? "Thêm học kỳ" : "Cập nhật học kỳ";
        model.addAttribute("shell", AcademicAdminNavigation.adminShell(
                admin,
                AcademicAdminNavigation.SEMESTERS_PATH,
                List.of(
                        new PageShell.Link("Học kỳ", AcademicAdminNavigation.SEMESTERS_PATH, null),
                        new PageShell.Link(heading, null, null))));
        model.addAttribute("heading", heading);
        model.addAttribute("submitPath", id == null
                ? AcademicAdminNavigation.SEMESTERS_PATH
                : AcademicAdminNavigation.SEMESTERS_PATH + "/" + id);
        model.addAttribute("basePath", AcademicAdminNavigation.SEMESTERS_PATH);
        model.addAttribute("form", form);
        model.addAttribute("errors", errors);
    }

    private static boolean isDuplicateCode(DataIntegrityViolationException failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException c && "uq_semesters_code".equals(c.getConstraintName())) {
                return true;
            }
        }
        return false;
    }
}
