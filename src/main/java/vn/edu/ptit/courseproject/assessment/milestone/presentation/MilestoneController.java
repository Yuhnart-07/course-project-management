package vn.edu.ptit.courseproject.assessment.milestone.presentation;

import jakarta.servlet.http.HttpServletResponse;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.context.annotation.Conditional;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.MilestoneConfiguration;
import vn.edu.ptit.courseproject.academic.contracts.dto.AccountSummary;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassInfo;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.milestone.application.MilestoneQueryService;
import vn.edu.ptit.courseproject.assessment.milestone.application.MilestoneService;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.InvalidMilestoneFields;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.MilestoneTrackingView;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.MilestoneView;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.OpportunityReview;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.ProjectBrief;
import vn.edu.ptit.courseproject.assessment.milestone.domain.ExtensionKind;
import vn.edu.ptit.courseproject.assessment.milestone.presentation.form.MilestoneExtensionForm;
import vn.edu.ptit.courseproject.assessment.milestone.presentation.form.MilestoneForm;
import vn.edu.ptit.courseproject.assessment.milestone.presentation.form.OpportunityVerificationForm;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.time.ServerTime;
import vn.edu.ptit.courseproject.shared.web.PageShell;

/**
 * UI08 · Quản lý mốc nộp, cấu hình nhận trễ, theo dõi tình trạng nộp và gia hạn (UC-028, UC-029, UC-030, UC-064).
 * Đăng ký bean qua MilestoneConfiguration để tránh quét khi thiếu hợp đồng M2/M3.
 */
@Controller
@Conditional(MilestoneConfiguration.RegisteredViaBeansOnly.class)
@RequestMapping("/classes/{classId}/milestones")
public class MilestoneController {

    private static final DateTimeFormatter INPUT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");
    private static final DateTimeFormatter DISPLAY_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final MilestoneService service;
    private final MilestoneQueryService queryService;
    private final ClassQuery classQuery;
    private final ServerTime serverTime;

    public MilestoneController(MilestoneService service,
                               MilestoneQueryService queryService,
                               ClassQuery classQuery,
                               ServerTime serverTime) {
        this.service = service;
        this.queryService = queryService;
        this.classQuery = classQuery;
        this.serverTime = serverTime;
    }

    @GetMapping
    public String list(@PathVariable("classId") String rawClassId, Model model) {
        service.requireLecturerActor();
        Long classId = parsePositiveId(rawClassId);
        AccountSummary actor = service.requireCoordinator(classId);
        ClassInfo classInfo = classQuery.getClassInfo(classId);
        List<MilestoneView> items = queryService.listClassMilestonesForCoordinator(classId);

        prepareShell(model, actor, classInfo, basePath(classId),
                List.of(new PageShell.Link("Lịch nộp", basePath(classId), null)));
        model.addAttribute("classInfo", classInfo);
        model.addAttribute("classClosed", classInfo.status() == ClassStatus.CLOSED);
        model.addAttribute("milestones", items);
        model.addAttribute("structureWarning", queryService.hasMissingStructureWarning(items));
        model.addAttribute("basePath", basePath(classId));
        model.addAttribute("displayFmt", DISPLAY_FMT);
        model.addAttribute("zone", ServerTime.DISPLAY_ZONE);
        return "assessment/milestone/list";
    }

    @GetMapping("/new")
    public String newForm(@PathVariable("classId") String rawClassId, Model model) {
        service.requireLecturerActor();
        Long classId = parsePositiveId(rawClassId);
        AccountSummary actor = service.requireCoordinator(classId);
        ClassInfo classInfo = classQuery.getClassInfo(classId);
        prepareFormModel(model, actor, classInfo, null, MilestoneForm.empty(), Map.of(), false, false);
        return "assessment/milestone/form";
    }

    @PostMapping
    public String create(@PathVariable("classId") String rawClassId,
                         @ModelAttribute("form") MilestoneForm form,
                         BindingResult binding,
                         Model model,
                         HttpServletResponse response) {
        // Kiểm tra quyền trước khi xử lý lỗi binding/validation để tránh lộ dữ liệu khi mất quyền.
        service.requireLecturerActor();
        Long classId = parsePositiveId(rawClassId);
        AccountSummary actor = service.requireCoordinator(classId);
        ClassInfo classInfo = classQuery.getClassInfo(classId);

        Map<String, String> errors = collectBindingErrors(binding);
        if (errors.isEmpty()) {
            try {
                service.createMilestone(classId, form.toInput());
                return "redirect:" + basePath(classId);
            } catch (InvalidMilestoneFields ex) {
                errors.putAll(ex.errors());
            }
        }
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        prepareFormModel(model, actor, classInfo, null, form, errors, false, false);
        return "assessment/milestone/form";
    }

    @GetMapping("/{milestoneId}/edit")
    public String editForm(@PathVariable("classId") String rawClassId,
                           @PathVariable("milestoneId") String rawMilestoneId,
                           Model model) {
        service.requireLecturerActor();
        Long classId = parsePositiveId(rawClassId);
        AccountSummary actor = service.requireCoordinator(classId);
        Long milestoneId = parsePositiveId(rawMilestoneId);
        ClassInfo classInfo = classQuery.getClassInfo(classId);
        MilestoneView view = queryService.getMilestoneViewForCoordinator(classId, milestoneId);
        prepareFormModel(model, actor, classInfo, milestoneId, MilestoneForm.fromView(view),
                Map.of(), view.hasSubmissions(), view.hasExtensions());
        return "assessment/milestone/form";
    }

    @PostMapping("/{milestoneId}")
    public String update(@PathVariable("classId") String rawClassId,
                         @PathVariable("milestoneId") String rawMilestoneId,
                         @ModelAttribute("form") MilestoneForm form,
                         BindingResult binding,
                         Model model,
                         HttpServletResponse response) {
        service.requireLecturerActor();
        Long classId = parsePositiveId(rawClassId);
        AccountSummary actor = service.requireCoordinator(classId);
        Long milestoneId = parsePositiveId(rawMilestoneId);
        ClassInfo classInfo = classQuery.getClassInfo(classId);
        MilestoneView view = queryService.getMilestoneViewForCoordinator(classId, milestoneId);

        Map<String, String> errors = collectBindingErrors(binding);
        if (errors.isEmpty()) {
            try {
                service.updateMilestone(classId, milestoneId, form.toInput());
                return "redirect:" + basePath(classId);
            } catch (InvalidMilestoneFields ex) {
                errors.putAll(ex.errors());
            }
        }
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        prepareFormModel(model, actor, classInfo, milestoneId, form, errors,
                view.hasSubmissions(), view.hasExtensions());
        return "assessment/milestone/form";
    }

    @PostMapping("/{milestoneId}/delete")
    public String delete(@PathVariable("classId") String rawClassId,
                         @PathVariable("milestoneId") String rawMilestoneId) {
        service.requireLecturerActor();
        Long classId = parsePositiveId(rawClassId);
        service.requireCoordinator(classId);
        Long milestoneId = parsePositiveId(rawMilestoneId);
        service.deleteMilestone(classId, milestoneId);
        return "redirect:" + basePath(classId);
    }

    @GetMapping("/{milestoneId}")
    public String detail(@PathVariable("classId") String rawClassId,
                         @PathVariable("milestoneId") String rawMilestoneId,
                         Model model) {
        service.requireLecturerActor();
        Long classId = parsePositiveId(rawClassId);
        AccountSummary actor = service.requireCoordinator(classId);
        Long milestoneId = parsePositiveId(rawMilestoneId);
        ClassInfo classInfo = classQuery.getClassInfo(classId);
        MilestoneTrackingView tracking = queryService.getMilestoneDetailForCoordinator(classId, milestoneId);

        prepareShell(model, actor, classInfo, basePath(classId), List.of(
                new PageShell.Link("Lịch nộp", basePath(classId), null),
                new PageShell.Link(tracking.milestone().name(), basePath(classId) + "/" + milestoneId, null)));
        model.addAttribute("classInfo", classInfo);
        model.addAttribute("classClosed", classInfo.status() == ClassStatus.CLOSED);
        model.addAttribute("tracking", tracking);
        model.addAttribute("basePath", basePath(classId));
        model.addAttribute("displayFmt", DISPLAY_FMT);
        model.addAttribute("zone", ServerTime.DISPLAY_ZONE);
        return "assessment/milestone/detail";
    }

    @GetMapping("/{milestoneId}/extend")
    public String extendForm(@PathVariable("classId") String rawClassId,
                             @PathVariable("milestoneId") String rawMilestoneId,
                             @RequestParam(name = "projectId", required = false) String rawProjectId,
                             Model model) {
        service.requireLecturerActor();
        Long classId = parsePositiveId(rawClassId);
        AccountSummary actor = service.requireCoordinator(classId);
        Long milestoneId = parsePositiveId(rawMilestoneId);
        Long projectId = (rawProjectId == null || rawProjectId.isBlank()) ? null : parsePositiveId(rawProjectId);
        ClassInfo classInfo = classQuery.getClassInfo(classId);
        MilestoneTrackingView tracking = queryService.getMilestoneDetailForCoordinator(classId, milestoneId);
        List<ProjectBrief> projects = queryService.listClassProjectsForCoordinator(classId);
        prepareExtendModel(model, actor, classInfo, tracking, projects,
                MilestoneExtensionForm.defaults(projectId), Map.of());
        return "assessment/milestone/extend";
    }

    @PostMapping("/{milestoneId}/extend")
    public String extend(@PathVariable("classId") String rawClassId,
                         @PathVariable("milestoneId") String rawMilestoneId,
                         @ModelAttribute("form") MilestoneExtensionForm form,
                         BindingResult binding,
                         Model model,
                         HttpServletResponse response) {
        service.requireLecturerActor();
        Long classId = parsePositiveId(rawClassId);
        AccountSummary actor = service.requireCoordinator(classId);
        Long milestoneId = parsePositiveId(rawMilestoneId);
        ClassInfo classInfo = classQuery.getClassInfo(classId);
        MilestoneTrackingView tracking = queryService.getMilestoneDetailForCoordinator(classId, milestoneId);
        List<ProjectBrief> projects = queryService.listClassProjectsForCoordinator(classId);

        Map<String, String> errors = collectBindingErrors(binding);
        if (errors.isEmpty()) {
            try {
                service.extendMilestone(classId, milestoneId, form.toInput());
                return "redirect:" + basePath(classId) + "/" + milestoneId;
            } catch (InvalidMilestoneFields ex) {
                errors.putAll(ex.errors());
            }
        }
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        prepareExtendModel(model, actor, classInfo, tracking, projects, form, errors);
        return "assessment/milestone/extend";
    }

    @GetMapping("/{milestoneId}/projects/{projectId}/verify-opportunity")
    public String reviewOpportunity(@PathVariable("classId") String rawClassId,
                                    @PathVariable("milestoneId") String rawMilestoneId,
                                    @PathVariable("projectId") String rawProjectId,
                                    Model model) {
        service.requireLecturerActor();
        Long classId = parsePositiveId(rawClassId);
        AccountSummary actor = service.requireCoordinator(classId);
        Long milestoneId = parsePositiveId(rawMilestoneId);
        Long projectId = parsePositiveId(rawProjectId);
        return prepareReviewPage(classId, milestoneId, projectId, actor, "", Map.of(), model);
    }

    @PostMapping("/projects/{projectId}/verify-opportunity")
    public String verifyOpportunity(@PathVariable("classId") String rawClassId,
                                    @PathVariable("projectId") String rawProjectId,
                                    @ModelAttribute OpportunityVerificationForm verification,
                                    BindingResult binding, Model model, HttpServletResponse response) {
        service.requireLecturerActor();
        Long classId = parsePositiveId(rawClassId);
        AccountSummary actor = service.requireCoordinator(classId);
        Long projectId = parsePositiveId(rawProjectId);
        if (binding.hasErrors() || verification.returnMilestoneId() == null) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        Long milestoneId = verification.returnMilestoneId();
        queryService.getMilestoneViewForCoordinator(classId, milestoneId);
        try {
            service.verifySubmissionOpportunity(classId, projectId, verification.reason(), verification.revision());
            return "redirect:" + basePath(classId) + "/" + milestoneId;
        } catch (InvalidMilestoneFields failure) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return prepareReviewPage(classId, milestoneId, projectId, actor, verification.reason(), failure.errors(), model);
        }
    }

    private String prepareReviewPage(Long classId, Long milestoneId, Long projectId, AccountSummary actor,
                                     String reason, Map<String, String> errors, Model model) {
        ClassInfo classInfo = classQuery.getClassInfo(classId);
        if (classInfo.status() == ClassStatus.CLOSED) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        MilestoneTrackingView tracking = queryService.getMilestoneDetailForCoordinator(classId, milestoneId);
        var group = tracking.rows().stream().filter(row -> row.projectId().equals(projectId)).findFirst()
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
        OpportunityReview review = service.reviewSubmissionOpportunity(classId, projectId)
                .orElseThrow(() -> new ContractException(ErrorCode.VERSION_CONFLICT));
        String back = basePath(classId) + "/" + milestoneId;
        prepareShell(model, actor, classInfo, basePath(classId),
                List.of(new PageShell.Link(tracking.milestone().name(), back, null)));
        model.addAttribute("review", review);
        model.addAttribute("groupName", group.groupName());
        model.addAttribute("milestoneId", milestoneId);
        model.addAttribute("submitPath", basePath(classId) + "/projects/" + projectId + "/verify-opportunity");
        model.addAttribute("backPath", back);
        model.addAttribute("extendPath", back + "/extend?projectId=" + projectId);
        model.addAttribute("reason", reason);
        model.addAttribute("errors", errors);
        model.addAttribute("displayFmt", DISPLAY_FMT);
        model.addAttribute("zone", ServerTime.DISPLAY_ZONE);
        return "assessment/milestone/verify-opportunity";
    }

    private void prepareFormModel(Model model, AccountSummary actor, ClassInfo classInfo,
                                  Long milestoneId, MilestoneForm form, Map<String, String> errors,
                                  boolean hasSubmissions, boolean hasExtensions) {
        String heading = milestoneId == null ? "Tạo mốc nộp" : "Cập nhật mốc nộp";
        String submitPath = milestoneId == null
                ? basePath(classId(classInfo))
                : basePath(classId(classInfo)) + "/" + milestoneId;

        prepareShell(model, actor, classInfo, basePath(classId(classInfo)), List.of(
                new PageShell.Link("Lịch nộp", basePath(classId(classInfo)), null),
                new PageShell.Link(heading, submitPath, null)));

        Map<String, String> typeOptions = new LinkedHashMap<>();
        typeOptions.put(MilestoneType.PROGRESS.name(), "Báo cáo tiến độ");
        typeOptions.put(MilestoneType.FINAL.name(), "Báo cáo cuối kỳ");

        model.addAttribute("heading", heading);
        model.addAttribute("classInfo", classInfo);
        model.addAttribute("submitPath", submitPath);
        model.addAttribute("basePath", basePath(classId(classInfo)));
        model.addAttribute("form", form);
        model.addAttribute("errors", errors);
        model.addAttribute("typeOptions", typeOptions);
        model.addAttribute("allowLateSelected", form.isAllowLate() ? Set.of("true") : Set.of());
        model.addAttribute("opensAtText", form.opensAt() == null ? "" : form.opensAt().format(INPUT_FMT));
        model.addAttribute("dueAtText", form.dueAt() == null ? "" : form.dueAt().format(INPUT_FMT));
        model.addAttribute("closesAtText", form.closesAt() == null ? "" : form.closesAt().format(INPUT_FMT));
        model.addAttribute("hasSubmissions", hasSubmissions);
        model.addAttribute("hasExtensions", hasExtensions);
    }

    private void prepareExtendModel(Model model, AccountSummary actor, ClassInfo classInfo,
                                    MilestoneTrackingView tracking, List<ProjectBrief> projects,
                                    MilestoneExtensionForm form, Map<String, String> errors) {
        Long classId = classInfo.classId();
        Long milestoneId = tracking.milestone().id();
        String submitPath = basePath(classId) + "/" + milestoneId + "/extend";

        prepareShell(model, actor, classInfo, basePath(classId), List.of(
                new PageShell.Link("Lịch nộp", basePath(classId), null),
                new PageShell.Link(tracking.milestone().name(), basePath(classId) + "/" + milestoneId, null),
                new PageShell.Link("Gia hạn", submitPath, null)));

        Map<String, String> scopeOptions = new LinkedHashMap<>();
        scopeOptions.put("", "Toàn bộ lớp (giữ quyền đã cấp và khóa chấm)");
        for (ProjectBrief p : projects) {
            scopeOptions.put(String.valueOf(p.projectId()), p.groupName() + " (#" + p.projectId() + ")");
        }

        Map<String, String> kindOptions = new LinkedHashMap<>();
        kindOptions.put(ExtensionKind.ON_TIME.name(), "Gia hạn nộp đúng hạn (ON_TIME)");
        kindOptions.put(ExtensionKind.LATE_WINDOW.name(), "Mở rộng thời gian nhận bài trễ (LATE_WINDOW)");

        model.addAttribute("classInfo", classInfo);
        model.addAttribute("tracking", tracking);
        model.addAttribute("submitPath", submitPath);
        model.addAttribute("backPath", basePath(classId) + "/" + milestoneId);
        model.addAttribute("form", form);
        model.addAttribute("errors", errors);
        model.addAttribute("scopeOptions", scopeOptions);
        model.addAttribute("selectedProjectId", form.projectId() == null ? "" : String.valueOf(form.projectId()));
        model.addAttribute("kindOptions", kindOptions);
        model.addAttribute("selectedKind", Set.of(form.kind() == null ? ExtensionKind.ON_TIME.name() : form.kind().name()));
        OpportunityReview review = classInfo.status() != ClassStatus.CLOSED
                && form.projectId() != null
                && projects.stream().anyMatch(p -> p.projectId().equals(form.projectId()))
                ? service.reviewSubmissionOpportunity(classId, form.projectId()).orElse(null) : null;
        model.addAttribute("review", review);
        model.addAttribute("dueAfterText", form.dueAfter() == null ? "" : form.dueAfter().format(INPUT_FMT));
        model.addAttribute("closesAfterText", form.closesAfter() == null ? "" : form.closesAfter().format(INPUT_FMT));
        model.addAttribute("displayFmt", DISPLAY_FMT);
        model.addAttribute("zone", ServerTime.DISPLAY_ZONE);
    }

    private void prepareShell(Model model, AccountSummary actor, ClassInfo classInfo,
                              String current, List<PageShell.Link> crumbs) {
        long cid = classInfo.classId();
        String regRoot = "/registration/classes/" + cid + "/";
        var overviewLinks = List.of(
                new PageShell.Link("Bảng điều khiển", "/dashboard?classId=" + cid, "\uf201"),
                new PageShell.Link("Vòng đời lớp", "/classes/" + cid + "/lifecycle", "\uf013"),
                new PageShell.Link("Bộ tiêu chí", "/classes/" + cid + "/rubric", "\uf0ae"),
                new PageShell.Link("Kết quả & Xuất CSV", "/reports/results?classId=" + cid, "\uf080"));
        var scheduleLink = new PageShell.Link("Lịch nộp", basePath(cid), "\uf073");
        var registrationLinks = List.of(
                new PageShell.Link("Đề tài", regRoot + "topic", "\uf02d"),
                new PageShell.Link("Xét duyệt", regRoot + "review/queue", "\uf46d"),
                new PageShell.Link("Phân công", regRoot + "assignment", "\uf0c0"),
                new PageShell.Link("Đối chiếu", regRoot + "closure", "\uf00c"));
        var accountMenu = List.of(
                new PageShell.Link("Thông tin cá nhân", "/profile", "\uf007"),
                new PageShell.Link("Đổi mật khẩu", "/change-password", "\uf084"));
        var classOption = new PageShell.Link(classInfo.code(), basePath(cid), null);
        model.addAttribute("shell", new PageShell(
                actor.fullName(),
                "Giảng viên phụ trách lớp",
                current,
                List.of(
                        new PageShell.Group("Tổng quan", overviewLinks),
                        new PageShell.Group("Đồ án", registrationLinks),
                        new PageShell.Group("Đánh giá", List.of(scheduleLink))),
                List.of(classOption),
                classOption.url(),
                accountMenu,
                crumbs));
        model.addAttribute("serverNow", serverTime.now());
    }

    private static Long parsePositiveId(String value) {
        if (value == null || value.isBlank()) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        try {
            long id = Long.parseLong(value);
            if (id > 0) {
                return id;
            }
        } catch (NumberFormatException ignored) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        throw new ContractException(ErrorCode.VALIDATION_FAILED);
    }

    private static Map<String, String> collectBindingErrors(BindingResult binding) {
        Map<String, String> errors = new LinkedHashMap<>();
        binding.getFieldErrors().forEach(err -> errors.putIfAbsent(err.getField(), "Giá trị không hợp lệ."));
        return errors;
    }

    private static String basePath(Long classId) {
        return "/classes/" + classId + "/milestones";
    }

    private static Long classId(ClassInfo info) {
        return info.classId();
    }
}
