package vn.edu.ptit.courseproject.assessment.feedback.presentation;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Conditional;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.view.RedirectView;
import vn.edu.ptit.courseproject.assessment.feedback.application.FeedbackAccess;
import vn.edu.ptit.courseproject.assessment.feedback.application.FeedbackQueryService;
import vn.edu.ptit.courseproject.assessment.feedback.application.FeedbackService;
import vn.edu.ptit.courseproject.assessment.feedback.application.dto.FeedbackInput;
import vn.edu.ptit.courseproject.assessment.feedback.application.dto.FeedbackItem;
import vn.edu.ptit.courseproject.assessment.feedback.application.dto.FeedbackReceipt;
import vn.edu.ptit.courseproject.assessment.feedback.application.dto.SubmissionFeedbackView;
import vn.edu.ptit.courseproject.assessment.feedback.domain.FeedbackPolicy;
import vn.edu.ptit.courseproject.assessment.feedback.infrastructure.FeedbackConfiguration;
import vn.edu.ptit.courseproject.assessment.feedback.presentation.form.FeedbackForm;
import vn.edu.ptit.courseproject.assessment.feedback.presentation.viewmodel.FeedbackPage;
import vn.edu.ptit.courseproject.assessment.submission.application.SubmissionHistoryService;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.time.ServerTime;
import vn.edu.ptit.courseproject.shared.web.ContractError;
import vn.edu.ptit.courseproject.shared.web.PageShell;
import vn.edu.ptit.courseproject.shared.web.StatusBadge;

/**
 * UI07 · UC-035 & UC-036: Xem và ghi phản hồi theo từng phiên bản bài nộp (FR10, BM10).
 */
@Controller
@Conditional(FeedbackConfiguration.RegisteredViaBeansOnly.class)
@RequestMapping("/projects/{projectId}/submissions/{submissionId}/feedbacks")
public class FeedbackController {

    private static final Set<String> ALLOWED_FIELDS = Set.of("assignmentId", "requestKey", "content", "_csrf");
    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
            .withZone(ServerTime.DISPLAY_ZONE);

    private final FeedbackAccess access;
    private final FeedbackQueryService queryService;
    private final FeedbackService feedbackService;
    private final ObjectProvider<SubmissionHistoryService> submissionHistory;

    public FeedbackController(FeedbackAccess access,
                              FeedbackQueryService queryService,
                              FeedbackService feedbackService,
                              ObjectProvider<SubmissionHistoryService> submissionHistory) {
        this.access = access;
        this.queryService = queryService;
        this.feedbackService = feedbackService;
        this.submissionHistory = submissionHistory;
    }

    @GetMapping
    public String view(@PathVariable String projectId,
                       @PathVariable String submissionId,
                       @RequestParam(required = false) String recorded,
                       HttpServletResponse response,
                       Model model) {
        var account = access.requireAccount();
        Long pid = parsePositiveId(projectId);
        access.requireFeedbackReader(pid);
        Long sid = parsePositiveId(submissionId);
        SubmissionFeedbackView view = queryService.viewSubmissionFeedbacks(pid, sid);
        FeedbackItem recordedItem = recorded == null ? null : view.feedbacks().stream()
                .filter(item -> item.feedbackId().toString().equals(recorded))
                .findFirst().orElse(null);

        populateModel(model, account.fullName(), view, recordedItem, "",
                view.canAddFeedback() ? UUID.randomUUID().toString() : null,
                Map.of(), null, null);
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        return "assessment/feedback/version-feedbacks";
    }

    @PostMapping
    public Object submit(@PathVariable String projectId,
                         @PathVariable String submissionId,
                         @ModelAttribute FeedbackForm form,
                         BindingResult binding,
                         HttpServletRequest request,
                         HttpServletResponse response,
                         Model model) {
        var account = access.requireAccount();
        Long pid = parsePositiveId(projectId);
        // Kiểm tra quyền ghi TRƯỚC khi parse submissionId/assignmentId hay trả lỗi trường nhập liệu.
        access.requireSupervisorForWrite(pid);
        Long sid = parsePositiveId(submissionId);

        try {
            if (binding.hasErrors() || hasUnexpectedParameters(request)) {
                throw new ContractException(ErrorCode.VALIDATION_FAILED);
            }
            Long assignmentId = parsePositiveId(form.getAssignmentId());
            FeedbackReceipt receipt = feedbackService.addFeedback(new FeedbackInput(
                    pid, sid, assignmentId, form.getRequestKey(), form.getContent()));

            RedirectView redirect = new RedirectView(
                    "/projects/" + pid + "/submissions/" + sid + "/feedbacks?recorded=" + receipt.feedbackId());
            redirect.setStatusCode(HttpStatus.SEE_OTHER);
            redirect.setExposeModelAttributes(false);
            response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
            return redirect;
        } catch (ContractException error) {
            if (error.code() == ErrorCode.ACCESS_DENIED || error.code() == ErrorCode.RESOURCE_NOT_FOUND) {
                throw error;
            }
            // Kiểm tra lại quyền trước khi dựng lại biểu mẫu lỗi để không rò dữ liệu khi vừa mất quyền.
            access.requireSupervisorForWrite(pid);
            SubmissionFeedbackView view = queryService.viewSubmissionFeedbacks(pid, sid);
            int status = error.code() == ErrorCode.VALIDATION_FAILED ? 400 : 409;
            String safeContent = form.getContent() == null ? "" : form.getContent();
            Map<String, String> errors = new LinkedHashMap<>();
            String contentError = null;
            String conflictMessage = null;
            String requestKey = form.getRequestKey();

            if (error.code() == ErrorCode.VALIDATION_FAILED) {
                contentError = resolveContentError(form.getContent());
                if (contentError != null) {
                    errors.put("content", contentError);
                } else {
                    errors.put("", ContractError.from(error).message());
                }
                if (!isValidRequestKey(requestKey)) {
                    requestKey = view.canAddFeedback() ? UUID.randomUUID().toString() : null;
                }
            } else {
                conflictMessage = switch (error.code()) {
                    case VERSION_CONFLICT -> "Phân công hướng dẫn đã thay đổi. Hãy tải lại trang trước khi gửi phản hồi.";
                    case DUPLICATE_REQUEST_CONFLICT -> "Mã yêu cầu đã được dùng cho một nội dung phản hồi khác. Vui lòng kiểm tra lại và gửi yêu cầu mới.";
                    case DEADLINE_VIOLATION -> "Mốc nộp hiện không nằm trong thời gian nhận bài hiệu lực nên không thể ghi phản hồi mới.";
                    case INVALID_STATE -> "Trạng thái đồ án, lớp học phần hoặc khóa chấm hiện tại không cho phép ghi phản hồi mới.";
                    default -> ContractError.from(error).message();
                };
                errors.put("", conflictMessage);
                requestKey = error.code() == ErrorCode.DUPLICATE_REQUEST_CONFLICT && view.canAddFeedback()
                        ? UUID.randomUUID().toString()
                        : (view.canAddFeedback() ? form.getRequestKey() : null);
            }

            if (!view.canAddFeedback()) {
                requestKey = null;
            }
            populateModel(model, account.fullName(), view, null, safeContent,
                    requestKey, errors, conflictMessage, contentError);
            response.setStatus(status);
            response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
            return "assessment/feedback/version-feedbacks";
        }
    }

    private void populateModel(Model model,
                               String fullName,
                               SubmissionFeedbackView view,
                               FeedbackItem recordedFeedback,
                               String formContent,
                               String requestKey,
                               Map<String, String> errors,
                               String conflictMessage,
                               String contentError) {
        Long pid = view.project().projectId();
        Long sid = view.submissionId();
        String feedbackPath = "/projects/" + pid + "/submissions/" + sid + "/feedbacks";
        String submissionsPath = "/projects/" + pid + "/submissions";
        String supervisionPath = "/projects/" + pid + "/supervision";
        boolean subAvailable = submissionHistory != null && submissionHistory.getIfAvailable() != null;

        List<PageShell.Link> tabs = view.student()
                ? (subAvailable
                        ? List.of(
                                new PageShell.Link("Bài nộp", submissionsPath, null),
                                new PageShell.Link("Phản hồi", feedbackPath, null))
                        : List.of(new PageShell.Link("Phản hồi", feedbackPath, null)))
                : (subAvailable
                        ? List.of(
                                new PageShell.Link("Hồ sơ & nhóm", supervisionPath, null),
                                new PageShell.Link("Bài nộp và phản hồi", submissionsPath, null))
                        : List.of(
                                new PageShell.Link("Hồ sơ & nhóm", supervisionPath, null),
                                new PageShell.Link("Phản hồi", feedbackPath, null)));

        List<PageShell.Link> navLinks = view.student()
                ? (subAvailable
                        ? List.of(new PageShell.Link("Bài nộp", submissionsPath, null))
                        : List.of(new PageShell.Link("Phản hồi", feedbackPath, null)))
                : (subAvailable
                        ? List.of(
                                new PageShell.Link("Hồ sơ hướng dẫn", supervisionPath, null),
                                new PageShell.Link("Bài nộp", submissionsPath, null))
                        : List.of(new PageShell.Link("Hồ sơ hướng dẫn", supervisionPath, null)));

        List<PageShell.Link> crumbs = view.student()
                ? (subAvailable
                        ? List.of(
                                new PageShell.Link("Bài nộp", submissionsPath, null),
                                new PageShell.Link("Phản hồi v" + view.versionNo(), feedbackPath, null))
                        : List.of(new PageShell.Link("Phản hồi v" + view.versionNo(), feedbackPath, null)))
                : (subAvailable
                        ? List.of(
                                new PageShell.Link("Hồ sơ hướng dẫn", supervisionPath, null),
                                new PageShell.Link("Bài nộp", submissionsPath, null),
                                new PageShell.Link("Phản hồi v" + view.versionNo(), feedbackPath, null))
                        : List.of(
                                new PageShell.Link("Hồ sơ hướng dẫn", supervisionPath, null),
                                new PageShell.Link("Phản hồi v" + view.versionNo(), feedbackPath, null)));

        StatusBadge badge = StatusBadge.project(view.project().status().name());
        List<PageShell.Link> overviewLinks = List.of(
                new PageShell.Link("Bảng điều khiển", "/dashboard?classId=" + view.project().classId(), "\uf201"),
                new PageShell.Link(view.student() ? "Kết quả cá nhân" : "Kết quả đã công bố", "/reports/results?classId=" + view.project().classId(), "\uf080"));
        List<PageShell.Link> accountMenu = List.of(
                new PageShell.Link("Thông tin cá nhân", "/profile", "\uf007"),
                new PageShell.Link("Đổi mật khẩu", "/change-password", "\uf084"));
        model.addAttribute("shell", new PageShell(
                fullName,
                view.student() ? "Sinh viên" : "Giảng viên hướng dẫn",
                submissionsPath,
                List.of(
                        new PageShell.Group("Tổng quan", overviewLinks),
                        new PageShell.Group("Thực hiện đồ án", navLinks)),
                List.of(),
                null,
                accountMenu,
                crumbs));
        model.addAttribute("page", new FeedbackPage(
                view,
                badge.label(),
                badge.tone(),
                recordedFeedback,
                formContent,
                requestKey,
                errors,
                conflictMessage,
                contentError,
                tabs,
                subAvailable));
        model.addAttribute("feedbackPath", feedbackPath);
        model.addAttribute("submissionsPath", submissionsPath);
        model.addAttribute("supervisionPath", supervisionPath);
        model.addAttribute("display", DISPLAY);
    }

    private static boolean hasUnexpectedParameters(HttpServletRequest request) {
        return request.getParameterMap().entrySet().stream()
                .anyMatch(entry -> !ALLOWED_FIELDS.contains(entry.getKey()) || entry.getValue().length != 1);
    }

    private static String resolveContentError(String raw) {
        if (raw == null || raw.isBlank()) {
            return "Vui lòng nhập nội dung nhận xét.";
        }
        String normalized = raw.replace("\r\n", "\n").replace('\r', '\n');
        if (normalized.indexOf('\0') >= 0) {
            return "Nội dung nhận xét chứa ký tự không hợp lệ.";
        }
        if (normalized.codePointCount(0, normalized.length()) > FeedbackPolicy.MAX_CONTENT_LENGTH) {
            return "Nội dung nhận xét không được vượt quá 2.000 ký tự.";
        }
        return null;
    }

    private static boolean isValidRequestKey(String key) {
        try {
            FeedbackPolicy.validateRequestKey(key);
            return true;
        } catch (ContractException ignored) {
            return false;
        }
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
}
