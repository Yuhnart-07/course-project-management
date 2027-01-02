package vn.edu.ptit.courseproject.academic.lookup.presentation;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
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
import vn.edu.ptit.courseproject.academic.account.presentation.AcademicFormatters;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassSummary;
import vn.edu.ptit.courseproject.academic.lookup.application.TopicAndRegistrationLookupService;
import vn.edu.ptit.courseproject.registration.contracts.dto.TopicSummary;
import vn.edu.ptit.courseproject.shared.pagination.PageRequest;
import vn.edu.ptit.courseproject.shared.pagination.PageResult;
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
            jakarta.servlet.http.HttpSession session,
            @RequestParam(name = "classId", required = false) @Nullable Long classId,
            @RequestParam(name = "q", required = false) @Nullable String keyword,
            @RequestParam(name = "page", defaultValue = "0") int page,
            Model model) {
        AccountRecord actor = service.requireActiveAccount();
        Long remembered = (Long) session.getAttribute("selectedClass");
        List<CourseClassSummary> classes = service.listAccessibleClasses(actor);
        Long targetClassId = classId != null ? classId : CourseClassSummary.preferredId(classes, remembered);
        PageRequest pageRequest = new PageRequest(Math.max(page, 0), PAGE_SIZE, null, true);

        String normalizedKeyword = keyword == null ? "" : keyword.trim();
        PageResult<TopicSummary> result = targetClassId == null
                ? new PageResult<>(List.of(), 0L)
                : service.searchTopics(targetClassId, normalizedKeyword, pageRequest);

        if (targetClassId != null) session.setAttribute("selectedClass", targetClassId);
        model.addAttribute("shell", AcademicAdminNavigation.classShell(actor,
                AcademicAdminNavigation.TOPICS_LOOKUP_PATH, "Tra cứu đề tài", classes, targetClassId));
        model.addAttribute("classes", classes);
        model.addAttribute("selectedClassId", targetClassId);
        model.addAttribute("keyword", normalizedKeyword);
        model.addAttribute("topics", result.items());
        model.addAttribute("paging", PageLinks.of(pageRequest, result,
                p -> "/lookup/topics?page=" + p
                        + (targetClassId != null ? "&classId=" + targetClassId : "")
                        + (!normalizedKeyword.isEmpty()
                                ? "&q=" + URLEncoder.encode(normalizedKeyword, StandardCharsets.UTF_8)
                                : "")));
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
                AcademicAdminNavigation.DASHBOARD_PATH,
                List.of(
                        new PageShell.Link("Bảng điều khiển", AcademicAdminNavigation.DASHBOARD_PATH + "?classId=" + data.project().classId(), null),
                        new PageShell.Link("Lịch sử hồ sơ", null, null))).forClass(data.project().classId(), actor.userType() != vn.edu.ptit.courseproject.academic.contracts.dto.UserType.LECTURER));
        model.addAttribute("historyTitle", data.title());
        model.addAttribute("project", data.project());
        model.addAttribute("items", data.history().items());
        model.addAttribute("fmt", AcademicFormatters.INSTANCE);
        model.addAttribute("paging", PageLinks.of(pageRequest, data.history(),
                p -> "/lookup/projects/" + projectId + "/history?page=" + p));
        return "academic/lookup/project-history";
    }
}
