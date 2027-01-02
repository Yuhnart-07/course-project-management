package vn.edu.ptit.courseproject.assessment.grading.presentation;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Conditional;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.view.RedirectView;
import vn.edu.ptit.courseproject.assessment.feedback.application.SupervisedProjectQueryService;
import vn.edu.ptit.courseproject.assessment.grading.application.GradingAccess;
import vn.edu.ptit.courseproject.assessment.grading.application.GradingService;
import vn.edu.ptit.courseproject.assessment.grading.application.GradingViewService;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.DraftSaveReceipt;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.FinalizationReceipt;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.GradeEntryInput;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.GradingSheetView;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.GradingStartReceipt;
import vn.edu.ptit.courseproject.assessment.grading.domain.GradingPolicy;
import vn.edu.ptit.courseproject.assessment.grading.infrastructure.GradingConfiguration;
import vn.edu.ptit.courseproject.assessment.grading.presentation.viewmodel.GradingPage;
import vn.edu.ptit.courseproject.assessment.submission.application.SubmissionHistoryService;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.time.ServerTime;
import vn.edu.ptit.courseproject.shared.web.ContractError;
import vn.edu.ptit.courseproject.shared.web.PageShell;
import vn.edu.ptit.courseproject.shared.web.StatusBadge;

/**
 * UI09 · UC-039..041: Bắt đầu chấm, nhập/lưu nháp, rà soát bàn giao và chốt/chốt lại bảng điểm (FR11, BM11.2).
 */
@Controller
@Conditional(GradingConfiguration.RegisteredViaBeansOnly.class)
@RequestMapping("/projects/{projectId}/grading")
public class GradingController {

    private static final Set<String> START_FIELDS = Set.of("assignmentId", "expectedProjectVersion", "requestKey", "_csrf");
    private static final Set<String> FINALIZE_FIELDS = Set.of(
            "assignmentId", "expectedProjectVersion", "expectedSheetVersion", "requestKey", "_csrf");
    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
            .withZone(ServerTime.DISPLAY_ZONE);

    private final GradingAccess access;
    private final GradingViewService viewService;
    private final GradingService gradingService;
    private final ObjectProvider<SubmissionHistoryService> submissionHistory;
    private final ObjectProvider<SupervisedProjectQueryService> supervisionService;

    public GradingController(GradingAccess access,
                             GradingViewService viewService,
                             GradingService gradingService,
                             ObjectProvider<SubmissionHistoryService> submissionHistory,
                             ObjectProvider<SupervisedProjectQueryService> supervisionService) {
        this.access = access;
        this.viewService = viewService;
        this.gradingService = gradingService;
        this.submissionHistory = submissionHistory;
        this.supervisionService = supervisionService;
    }

    @GetMapping
    public String view(@PathVariable String projectId,
                       @RequestParam(required = false) String started,
                       @RequestParam(required = false) String reopened,
                       @RequestParam(required = false) String saved,
                       @RequestParam(required = false) String finalized,
                       HttpServletResponse response,
                       Model model) {
        var account = access.requireAccount();
        Long pid = parsePositiveId(projectId);
        access.requireUi09Reader(pid);
        GradingSheetView view = viewService.view(pid);

        String success = null;
        if ("1".equals(started) && view.sheet() != null) {
            success = "Đã bắt đầu chấm điểm và khóa phiên bản báo cáo cuối kỳ.";
        } else if ("1".equals(reopened) && view.sheet() != null) {
            success = "Hồ sơ đang ở giai đoạn chấm điểm — đã mở bảng điểm Nháp hiện có.";
        } else if (saved != null && !saved.isBlank() && view.sheet() != null) {
            success = "Đã lưu nháp điểm thành công.";
        } else if (finalized != null && !finalized.isBlank() && view.latestFinalization() != null) {
            success = "Đã chốt bảng điểm thành công (lần chốt #" + view.latestFinalization().sequenceNo() + ").";
        }

        populateModel(model, account.fullName(), view,
                view.canStartGrading() ? UUID.randomUUID().toString() : null,
                view.canEditDraft() ? UUID.randomUUID().toString() : null,
                success, null, Map.of(), Map.of(), Map.of(), Set.of(), Set.of());
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        return "assessment/grading/detail";
    }

    @PostMapping("/start")
    public Object start(@PathVariable String projectId,
                        HttpServletRequest request,
                        HttpServletResponse response,
                        Model model) {
        var account = access.requireAccount();
        Long pid = parsePositiveId(projectId);
        // Kiểm tra quyền trước khi phân tích dữ liệu biểu mẫu (403 trước 400).
        access.requireActiveSupervisor(pid);

        String requestKey = null;
        try {
            rejectUnexpectedParams(request.getParameterMap(), START_FIELDS);
            Long assignmentId = parsePositiveId(singleParam(request, "assignmentId"));
            Integer projectVersion = parseNonNegativeInt(singleParam(request, "expectedProjectVersion"));
            requestKey = GradingPolicy.validateRequestKey(singleParam(request, "requestKey"));
            GradingStartReceipt receipt = gradingService.beginGrading(pid, assignmentId, projectVersion, requestKey);
            RedirectView redirect = new RedirectView("/projects/" + pid + "/grading?"
                    + (receipt.reopened() ? "reopened=1" : "started=1"));
            redirect.setStatusCode(HttpStatus.SEE_OTHER);
            redirect.setExposeModelAttributes(false);
            return redirect;
        } catch (ContractException ex) {
            if (ex.code() == ErrorCode.ACCESS_DENIED || ex.code() == ErrorCode.RESOURCE_NOT_FOUND) {
                throw ex;
            }
            access.requireActiveSupervisor(pid);
            GradingSheetView view = viewService.view(pid);
            int status = httpStatusFor(ex.code());
            response.setStatus(status);
            response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
            String nextKey = safeKeyOrNew(requestKey, view.canStartGrading());
            populateModel(model, account.fullName(), view,
                    nextKey, view.canEditDraft() ? UUID.randomUUID().toString() : null,
                    null, ContractError.from(ex).message(), Map.of(), Map.of(), Map.of(), Set.of(), Set.of());
            return "assessment/grading/detail";
        }
    }

    @PostMapping("/draft")
    public Object saveDraft(@PathVariable String projectId,
                            HttpServletRequest request,
                            HttpServletResponse response,
                            Model model) {
        var account = access.requireAccount();
        Long pid = parsePositiveId(projectId);
        // Kiểm tra quyền trước khi đọc tham số biểu mẫu.
        access.requireActiveSupervisor(pid);

        Map<String, String> enteredScores = new HashMap<>();
        Map<String, String> enteredComments = new HashMap<>();
        Set<String> enteredConfirms = new HashSet<>();
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        Set<String> invalidCellIds = new HashSet<>();

        try {
            Long assignmentId = parsePositiveId(singleParam(request, "assignmentId"));
            Integer sheetVersion = parseNonNegativeInt(singleParam(request, "expectedSheetVersion"));
            List<GradeEntryInput> entries = parseDraftEntries(
                    request.getParameterMap(), enteredScores, enteredComments, enteredConfirms);

            // H3: Khi review_required = true, gắn lỗi chi tiết cho từng ô điểm cũ bị xóa trắng.
            GradingSheetView currentView = viewService.view(pid);
            boolean reviewRequired = currentView.sheet() != null && currentView.sheet().reviewRequired();
            Map<String, java.math.BigDecimal> existingScores = new HashMap<>();
            if (reviewRequired) {
                for (GradingSheetView.StudentRow row : currentView.studentRows()) {
                    for (GradingSheetView.CellView cell : row.cellsByCriterionId().values()) {
                        if (cell.score() != null) {
                            existingScores.put(row.studentId() + "_" + cell.criterionId(), cell.score());
                        }
                    }
                }
            }

            // Kiểm tra từng ô để báo lỗi chi tiết theo đúng ID trường.
            for (GradeEntryInput entry : entries) {
                String cellKey = entry.studentId() + "_" + entry.criterionId();
                String fieldId = "score_" + cellKey;
                String rawScore = entry.scoreText() == null ? "" : entry.scoreText().trim();
                if (!rawScore.isEmpty()) {
                    try {
                        GradingPolicy.parseScore(rawScore);
                    } catch (ContractException bad) {
                        fieldErrors.put(fieldId, "Điểm phải từ 0 đến 10 và tối đa 2 chữ số thập phân.");
                        invalidCellIds.add(fieldId);
                    }
                } else if (reviewRequired && existingScores.containsKey(cellKey)) {
                    fieldErrors.put(fieldId,
                            "Không được xóa trắng điểm đã nhập trước khi thay giảng viên hướng dẫn; hãy xác nhận giữ nguyên hoặc nhập điểm mới.");
                    invalidCellIds.add(fieldId);
                }
                if (entry.comment() != null) {
                    try {
                        GradingPolicy.normalizeComment(entry.comment());
                    } catch (ContractException bad) {
                        fieldErrors.put("comment_" + cellKey, "Ghi chú không hợp lệ hoặc vượt quá 2.000 ký tự.");
                        invalidCellIds.add(fieldId);
                    }
                }
            }
            if (!fieldErrors.isEmpty()) {
                throw new ContractException(ErrorCode.VALIDATION_FAILED);
            }

            DraftSaveReceipt receipt = gradingService.saveDraft(pid, assignmentId, sheetVersion, entries);
            RedirectView redirect = new RedirectView("/projects/" + pid + "/grading?saved=" + receipt.newVersion());
            redirect.setStatusCode(HttpStatus.SEE_OTHER);
            redirect.setExposeModelAttributes(false);
            return redirect;
        } catch (ContractException ex) {
            if (ex.code() == ErrorCode.ACCESS_DENIED || ex.code() == ErrorCode.RESOURCE_NOT_FOUND) {
                throw ex;
            }
            // Xác minh lại quyền còn hiệu lực trước khi trả dữ liệu đã nhập.
            access.requireActiveSupervisor(pid);
            GradingSheetView view = viewService.view(pid);
            response.setStatus(httpStatusFor(ex.code()));
            response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
            String banner = fieldErrors.isEmpty()
                    ? ContractError.from(ex).message()
                    : "Vui lòng kiểm tra lại các ô điểm được đánh dấu.";
            populateModel(model, account.fullName(), view,
                    view.canStartGrading() ? UUID.randomUUID().toString() : null,
                    view.canEditDraft() ? UUID.randomUUID().toString() : null,
                    null, banner, fieldErrors, enteredScores, enteredComments, enteredConfirms, invalidCellIds);
            return "assessment/grading/detail";
        }
    }

    @PostMapping("/finalize")
    public Object finalizeSheet(@PathVariable String projectId,
                                HttpServletRequest request,
                                HttpServletResponse response,
                                Model model) {
        var account = access.requireAccount();
        Long pid = parsePositiveId(projectId);
        // Kiểm tra quyền trước khi phân tích dữ liệu biểu mẫu.
        access.requireActiveSupervisor(pid);

        String requestKey = null;
        try {
            rejectUnexpectedParams(request.getParameterMap(), FINALIZE_FIELDS);
            Long assignmentId = parsePositiveId(singleParam(request, "assignmentId"));
            Integer projectVersion = parseNonNegativeInt(singleParam(request, "expectedProjectVersion"));
            Integer sheetVersion = parseNonNegativeInt(singleParam(request, "expectedSheetVersion"));
            requestKey = GradingPolicy.validateRequestKey(singleParam(request, "requestKey"));

            FinalizationReceipt receipt = gradingService.finalizeGradeSheet(
                    pid, assignmentId, projectVersion, sheetVersion, requestKey);
            RedirectView redirect = new RedirectView("/projects/" + pid + "/grading?finalized=" + receipt.sequenceNo());
            redirect.setStatusCode(HttpStatus.SEE_OTHER);
            redirect.setExposeModelAttributes(false);
            return redirect;
        } catch (ContractException ex) {
            if (ex.code() == ErrorCode.ACCESS_DENIED || ex.code() == ErrorCode.RESOURCE_NOT_FOUND) {
                throw ex;
            }
            access.requireActiveSupervisor(pid);
            GradingSheetView view = viewService.view(pid);
            Map<String, String> fieldErrors = new LinkedHashMap<>();
            Set<String> invalidCellIds = new HashSet<>();
            String banner = ContractError.from(ex).message();

            if (view.sheet() != null && (ex.code() == ErrorCode.VALIDATION_FAILED || ex.code() == ErrorCode.INVALID_STATE)) {
                boolean reviewRequired = view.sheet().reviewRequired();
                for (GradingSheetView.StudentRow row : view.studentRows()) {
                    for (GradingSheetView.CellView cell : row.cellsByCriterionId().values()) {
                        String id = "score_" + row.studentId() + "_" + cell.criterionId();
                        if (cell.score() == null) {
                            fieldErrors.put(id, row.fullName() + ": chưa nhập điểm.");
                            invalidCellIds.add(id);
                        } else if (reviewRequired && !cell.reviewedByCurrent()) {
                            fieldErrors.put(id, row.fullName() + ": chưa xác nhận rà soát sau thay giảng viên hướng dẫn.");
                            invalidCellIds.add(id);
                        }
                    }
                }
                if (!fieldErrors.isEmpty()) {
                    banner = reviewRequired && view.enteredCellCount() == view.totalCellCount()
                            ? "Chưa thể chốt: cần rà soát và xác nhận đầy đủ các ô điểm sau khi thay giảng viên hướng dẫn."
                            : "Chưa thể chốt: vui lòng nhập đủ điểm hợp lệ cho tất cả cặp Sinh viên và tiêu chí.";
                }
            }

            response.setStatus(httpStatusFor(ex.code()));
            response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
            String nextKey = safeKeyOrNew(requestKey, view.canEditDraft());
            populateModel(model, account.fullName(), view,
                    view.canStartGrading() ? UUID.randomUUID().toString() : null,
                    nextKey, null, banner, fieldErrors, Map.of(), Map.of(), Set.of(), invalidCellIds);
            return "assessment/grading/detail";
        }
    }

    private void populateModel(Model model,
                               String actorName,
                               GradingSheetView view,
                               @Nullable String startRequestKey,
                               @Nullable String finalizeRequestKey,
                               @Nullable String successMessage,
                               @Nullable String errorBanner,
                               Map<String, String> fieldErrors,
                               Map<String, String> enteredScores,
                               Map<String, String> enteredComments,
                               Set<String> enteredConfirms,
                               Set<String> invalidCellIds) {
        Long pid = view.project().projectId();
        String gradingPath = "/projects/" + pid + "/grading";
        String supervisionPath = "/projects/" + pid + "/supervision";
        String submissionsPath = "/projects/" + pid + "/submissions";
        boolean subAvailable = submissionHistory != null && submissionHistory.getIfAvailable() != null;
        boolean supAvailable = supervisionService != null && supervisionService.getIfAvailable() != null;

        List<PageShell.Link> tabs = new ArrayList<>();
        if (supAvailable) {
            tabs.add(new PageShell.Link("Hồ sơ & nhóm", supervisionPath, null));
        }
        if (subAvailable) {
            tabs.add(new PageShell.Link("Bài nộp và phản hồi", submissionsPath, null));
        }
        tabs.add(new PageShell.Link("Chấm điểm", gradingPath, null));

        String classStatusLabel = switch (view.classStatus()) {
            case PREPARING -> "Chuẩn bị";
            case ACTIVE -> "Đang hoạt động";
            case CLOSED -> "Đã kết thúc";
        };
        StatusBadge projectBadge = StatusBadge.project(view.project().status().name());
        StatusBadge sheetBadge = view.sheet() == null ? null : StatusBadge.sheet(view.sheet().status().name());

        Map<String, String> projectDetails = new LinkedHashMap<>();
        projectDetails.put("Lớp học phần", view.classCode());
        projectDetails.put("Trạng thái lớp", classStatusLabel);
        projectDetails.put("Nhóm", view.group().name());
        projectDetails.put("Giảng viên hướng dẫn", view.advisorName());
        if (view.sheet() != null) {
            projectDetails.put("Phiên bản bảng điểm", String.valueOf(view.sheet().version()));
            projectDetails.put("Bắt đầu chấm lúc", DISPLAY.format(view.sheet().gradingStartedAt()) + " (giờ Việt Nam)");
            if (view.sheet().finalizedAt() != null) {
                projectDetails.put("Chốt gần nhất lúc", DISPLAY.format(view.sheet().finalizedAt()) + " (giờ Việt Nam)");
            }
            if (view.sheet().publishedAt() != null) {
                projectDetails.put("Công bố lúc", DISPLAY.format(view.sheet().publishedAt()) + " (giờ Việt Nam)");
            }
        }

        List<PageShell.Link> overviewLinks = List.of(
                new PageShell.Link("Bảng điều khiển", "/dashboard?classId=" + view.project().classId(), "\uf201"),
                new PageShell.Link("Kết quả đã công bố", "/reports/results?classId=" + view.project().classId(), "\uf080"));
        List<PageShell.Link> accountMenu = List.of(
                new PageShell.Link("Thông tin cá nhân", "/profile", "\uf007"),
                new PageShell.Link("Đổi mật khẩu", "/change-password", "\uf084"));
        model.addAttribute("shell", new PageShell(
                actorName,
                "Giảng viên hướng dẫn",
                gradingPath,
                List.of(
                        new PageShell.Group("Tổng quan", overviewLinks),
                        new PageShell.Group("Đánh giá đồ án", tabs)),
                List.of(),
                null,
                accountMenu,
                List.of(new PageShell.Link("Chấm điểm", gradingPath, null))));
        model.addAttribute("page", new GradingPage(
                view,
                projectBadge,
                sheetBadge,
                classStatusLabel,
                projectDetails,
                tabs,
                subAvailable,
                supAvailable,
                startRequestKey,
                finalizeRequestKey,
                successMessage,
                errorBanner,
                fieldErrors,
                enteredScores,
                enteredComments,
                enteredConfirms,
                invalidCellIds));
        model.addAttribute("gradingPath", gradingPath);
        model.addAttribute("submissionsPath", submissionsPath);
        model.addAttribute("display", DISPLAY);
    }

    private static List<GradeEntryInput> parseDraftEntries(Map<String, String[]> params,
                                                           Map<String, String> enteredScores,
                                                           Map<String, String> enteredComments,
                                                           Set<String> enteredConfirms) {
        Set<String> discoveredKeys = new HashSet<>();
        for (Map.Entry<String, String[]> entry : params.entrySet()) {
            String name = entry.getKey();
            String[] values = entry.getValue();
            if ("_csrf".equals(name) || "assignmentId".equals(name) || "expectedSheetVersion".equals(name)) {
                if (values.length != 1) {
                    throw new ContractException(ErrorCode.VALIDATION_FAILED);
                }
                continue;
            }
            if (values.length != 1) {
                throw new ContractException(ErrorCode.VALIDATION_FAILED);
            }
            String value = values[0];
            if (name.startsWith("score_")) {
                String cellKey = validateCellKey(name.substring("score_".length()));
                discoveredKeys.add(cellKey);
                enteredScores.put(cellKey, value);
            } else if (name.startsWith("comment_")) {
                String cellKey = validateCellKey(name.substring("comment_".length()));
                discoveredKeys.add(cellKey);
                enteredComments.put(cellKey, value);
            } else if (name.startsWith("confirm_")) {
                String cellKey = validateCellKey(name.substring("confirm_".length()));
                discoveredKeys.add(cellKey);
                if ("1".equals(value) || "true".equalsIgnoreCase(value) || "on".equalsIgnoreCase(value)) {
                    enteredConfirms.add(cellKey);
                } else {
                    throw new ContractException(ErrorCode.VALIDATION_FAILED);
                }
            } else {
                throw new ContractException(ErrorCode.VALIDATION_FAILED);
            }
        }

        List<GradeEntryInput> result = new ArrayList<>();
        for (String cellKey : discoveredKeys) {
            String[] parts = cellKey.split("_");
            Long studentId = parsePositiveId(parts[0]);
            Long criterionId = parsePositiveId(parts[1]);
            result.add(new GradeEntryInput(
                    studentId,
                    criterionId,
                    enteredScores.getOrDefault(cellKey, ""),
                    enteredComments.get(cellKey),
                    enteredConfirms.contains(cellKey)));
        }
        return result;
    }

    private static String validateCellKey(String cellKey) {
        String[] parts = cellKey.split("_");
        if (parts.length != 2) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        parsePositiveId(parts[0]);
        parsePositiveId(parts[1]);
        return cellKey;
    }

    private static void rejectUnexpectedParams(Map<String, String[]> params, Set<String> allowed) {
        for (Map.Entry<String, String[]> entry : params.entrySet()) {
            if (!allowed.contains(entry.getKey()) || entry.getValue().length != 1) {
                throw new ContractException(ErrorCode.VALIDATION_FAILED);
            }
        }
    }

    private static String singleParam(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        if (value == null) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        return value;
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

    private static Integer parseNonNegativeInt(String value) {
        if (value == null || value.isBlank()) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        try {
            int parsed = Integer.parseInt(value);
            if (parsed >= 0) {
                return parsed;
            }
        } catch (NumberFormatException ignored) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        throw new ContractException(ErrorCode.VALIDATION_FAILED);
    }

    private static @Nullable String safeKeyOrNew(@Nullable String previous, boolean allowed) {
        if (!allowed) {
            return null;
        }
        if (previous != null) {
            try {
                return GradingPolicy.validateRequestKey(previous);
            } catch (ContractException ignored) {
                // Cấp khóa UUID mới khi khóa cũ bị lỗi định dạng.
            }
        }
        return UUID.randomUUID().toString();
    }

    private static int httpStatusFor(ErrorCode code) {
        return switch (code) {
            case VALIDATION_FAILED -> 400;
            case ACCESS_DENIED -> 403;
            case RESOURCE_NOT_FOUND -> 404;
            case FILE_STORAGE_FAILED -> 500;
            default -> 409;
        };
    }
}
