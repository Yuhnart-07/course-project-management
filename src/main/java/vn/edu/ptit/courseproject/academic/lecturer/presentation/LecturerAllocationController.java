package vn.edu.ptit.courseproject.academic.lecturer.presentation;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.edu.ptit.courseproject.academic.account.presentation.AcademicAdminNavigation;
import vn.edu.ptit.courseproject.academic.account.presentation.AcademicFormatters;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.lecturer.application.LecturerAllocationService;
import vn.edu.ptit.courseproject.academic.lecturer.application.dto.ClassLecturerOverview;
import vn.edu.ptit.courseproject.shared.web.PageShell;

@NullMarked
@Controller
@Conditional(AcademicDatabaseCondition.class)
public class LecturerAllocationController {
    private final LecturerAllocationService service;

    public LecturerAllocationController(LecturerAllocationService service) {
        this.service = service;
    }

    @GetMapping(AcademicAdminNavigation.CLASSES_PATH + "/{classId}/lecturers")
    public String classLecturers(@PathVariable Long classId, Model model) {
        AccountRecord admin = service.requireAdmin();
        ClassLecturerOverview overview = service.getClassOverview(classId);

        Map<String, String> availableOptions = new LinkedHashMap<>();
        availableOptions.put("", "-- Chọn giảng viên để phân bổ --");
        for (var opt : overview.availableLecturers()) {
            availableOptions.put(opt.lecturerId().toString(), opt.fullName() + " (" + opt.username() + ")");
        }

        Map<String, String> coordinatorOptions = new LinkedHashMap<>();
        coordinatorOptions.put("", "-- Chọn giảng viên phụ trách --");
        for (var lec : overview.lecturers()) {
            if (lec.isActive() && lec.accountEnabled() && !lec.currentCoordinator()) {
                coordinatorOptions.put(lec.lecturerId().toString(), lec.fullName() + " (" + lec.username() + ")");
            }
        }

        model.addAttribute("shell", AcademicAdminNavigation.adminShell(
                admin,
                AcademicAdminNavigation.CLASSES_PATH,
                List.of(
                        new PageShell.Link("Lớp học phần", AcademicAdminNavigation.CLASSES_PATH, null),
                        new PageShell.Link(overview.courseClass().code() + " · Giảng viên", null, null))).forClass(classId, true));
        model.addAttribute("overview", overview);
        model.addAttribute("availableOptions", availableOptions);
        model.addAttribute("coordinatorOptions", coordinatorOptions);
        model.addAttribute("classBasePath", AcademicAdminNavigation.CLASSES_PATH + "/" + classId);
        model.addAttribute("classesPath", AcademicAdminNavigation.CLASSES_PATH);
        model.addAttribute("fmt", AcademicFormatters.INSTANCE);
        return "academic/lecturer/class-lecturers";
    }

    @PostMapping(AcademicAdminNavigation.CLASSES_PATH + "/{classId}/lecturers")
    public String addLecturer(
            @PathVariable Long classId,
            @RequestParam(name = "lecturerId", required = false) @Nullable String lecturerIdRaw,
            RedirectAttributes redirectAttributes) {
        Long lecturerId = parsePositiveId(lecturerIdRaw);
        if (lecturerId == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Vui lòng chọn giảng viên hợp lệ.");
            return "redirect:" + AcademicAdminNavigation.CLASSES_PATH + "/" + classId + "/lecturers";
        }
        service.addLecturerToClass(classId, lecturerId);
        redirectAttributes.addFlashAttribute("statusMessage", "Đã bổ sung giảng viên vào lớp học phần.");
        return "redirect:" + AcademicAdminNavigation.CLASSES_PATH + "/" + classId + "/lecturers";
    }

    @PostMapping(AcademicAdminNavigation.CLASSES_PATH + "/{classId}/lecturers/{lecturerId}/deactivate")
    public String deactivateLecturer(
            @PathVariable Long classId,
            @PathVariable Long lecturerId,
            RedirectAttributes redirectAttributes) {
        service.deactivateLecturerFromClass(classId, lecturerId);
        redirectAttributes.addFlashAttribute("statusMessage", "Đã ngừng phân bổ giảng viên trong lớp (giữ lịch sử).");
        return "redirect:" + AcademicAdminNavigation.CLASSES_PATH + "/" + classId + "/lecturers";
    }

    @PostMapping(AcademicAdminNavigation.CLASSES_PATH + "/{classId}/coordinator")
    public String assignCoordinator(
            @PathVariable Long classId,
            @RequestParam(name = "lecturerId", required = false) @Nullable String lecturerIdRaw,
            RedirectAttributes redirectAttributes) {
        Long lecturerId = parsePositiveId(lecturerIdRaw);
        if (lecturerId == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Vui lòng chọn giảng viên phụ trách hợp lệ.");
            return "redirect:" + AcademicAdminNavigation.CLASSES_PATH + "/" + classId + "/lecturers";
        }
        service.assignCoordinator(classId, lecturerId);
        redirectAttributes.addFlashAttribute("statusMessage", "Đã cập nhật giảng viên phụ trách lớp thành công.");
        return "redirect:" + AcademicAdminNavigation.CLASSES_PATH + "/" + classId + "/lecturers";
    }

    private static @Nullable Long parsePositiveId(@Nullable String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            long parsed = Long.parseLong(raw.trim());
            return parsed > 0 ? parsed : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    @GetMapping(AcademicAdminNavigation.COORDINATION_PATH)
    public String coordinationOverview(Model model) {
        AccountRecord admin = service.requireAdmin();
        model.addAttribute("shell", AcademicAdminNavigation.adminShell(
                admin,
                AcademicAdminNavigation.COORDINATION_PATH,
                List.of(new PageShell.Link("Nguồn lực hướng dẫn", null, null))));
        model.addAttribute("items", service.listCoordinationOverview());
        model.addAttribute("classesPath", AcademicAdminNavigation.CLASSES_PATH);
        return "academic/lecturer/coordination";
    }
}
