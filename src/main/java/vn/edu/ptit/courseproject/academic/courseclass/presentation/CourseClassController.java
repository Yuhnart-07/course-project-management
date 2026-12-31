package vn.edu.ptit.courseproject.academic.courseclass.presentation;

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
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.academic.course.application.CourseService;
import vn.edu.ptit.courseproject.academic.courseclass.application.CourseClassService;
import vn.edu.ptit.courseproject.academic.courseclass.application.dto.CourseClassCommand;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassSummary;
import vn.edu.ptit.courseproject.academic.courseclass.presentation.form.CourseClassForm;
import vn.edu.ptit.courseproject.academic.semester.application.SemesterService;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.pagination.PageRequest;
import vn.edu.ptit.courseproject.shared.pagination.PageResult;
import vn.edu.ptit.courseproject.shared.web.PageLinks;
import vn.edu.ptit.courseproject.shared.web.PageShell;

@NullMarked
@Controller
@Conditional(AcademicDatabaseCondition.class)
@RequestMapping(AcademicAdminNavigation.CLASSES_PATH)
public class CourseClassController {
    private static final int PAGE_SIZE = 20;

    private final CourseClassService service;
    private final CourseService courseService;
    private final SemesterService semesterService;

    public CourseClassController(
            CourseClassService service,
            CourseService courseService,
            SemesterService semesterService) {
        this.service = service;
        this.courseService = courseService;
        this.semesterService = semesterService;
    }

    @GetMapping
    public String list(
            @RequestParam(name = "semesterId", required = false) @Nullable Long semesterId,
            @RequestParam(name = "page", defaultValue = "0") int page,
            Model model) {
        AccountRecord admin = service.requireAdmin();
        PageRequest pageRequest = new PageRequest(Math.max(page, 0), PAGE_SIZE, null, true);
        PageResult<CourseClassSummary> result = service.list(semesterId, pageRequest);

        model.addAttribute("shell", AcademicAdminNavigation.adminShell(
                admin,
                AcademicAdminNavigation.CLASSES_PATH,
                List.of(new PageShell.Link("Lớp học phần", null, null))));
        model.addAttribute("classes", result.items());
        model.addAttribute("paging", PageLinks.of(pageRequest, result, p -> buildListUrl(semesterId, p)));
        model.addAttribute("selectedSemesterId", semesterId == null ? "" : semesterId.toString());
        model.addAttribute("semesterFilterOptions", semesterOptions(true));
        model.addAttribute("basePath", AcademicAdminNavigation.CLASSES_PATH);
        return "academic/course-class/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        AccountRecord admin = service.requireAdmin();
        populateForm(model, admin, null, null, new CourseClassForm(null, null, null), Map.of());
        return "academic/course-class/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        AccountRecord admin = service.requireAdmin();
        CourseClassSummary existing = service.get(id);
        if (existing.status() == ClassStatus.CLOSED) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        populateForm(model, admin, id, existing,
                new CourseClassForm(existing.code(), existing.courseId(), existing.semesterId()),
                Map.of());
        return "academic/course-class/form";
    }

    @PostMapping
    public String create(
            @ModelAttribute CourseClassForm form,
            BindingResult binding,
            Model model,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes) {
        return save(null, form, binding, model, response, redirectAttributes);
    }

    @PostMapping("/{id}")
    public String update(
            @PathVariable Long id,
            @ModelAttribute CourseClassForm form,
            BindingResult binding,
            Model model,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes) {
        return save(id, form, binding, model, response, redirectAttributes);
    }

    private String save(
            @Nullable Long id,
            CourseClassForm form,
            BindingResult binding,
            Model model,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes) {
        AccountRecord admin = service.requireAdmin();
        CourseClassSummary existing = id == null ? null : service.get(id);
        if (existing != null && existing.status() == ClassStatus.CLOSED) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        Map<String, String> errors = new LinkedHashMap<>();
        binding.getFieldErrors().forEach(err -> errors.put(err.getField(), "Giá trị không hợp lệ."));
        if (errors.isEmpty()) {
            try {
                var command = new CourseClassCommand(form.code(), form.courseId(), form.semesterId());
                if (id == null) {
                    service.create(command);
                    redirectAttributes.addFlashAttribute("statusMessage", "Đã tạo lớp học phần ở trạng thái Chuẩn bị.");
                } else {
                    service.update(id, command);
                    redirectAttributes.addFlashAttribute("statusMessage", "Đã cập nhật lớp học phần thành công.");
                }
                return "redirect:" + AcademicAdminNavigation.CLASSES_PATH;
            } catch (FieldValidationException ex) {
                errors.putAll(ex.fieldErrors());
            } catch (DataIntegrityViolationException ex) {
                if (!isDuplicateCode(ex)) {
                    throw ex;
                }
                errors.put("code", "Mã lớp học phần đã tồn tại.");
            }
        }
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        populateForm(model, admin, id, existing, form, errors);
        return "academic/course-class/form";
    }

    private void populateForm(
            Model model,
            AccountRecord admin,
            @Nullable Long id,
            @Nullable CourseClassSummary existing,
            CourseClassForm form,
            Map<String, String> errors) {
        String heading = id == null ? "Thêm lớp học phần" : "Cập nhật lớp học phần";
        model.addAttribute("shell", AcademicAdminNavigation.adminShell(
                admin,
                AcademicAdminNavigation.CLASSES_PATH,
                List.of(
                        new PageShell.Link("Lớp học phần", AcademicAdminNavigation.CLASSES_PATH, null),
                        new PageShell.Link(heading, null, null))));
        model.addAttribute("heading", heading);
        model.addAttribute("submitPath", id == null
                ? AcademicAdminNavigation.CLASSES_PATH
                : AcademicAdminNavigation.CLASSES_PATH + "/" + id);
        model.addAttribute("basePath", AcademicAdminNavigation.CLASSES_PATH);
        model.addAttribute("form", form);
        model.addAttribute("errors", errors);
        model.addAttribute("courseOptions", courseOptions(existing));
        model.addAttribute("semesterOptions", semesterOptions(false));
        model.addAttribute("canEditCatalog", existing == null || existing.status() == ClassStatus.PREPARING);
    }

    private Map<String, String> courseOptions(@Nullable CourseClassSummary existing) {
        Map<String, String> options = new LinkedHashMap<>();
        options.put("", "-- Chọn môn học --");
        var courses = existing == null ? courseService.listAllActive() : courseService.listAll();
        for (var course : courses) {
            if (course.active() || (existing != null && existing.courseId().equals(course.id()))) {
                options.put(course.id().toString(), course.code() + " · " + course.name());
            }
        }
        return options;
    }

    private Map<String, String> semesterOptions(boolean forFilter) {
        Map<String, String> options = new LinkedHashMap<>();
        options.put("", forFilter ? "Tất cả học kỳ" : "-- Chọn học kỳ --");
        for (var semester : semesterService.listAll()) {
            options.put(semester.id().toString(), semester.code() + " · " + semester.name());
        }
        return options;
    }

    private static String buildListUrl(@Nullable Long semesterId, int page) {
        var sb = new StringBuilder(AcademicAdminNavigation.CLASSES_PATH).append("?page=").append(page);
        if (semesterId != null) {
            sb.append("&semesterId=").append(semesterId);
        }
        return sb.toString();
    }

    private static boolean isDuplicateCode(DataIntegrityViolationException failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException c && "uq_course_classes_code".equals(c.getConstraintName())) {
                return true;
            }
        }
        return false;
    }
}
