package vn.edu.ptit.courseproject.assessment.milestone.presentation;

import java.time.format.DateTimeFormatter;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import vn.edu.ptit.courseproject.assessment.submission.application.SubmissionHistoryService;
import java.util.List;
import org.springframework.context.annotation.Conditional;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.MilestoneConfiguration;
import vn.edu.ptit.courseproject.academic.contracts.dto.AccountSummary;
import vn.edu.ptit.courseproject.assessment.milestone.application.MilestoneQueryService;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.ProjectMilestoneView;
import vn.edu.ptit.courseproject.shared.time.ServerTime;
import vn.edu.ptit.courseproject.shared.web.PageShell;

/**
 * UI07 · UC-069: Sinh viên xem các mốc nộp và lịch hiệu lực của nhóm.
 * Đăng ký bean qua MilestoneConfiguration để tránh quét khi thiếu hợp đồng M2/M3.
 */
@Controller
@Conditional(MilestoneConfiguration.RegisteredViaBeansOnly.class)
@RequestMapping("/projects/{projectId}/milestones")
public class ProjectMilestoneController {

    private static final DateTimeFormatter DISPLAY_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final MilestoneQueryService queryService;
    private final ServerTime serverTime;
    private ObjectProvider<SubmissionHistoryService> submissionHistory;

    public ProjectMilestoneController(MilestoneQueryService queryService, ServerTime serverTime) {
        this.queryService = queryService;
        this.serverTime = serverTime;
    }

    @Autowired
    void setSubmissionHistory(ObjectProvider<SubmissionHistoryService> submissionHistory) {
        this.submissionHistory = submissionHistory;
    }

    @GetMapping
    public String view(@PathVariable Long projectId, Model model) {
        AccountSummary actor = queryService.requireOfficialMember(projectId);
        ProjectMilestoneView view = queryService.getProjectMilestonesForStudent(projectId);
        String path = "/projects/" + projectId + "/milestones";

        model.addAttribute("shell", new PageShell(
                actor.fullName(),
                "Sinh viên",
                path,
                List.of(new PageShell.Group("Thực hiện đồ án",
                        List.of(new PageShell.Link("Mốc nộp của nhóm", path, "\uf073")))),
                List.of(),
                null,
                List.of(),
                List.of(new PageShell.Link("Mốc nộp của nhóm", path, null))));
        model.addAttribute("view", view);
        model.addAttribute("displayFmt", DISPLAY_FMT);
        model.addAttribute("zone", ServerTime.DISPLAY_ZONE);
        model.addAttribute("serverNow", serverTime.now());
        model.addAttribute("submissionAvailable", submissionHistory != null
                && submissionHistory.getIfAvailable() != null);
        return "assessment/milestone/project-schedule";
    }
}
