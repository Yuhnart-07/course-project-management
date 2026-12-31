package vn.edu.ptit.courseproject.academic.course.presentation;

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
import vn.edu.ptit.courseproject.academic.course.application.CourseService;
import vn.edu.ptit.courseproject.academic.course.application.dto.CourseCommand;
import vn.edu.ptit.courseproject.academic.course.domain.Course;
import vn.edu.ptit.courseproject.academic.course.presentation.form.CourseForm;
import vn.edu.ptit.courseproject.shared.pagination.PageRequest;
import vn.edu.ptit.courseproject.shared.pagination.PageResult;
import vn.edu.ptit.courseproject.shared.web.PageLinks;
import vn.edu.ptit.courseproject.shared.web.PageShell;

@NullMarked
@Controller
@Conditional(AcademicDatabaseCondition.class)
@RequestMapping(AcademicAdminNavigation.COURSES_PATH)
public class CourseController {
    private static final int PAGE_SIZE = 20;

    private final CourseService service;

    public CourseController(CourseService service) {
        this.service = service;
    }

    @GetMapping
    public String list(@RequestParam(name = "page", defaultValue = "0") int page, Model model) {
        AccountRecord admin = service.requireAdmin();
        PageRequest pageRequest = new PageRequest(Math.max(page, 0), PAGE_SIZE, null, true);
        PageResult<Course> result = service.list(pageRequest);
        model.addAttribute("shell", AcademicAdminNavigation.adminShell(
                admin,
                AcademicAdminNavigation.COURSES_PATH,
                List.of(new PageShell.Link("Môn học", null, null))));
        model.addAttribute("courses", result.items());
        model.addAttribute("paging", PageLinks.of(pageRequest, result, p -> AcademicAdminNavigation.COURSES_PATH + "?page=" + p));
        model.addAttribute("basePath", AcademicAdminNavigation.COURSES_PATH);
        return "academic/course/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        AccountRecord admin = service.requireAdmin();
        populateForm(model, admin, null, new CourseForm(null, null), Map.of());
        return "academic/course/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        AccountRecord admin = service.requireAdmin();
        Course course = service.get(id);
        populateForm(model, admin, id, new CourseForm(course.code(), course.name()), Map.of());
        return "academic/course/form";
    }

    @PostMapping
    public String create(
            @ModelAttribute CourseForm form,
            BindingResult binding,
            Model model,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes) {
        return save(null, form, model, response, redirectAttributes);
    }

    @PostMapping("/{id}")
    public String update(
            @PathVariable Long id,
            @ModelAttribute CourseForm form,
            BindingResult binding,
            Model model,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes) {
        return save(id, form, model, response, redirectAttributes);
    }

    @PostMapping("/{id}/deactivate")
    public String deactivate(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        service.setActive(id, false);
        redirectAttributes.addFlashAttribute("statusMessage", "Đã ngừng kích hoạt môn học.");
        return "redirect:" + AcademicAdminNavigation.COURSES_PATH;
    }

    @PostMapping("/{id}/activate")
    public String activate(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        service.setActive(id, true);
        redirectAttributes.addFlashAttribute("statusMessage", "Đã kích hoạt lại môn học.");
        return "redirect:" + AcademicAdminNavigation.COURSES_PATH;
    }

    private String save(
            @Nullable Long id,
            CourseForm form,
            Model model,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes) {
        AccountRecord admin = service.requireAdmin();
        if (id != null) {
            service.get(id);
        }
        Map<String, String> errors = new LinkedHashMap<>();
        try {
            var command = new CourseCommand(form.code(), form.name());
            if (id == null) {
                service.create(command);
                redirectAttributes.addFlashAttribute("statusMessage", "Đã tạo môn học thành công.");
            } else {
                service.update(id, command);
                redirectAttributes.addFlashAttribute("statusMessage", "Đã cập nhật môn học thành công.");
            }
            return "redirect:" + AcademicAdminNavigation.COURSES_PATH;
        } catch (FieldValidationException ex) {
            errors.putAll(ex.fieldErrors());
        } catch (DataIntegrityViolationException ex) {
            if (!isDuplicateCode(ex)) {
                throw ex;
            }
            errors.put("code", "Mã môn học đã tồn tại.");
        }
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        populateForm(model, admin, id, form, errors);
        return "academic/course/form";
    }

    private static void populateForm(
            Model model,
            AccountRecord admin,
            @Nullable Long id,
            CourseForm form,
            Map<String, String> errors) {
        String heading = id == null ? "Thêm môn học" : "Cập nhật môn học";
        model.addAttribute("shell", AcademicAdminNavigation.adminShell(
                admin,
                AcademicAdminNavigation.COURSES_PATH,
                List.of(
                        new PageShell.Link("Môn học", AcademicAdminNavigation.COURSES_PATH, null),
                        new PageShell.Link(heading, null, null))));
        model.addAttribute("heading", heading);
        model.addAttribute("submitPath", id == null
                ? AcademicAdminNavigation.COURSES_PATH
                : AcademicAdminNavigation.COURSES_PATH + "/" + id);
        model.addAttribute("basePath", AcademicAdminNavigation.COURSES_PATH);
        model.addAttribute("form", form);
        model.addAttribute("errors", errors);
    }

    private static boolean isDuplicateCode(DataIntegrityViolationException failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException c && "uq_courses_code".equals(c.getConstraintName())) {
                return true;
            }
        }
        return false;
    }
}
