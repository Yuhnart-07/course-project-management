package vn.edu.ptit.courseproject.academic.lookup.presentation;

import java.util.List;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import vn.edu.ptit.courseproject.academic.account.presentation.AcademicAdminNavigation;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassSummary;
import vn.edu.ptit.courseproject.academic.lookup.application.TopicAndRegistrationLookupService;
import vn.edu.ptit.courseproject.registration.contracts.dto.TopicSummary;
import vn.edu.ptit.courseproject.shared.pagination.PageRequest;
import vn.edu.ptit.courseproject.shared.pagination.PageResult;
import vn.edu.ptit.courseproject.shared.pagination.ReportFilter;
import vn.edu.ptit.courseproject.shared.web.PageLinks;
import vn.edu.ptit.courseproject.shared.web.PageShell;

@NullMarked
@Controller
@Conditional(AcademicDatabaseCondition.class)
@RequestMapping("/lookup")
public class LookupController {
    private static final int PAGE_SIZE = 20;

    private final TopicAndRegistrationLookupService service;

    public LookupController(TopicAndRegistrationLookupService service) {
        this.service = service;
    }

    @GetMapping("/topics")
    public String searchTopics(
            @RequestParam(name = "classId", required = false) @Nullable Long classId,
            @RequestParam(name = "status", required = false) @Nullable String status,
            @RequestParam(name = "page", defaultValue = "0") int page,
            Model model) {
        AccountRecord actor = service.requireActiveAccount();
        List<CourseClassSummary> classes = service.listAccessibleClasses(actor);
        Long targetClassId = classId != null ? classId : (classes.isEmpty() ? null : classes.get(0).id());
        PageRequest pageRequest = new PageRequest(Math.max(page, 0), PAGE_SIZE, null, true);

        PageResult<TopicSummary> result = targetClassId == null
                ? new PageResult<>(List.of(), 0L)
                : service.searchTopics(targetClassId, new ReportFilter(status, null, null), pageRequest);

        model.addAttribute("shell", AcademicAdminNavigation.shellFor(
                actor,
                AcademicAdminNavigation.TOPICS_LOOKUP_PATH,
                List.of(new PageShell.Link("Tra cứu đề tài", null, null))));
        model.addAttribute("classes", classes);
        model.addAttribute("selectedClassId", targetClassId);
        model.addAttribute("statusFilter", status == null ? "" : status);
        model.addAttribute("topics", result.items());
        model.addAttribute("paging", PageLinks.of(pageRequest, result,
                p -> "/lookup/topics?page=" + p
                        + (targetClassId != null ? "&classId=" + targetClassId : "")
                        + (status != null && !status.isBlank() ? "&status=" + status : "")));
        return "academic/lookup/topics";
    }

    @GetMapping("/projects/{projectId}/history")
    public String projectHistory(
            @PathVariable Long projectId,
            @RequestParam(name = "page", defaultValue = "0") int page,
            Model model) {
        AccountRecord actor = service.requireActiveAccount();
        PageRequest pageRequest = new PageRequest(Math.max(page, 0), PAGE_SIZE, null, true);
        var data = service.getProjectHistory(projectId, pageRequest);

        model.addAttribute("shell", AcademicAdminNavigation.shellFor(
                actor,
                AcademicAdminNavigation.TOPICS_LOOKUP_PATH,
                List.of(
                        new PageShell.Link("Tra cứu đề tài", AcademicAdminNavigation.TOPICS_LOOKUP_PATH, null),
                        new PageShell.Link("Lịch sử hồ sơ #" + projectId, null, null))));
        model.addAttribute("project", data.project());
        model.addAttribute("items", data.history().items());
        model.addAttribute("paging", PageLinks.of(pageRequest, data.history(),
                p -> "/lookup/projects/" + projectId + "/history?page=" + p));
        return "academic/lookup/project-history";
    }
}
