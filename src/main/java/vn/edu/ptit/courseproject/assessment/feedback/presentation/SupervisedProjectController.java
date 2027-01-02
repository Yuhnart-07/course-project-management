package vn.edu.ptit.courseproject.assessment.feedback.presentation;

import jakarta.servlet.http.HttpServletResponse;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Conditional;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.assessment.contracts.query.GradingQuery;
import vn.edu.ptit.courseproject.assessment.feedback.application.FeedbackAccess;
import vn.edu.ptit.courseproject.assessment.feedback.application.SupervisedProjectQueryService;
import vn.edu.ptit.courseproject.assessment.feedback.application.dto.SupervisedProjectView;
import vn.edu.ptit.courseproject.assessment.feedback.infrastructure.FeedbackConfiguration;
import vn.edu.ptit.courseproject.assessment.feedback.presentation.viewmodel.SupervisedProjectPage;
import vn.edu.ptit.courseproject.assessment.submission.application.SubmissionHistoryService;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.pagination.PageRequest;
import vn.edu.ptit.courseproject.shared.time.ServerTime;
import vn.edu.ptit.courseproject.shared.web.PageLinks;
import vn.edu.ptit.courseproject.shared.web.PageShell;
import vn.edu.ptit.courseproject.shared.web.StatusBadge;

/**
 * UI07 · UC-048: Giảng viên hướng dẫn xem chi tiết nhóm, hồ sơ và lịch sử đồ án được hướng dẫn (FR12, BM12).
 */
@Controller
@Conditional(FeedbackConfiguration.RegisteredViaBeansOnly.class)
@RequestMapping("/projects/{projectId}/supervision")
public class SupervisedProjectController {

    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
            .withZone(ServerTime.DISPLAY_ZONE);

    private final FeedbackAccess access;
    private final SupervisedProjectQueryService queryService;
    private final ObjectProvider<SubmissionHistoryService> submissionHistory;
    private ObjectProvider<GradingQuery> gradingQuery;

    public SupervisedProjectController(FeedbackAccess access,
                                       SupervisedProjectQueryService queryService,
                                       ObjectProvider<SubmissionHistoryService> submissionHistory) {
        this.access = access;
        this.queryService = queryService;
        this.submissionHistory = submissionHistory;
    }

    @Autowired
    void setGradingQuery(ObjectProvider<GradingQuery> gradingQuery) {
        this.gradingQuery = gradingQuery;
    }

    @GetMapping
    public String detail(@PathVariable String projectId,
                         @RequestParam(defaultValue = "0") String page,
                         HttpServletResponse response,
                         Model model) {
        var account = access.requireAccount();
        Long pid = parsePositiveId(projectId);
        // Kiểm tra quyền trước khi kiểm tra tham số phân trang.
        access.requireSupervisorForDetail(pid);
        int pageIndex = parsePage(page);

        SupervisedProjectView view = queryService.viewProject(pid, pageIndex);
        String supervisionPath = "/projects/" + pid + "/supervision";
        String submissionsPath = "/projects/" + pid + "/submissions";
        boolean subAvailable = submissionHistory != null && submissionHistory.getIfAvailable() != null;

        StatusBadge projectBadge = StatusBadge.project(view.project().status().name());
        String classStatusLabel = switch (view.classStatus()) {
            case PREPARING -> "Chuẩn bị";
            case ACTIVE -> "Đang hoạt động";
            case CLOSED -> "Đã kết thúc";
        };
        StatusBadge sheetBadge = view.gradingLock() == null
                ? null
                : StatusBadge.sheet(view.gradingLock().status().name());

        Map<String, String> projectDetails = new LinkedHashMap<>();
        projectDetails.put("Lớp học phần", view.classCode());
        projectDetails.put("Trạng thái lớp", classStatusLabel);
        projectDetails.put("Nhóm", view.group().name());
        projectDetails.put("Khóa thành viên", view.group().lockedAt() == null
                ? "Chưa khóa" : DISPLAY.format(view.group().lockedAt()));

        Map<String, String> assignmentDetails = new LinkedHashMap<>();
        assignmentDetails.put("Giảng viên hướng dẫn", view.advisorName());
        assignmentDetails.put("Tình trạng phân công", view.assignment().endedAt() == null
                ? "Còn hiệu lực" : "Đã kết thúc");
        assignmentDetails.put("Bắt đầu", DISPLAY.format(view.assignment().startedAt()));
        if (view.assignment().endedAt() != null) {
            assignmentDetails.put("Kết thúc", DISPLAY.format(view.assignment().endedAt()));
        }

        PageLinks paging = PageLinks.of(
                new PageRequest(pageIndex, SupervisedProjectQueryService.HISTORY_PAGE_SIZE, null, false),
                view.registrationHistory(),
                target -> supervisionPath + "?page=" + target);

        boolean gradingAvailable = gradingQuery != null && gradingQuery.getIfAvailable() != null;
        String gradingPath = "/projects/" + pid + "/grading";

        java.util.ArrayList<PageShell.Link> tabList = new java.util.ArrayList<>();
        tabList.add(new PageShell.Link("Hồ sơ & nhóm", supervisionPath, null));
        if (subAvailable) {
            tabList.add(new PageShell.Link("Bài nộp và phản hồi", submissionsPath, null));
        }
        if (gradingAvailable) {
            tabList.add(new PageShell.Link("Chấm điểm", gradingPath, null));
        }
        List<PageShell.Link> tabs = List.copyOf(tabList);

        java.util.ArrayList<PageShell.Link> navList = new java.util.ArrayList<>();
        navList.add(new PageShell.Link("Hồ sơ hướng dẫn", supervisionPath, null));
        if (subAvailable) {
            navList.add(new PageShell.Link("Bài nộp", submissionsPath, null));
        }
        if (gradingAvailable) {
            navList.add(new PageShell.Link("Chấm điểm", gradingPath, null));
        }
        List<PageShell.Link> navLinks = List.copyOf(navList);

        List<PageShell.Link> overviewLinks = List.of(
                new PageShell.Link("Bảng điều khiển", "/dashboard?classId=" + view.project().classId(), "\uf201"),
                new PageShell.Link("Kết quả đã công bố", "/reports/results?classId=" + view.project().classId(), "\uf080"));
        List<PageShell.Link> accountMenu = List.of(
                new PageShell.Link("Thông tin cá nhân", "/profile", "\uf007"),
                new PageShell.Link("Đổi mật khẩu", "/change-password", "\uf084"));
        model.addAttribute("shell", new PageShell(
                account.fullName(),
                "Giảng viên hướng dẫn",
                supervisionPath,
                List.of(
                        new PageShell.Group("Tổng quan", overviewLinks),
                        new PageShell.Group("Thực hiện đồ án", navLinks)),
                List.of(),
                null,
                accountMenu,
                List.of(new PageShell.Link("Hồ sơ hướng dẫn", supervisionPath, null))));
        model.addAttribute("page", new SupervisedProjectPage(
                view,
                projectBadge,
                classStatusLabel,
                sheetBadge,
                projectDetails,
                assignmentDetails,
                paging,
                tabs,
                subAvailable));
        model.addAttribute("supervisionPath", supervisionPath);
        model.addAttribute("submissionsPath", submissionsPath);
        model.addAttribute("display", DISPLAY);
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        return "assessment/feedback/project-detail";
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

    private static int parsePage(String value) {
        if (value == null || value.isBlank()) {
            return 0;
        }
        try {
            int page = Integer.parseInt(value);
            if (page >= 0) {
                return page;
            }
        } catch (NumberFormatException ignored) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        throw new ContractException(ErrorCode.VALIDATION_FAILED);
    }
}
