package vn.edu.ptit.courseproject.academic.courseclass.presentation;

import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.edu.ptit.courseproject.academic.account.application.dto.FieldValidationException;
import vn.edu.ptit.courseproject.academic.account.presentation.AcademicAdminNavigation;
import vn.edu.ptit.courseproject.academic.account.presentation.AcademicFormatters;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.courseclass.application.ClassLifecycleService;
import vn.edu.ptit.courseproject.academic.courseclass.application.dto.ActivationResult;
import vn.edu.ptit.courseproject.academic.courseclass.application.dto.ClassPolicyCommand;
import vn.edu.ptit.courseproject.academic.courseclass.application.dto.LifecycleBlockException;
import vn.edu.ptit.courseproject.academic.courseclass.application.dto.OpenRegistrationResult;
import vn.edu.ptit.courseproject.academic.courseclass.application.dto.PlanAdjustmentCommand;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassDetail;
import vn.edu.ptit.courseproject.academic.courseclass.presentation.form.ClassPolicyForm;
import vn.edu.ptit.courseproject.academic.courseclass.presentation.form.PlanAdjustmentForm;
import vn.edu.ptit.courseproject.shared.web.PageShell;

@NullMarked
@Controller
@Conditional(AcademicDatabaseCondition.class)
@RequestMapping("/classes/{classId}/lifecycle")
public class ClassLifecycleController {
    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter LOCAL_INPUT_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private final ClassLifecycleService service;

    public ClassLifecycleController(ClassLifecycleService service) {
        this.service = service;
    }

    @GetMapping
    public String view(@PathVariable Long classId, Model model) {
        AccountRecord actor = service.requireAdminOrCoordinator(classId);
        CourseClassDetail detail = service.getDetail(classId);
        populate(model, actor, detail, toPolicyForm(detail), toPlanForm(detail), Map.of(), List.of());
        return "academic/course-class/lifecycle";
    }

    @PostMapping("/policy")
    public String configurePolicy(
            @PathVariable Long classId,
            @ModelAttribute ClassPolicyForm form,
            BindingResult binding,
            Model model,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes) {
        AccountRecord actor = service.requireCoordinator(classId);
        Map<String, String> errors = new LinkedHashMap<>();
        binding.getFieldErrors().forEach(err -> errors.put(err.getField(), "Giá trị không hợp lệ."));
        Instant opensAt = parseDateTime("registrationOpensAt", form.registrationOpensAt(), errors);
        Instant dueAt = parseDateTime("registrationDueAt", form.registrationDueAt(), errors);
        Instant resubAt = parseDateTime("resubmissionDueAt", form.resubmissionDueAt(), errors);
        Instant reviewAt = parseDateTime("reviewDueAt", form.reviewDueAt(), errors);
        Duration resend = null;
        if (form.resendDurationHours() != null) {
            if (form.resendDurationHours() <= 0 || form.resendDurationHours() > 8760L) {
                errors.put("resendDurationHours", "Thời lượng gửi lại phải từ 1 đến 8.760 giờ.");
            } else {
                resend = Duration.ofHours(form.resendDurationHours());
            }
        }

        if (errors.isEmpty()) {
            try {
                service.configurePolicy(classId, new ClassPolicyCommand(
                        form.minMembers(), form.maxMembers(),
                        opensAt, dueAt, resubAt, reviewAt, null, null, resend));
                redirectAttributes.addFlashAttribute("statusMessage", "Đã lưu cấu hình sĩ số và lịch đăng ký.");
                return "redirect:/classes/" + classId + "/lifecycle";
            } catch (FieldValidationException ex) {
                errors.putAll(ex.fieldErrors());
            }
        }
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        CourseClassDetail detail = service.getDetail(classId);
        populate(model, actor, detail, form, toPlanForm(detail), errors, List.of());
        return "academic/course-class/lifecycle";
    }

    @PostMapping("/activate")
    public String activate(
            @PathVariable Long classId,
            Model model,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes) {
        AccountRecord actor = service.requireCoordinator(classId);
        try {
            ActivationResult result = service.activateClass(classId);
            String msg = "Đã đưa lớp vào trạng thái Đang hoạt động.";
            if (!result.warnings().isEmpty()) {
                msg += " Cảnh báo: " + String.join(" ", result.warnings());
            }
            redirectAttributes.addFlashAttribute("statusMessage", msg);
            return "redirect:/classes/" + classId + "/lifecycle";
        } catch (LifecycleBlockException ex) {
            response.setStatus(HttpServletResponse.SC_CONFLICT);
            CourseClassDetail detail = service.getDetail(classId);
            populate(model, actor, detail, toPolicyForm(detail), toPlanForm(detail), Map.of(), ex.blockers());
            return "academic/course-class/lifecycle";
        }
    }

    @PostMapping("/open-registration")
    public String openRegistration(
            @PathVariable Long classId,
            Model model,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes) {
        AccountRecord actor = service.requireAdminOrCoordinator(classId);
        OpenRegistrationResult result = service.openRegistration(classId);
        if (result.opened()) {
            redirectAttributes.addFlashAttribute("statusMessage",
                    "Đã mở đăng ký thực tế, khóa cấu hình sĩ số và khóa trọng số đánh giá.");
            return "redirect:/classes/" + classId + "/lifecycle";
        }
        response.setStatus(HttpServletResponse.SC_CONFLICT);
        CourseClassDetail detail = service.getDetail(classId);
        populate(model, actor, detail, toPolicyForm(detail), toPlanForm(detail), Map.of(), result.blockers());
        return "academic/course-class/lifecycle";
    }

    @PostMapping("/plan-adjustment-request")
    public String requestAdjustment(@PathVariable Long classId,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "") String reason,
            Model model, HttpServletResponse response, RedirectAttributes redirect) {
        AccountRecord actor = service.requireCoordinator(classId);
        try {
            service.recordPlanAdjustmentRequest(classId, null, reason);
            redirect.addFlashAttribute("statusMessage", "Đề nghị điều chỉnh kế hoạch đang chờ Phòng Giáo vụ xử lý.");
            return "redirect:/classes/" + classId + "/lifecycle";
        } catch (FieldValidationException ex) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            CourseClassDetail detail = service.getDetail(classId);
            populate(model, actor, detail, toPolicyForm(detail), toPlanForm(detail), ex.fieldErrors(), List.of());
            model.addAttribute("requestReason", reason);
            return "academic/course-class/lifecycle";
        }
    }

    @PostMapping("/plan-adjustment")
    public String adjustPlan(
            @PathVariable Long classId,
            @ModelAttribute PlanAdjustmentForm form,
            BindingResult binding,
            Model model,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes) {
        AccountRecord actor = service.requireAdmin();
        Map<String, String> errors = new LinkedHashMap<>();
        binding.getFieldErrors().forEach(err -> errors.put(err.getField(), "Giá trị không hợp lệ."));
        Instant planStart = parseDateTime("planStartsAt", form.planStartsAt(), errors);
        Instant planEnd = parseDateTime("planEndsAt", form.planEndsAt(), errors);
        Instant opensAt = parseDateTime("registrationOpensAt", form.registrationOpensAt(), errors);
        Instant dueAt = parseDateTime("registrationDueAt", form.registrationDueAt(), errors);
        Instant resubAt = parseDateTime("resubmissionDueAt", form.resubmissionDueAt(), errors);
        Instant reviewAt = parseDateTime("reviewDueAt", form.reviewDueAt(), errors);

        if (errors.isEmpty()) {
            try {
                service.adjustPlanByException(classId, new PlanAdjustmentCommand(
                        planStart, planEnd, opensAt, dueAt, resubAt, reviewAt,
                        Boolean.TRUE.equals(form.rescheduleUnopenedRegistration()),
                        form.exceptionId(), form.projectId(), form.reason()));
                redirectAttributes.addFlashAttribute("statusMessage", "Đã điều chỉnh kế hoạch lớp theo ngoại lệ.");
                return "redirect:/classes/" + classId + "/lifecycle";
            } catch (FieldValidationException ex) {
                errors.putAll(ex.fieldErrors());
            }
        }
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        CourseClassDetail detail = service.getDetail(classId);
        populate(model, actor, detail, toPolicyForm(detail), form, errors, List.of());
        return "academic/course-class/lifecycle";
    }

    @PostMapping("/close")
    public String closeClass(
            @PathVariable Long classId,
            Model model,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes) {
        AccountRecord actor = service.requireAdmin();
        try {
            service.closeClass(classId);
            redirectAttributes.addFlashAttribute("statusMessage", "Đã đối chiếu đủ điều kiện và kết thúc lớp học phần.");
            return "redirect:/classes/" + classId + "/lifecycle";
        } catch (LifecycleBlockException ex) {
            response.setStatus(HttpServletResponse.SC_CONFLICT);
            CourseClassDetail detail = service.getDetail(classId);
            populate(model, actor, detail, toPolicyForm(detail), toPlanForm(detail), Map.of(), ex.blockers());
            return "academic/course-class/lifecycle";
        }
    }

    private void populate(
            Model model,
            AccountRecord actor,
            CourseClassDetail detail,
            ClassPolicyForm policyForm,
            PlanAdjustmentForm planForm,
            Map<String, String> errors,
            List<String> blockers) {
        String currentPath = "/classes/" + detail.id() + "/lifecycle";
        model.addAttribute("shell", AcademicAdminNavigation.shellFor(
                actor,
                currentPath,
                List.of(
                        new PageShell.Link("Lớp " + detail.code(), null, null),
                        new PageShell.Link("Thông tin lớp", null, null))).forClass(detail.id(), true));
        model.addAttribute("courseClass", detail);
        model.addAttribute("policyForm", policyForm);
        model.addAttribute("planForm", planForm);
        model.addAttribute("errors", errors);
        Map<String, String> summary = new LinkedHashMap<>();
        boolean adjustment = actor.userType() == UserType.ADMIN;
        errors.forEach((field, message) -> {
            String id = switch (field) {
                case "schedule", "" -> "";
                case "projectId" -> "adjExceptionId";
                case "rescheduleUnopenedRegistration" -> "adjReschedule";
                case "reason" -> "reason";
                default -> adjustment ? "adj" + Character.toUpperCase(field.charAt(0)) + field.substring(1) : field;
            };
            summary.put(id, message);
        });
        model.addAttribute("summaryErrors", summary);
        model.addAttribute("blockers", blockers);
        model.addAttribute("canReschedule", adjustment && service.canRescheduleUnopenedRegistration(detail));
        model.addAttribute("planExceptions", adjustment ? service.listPlanAdjustments(detail.id()) : List.of());
        model.addAttribute("isAdmin", actor.userType() == UserType.ADMIN);
        model.addAttribute("isCoordinator", actor.userType() == UserType.LECTURER
                && actor.userId().equals(detail.coordinatorId()));
        model.addAttribute("fmt", AcademicFormatters.INSTANCE);
    }

    private static ClassPolicyForm toPolicyForm(CourseClassDetail d) {
        return new ClassPolicyForm(
                d.minMembers(),
                d.maxMembers(),
                formatInput(d.registrationOpensAt()),
                formatInput(d.registrationDueAt()),
                formatInput(d.resubmissionDueAt()),
                formatInput(d.reviewDueAt()),
                formatInput(d.planStartsAt()),
                formatInput(d.planEndsAt()),
                d.resendDuration().toHours());
    }

    private static PlanAdjustmentForm toPlanForm(CourseClassDetail d) {
        return new PlanAdjustmentForm(
                formatInput(d.planStartsAt()),
                formatInput(d.planEndsAt()),
                formatInput(d.registrationOpensAt()),
                formatInput(d.registrationDueAt()),
                formatInput(d.resubmissionDueAt()),
                formatInput(d.reviewDueAt()),
                false,
                null,
                null,
                null);
    }

    private static @Nullable String formatInput(@Nullable Instant instant) {
        return instant == null ? null : LOCAL_INPUT_FORMAT.format(instant.truncatedTo(ChronoUnit.MILLIS).atZone(VN_ZONE));
    }

    private static @Nullable Instant parseDateTime(String field, @Nullable String raw, Map<String, String> errors) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        String trimmed = raw.trim();
        try {
            return OffsetDateTime.parse(trimmed, DateTimeFormatter.ISO_OFFSET_DATE_TIME).toInstant();
        } catch (DateTimeParseException ignored) {
            try {
                return LocalDateTime.parse(trimmed, LOCAL_INPUT_FORMAT).atZone(VN_ZONE).toInstant();
            } catch (DateTimeParseException ex) {
                errors.put(field, "Định dạng ngày giờ không hợp lệ.");
                return null;
            }
        }
    }
}
