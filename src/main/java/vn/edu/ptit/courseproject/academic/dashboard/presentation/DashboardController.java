package vn.edu.ptit.courseproject.academic.dashboard.presentation;

import java.util.Comparator;
import java.time.Instant;
import java.util.ArrayList;
import vn.edu.ptit.courseproject.academic.contracts.query.AccountQuery;
import vn.edu.ptit.courseproject.assessment.contracts.dto.SubmissionSummary;
import vn.edu.ptit.courseproject.shared.time.ServerTime;
import java.util.List;
import org.jspecify.annotations.NullMarked;
import vn.edu.ptit.courseproject.assessment.contracts.dto.EffectiveSchedule;
import vn.edu.ptit.courseproject.assessment.contracts.dto.Milestone;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import vn.edu.ptit.courseproject.academic.account.presentation.AcademicAdminNavigation;
import vn.edu.ptit.courseproject.academic.account.presentation.AcademicFormatters;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.dashboard.application.DashboardService;
import vn.edu.ptit.courseproject.academic.dashboard.application.dto.DashboardView;
import vn.edu.ptit.courseproject.shared.pagination.ReportFilter;
import vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery;
import org.springframework.beans.factory.ObjectProvider;

@NullMarked
@Controller
@Conditional(AcademicDatabaseCondition.class)
@RequestMapping("/dashboard")
public class DashboardController {
    private final DashboardService service;

    private final ObjectProvider<MilestoneQuery> milestones;

    private final ServerTime time;
    private final AccountQuery accounts;

    public DashboardController(DashboardService service, ObjectProvider<MilestoneQuery> milestones,
            ServerTime time, AccountQuery accounts) {
        this.time = time;
        this.accounts = accounts;
        this.milestones = milestones;
        this.service = service;
    }

    @GetMapping
    public String index(
            jakarta.servlet.http.HttpSession session,
            @RequestParam(name = "classId", required = false) @Nullable Long classId,
            @RequestParam(name = "status", required = false) @Nullable String status,
            @RequestParam(name = "milestoneId", required = false) @Nullable Long milestoneId,
            Model model) {
        AccountRecord actor = service.requireActiveAccount();
        Long remembered = (Long) session.getAttribute("selectedClass");
        DashboardView dashboard = service.buildDashboard(classId, new ReportFilter(status, milestoneId, null), remembered);
        var query = milestones.getIfAvailable();
        model.addAttribute("milestoneId", milestoneId);
        var schedules = query != null && dashboard.selectedClass() != null
                && dashboard.submissionSummary() != null
                ? query.getClassMilestones(dashboard.selectedClass().id()).stream()
                        .sorted(Comparator.comparing(Milestone::dueAt).thenComparing(Milestone::milestoneId)).toList()
                : List.<Milestone>of();
        model.addAttribute("milestones", schedules);
        if (dashboard.submissionSummary() != null) {
            var counts = dashboard.submissionSummary().byMilestone();
            var rows = new ArrayList<SubmissionRow>();
            var remaining = new java.util.LinkedHashSet<>(counts.keySet());
            for (var schedule : schedules) {
                if (remaining.remove(schedule.milestoneId())) {
                    rows.add(new SubmissionRow(schedule, counts.get(schedule.milestoneId())));
                }
            }
            remaining.forEach(id -> rows.add(new SubmissionRow(null, counts.get(id))));
            model.addAttribute("submissionRows", rows);
        }
        var project = dashboard.studentProject();
        List<Delivery> deliveries = List.of();
        if (dashboard.officialMember() && project != null) {
            var info = service.groupInfo(project.projectId());
            model.addAttribute("topicTitle", info.title());
            if (info.supervisorId() != null) {
                var supervisor = accounts.getAccount(info.supervisorId());
                if (supervisor != null) model.addAttribute("advisorName", supervisor.fullName());
            }
            if (project.status() == ProjectStatus.IN_PROGRESS || project.status() == ProjectStatus.FINAL_SUBMITTED
                    || project.status() == ProjectStatus.GRADING || project.status() == ProjectStatus.GRADED) {
                var summary = service.groupSubmissions(project.projectId());
                if (summary == null) model.addAttribute("scheduleUnavailable", true);
                else deliveries = deliveries(summary, time.now().truncatedTo(java.time.temporal.ChronoUnit.MICROS));
            }
        }
        model.addAttribute("deliveries", deliveries);
        var totals = service.classTotals(dashboard, status);
        model.addAttribute("projectTotals", totals);
        model.addAttribute("readyForAssignment", totals == null ? 0L
                : totals.countsByStatus().getOrDefault(ProjectStatus.APPROVED, 0L));
        model.addAttribute("projectStates", ProjectStatus.values());

        model.addAttribute("shell", AcademicAdminNavigation.classShell(actor,
                AcademicAdminNavigation.DASHBOARD_PATH, "Bảng điều khiển", dashboard.classes(),
                dashboard.selectedClass() == null ? null : dashboard.selectedClass().id(),
                actor.userType() != vn.edu.ptit.courseproject.academic.contracts.dto.UserType.LECTURER
                        || dashboard.coordinatorOfSelectedClass() || dashboard.publishedSummary() != null));
        model.addAttribute("supervised", service.supervisedProjects(actor, dashboard));
        model.addAttribute("dashboard", dashboard);
        model.addAttribute("statusFilter", status == null ? "" : status.trim());
        model.addAttribute("fmt", AcademicFormatters.INSTANCE);
        if (dashboard.selectedClass() == null) session.removeAttribute("selectedClass");
        else session.setAttribute("selectedClass", dashboard.selectedClass().id());
        return "academic/dashboard/index";
    }

    public record SubmissionRow(@Nullable Milestone schedule,
            vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneCounts counts) {}

    public record Delivery(EffectiveSchedule schedule, String label, boolean submitted, boolean closed,
            boolean upcoming, boolean overdue) {}

    private static List<Delivery> deliveries(SubmissionSummary summary, Instant now) {
        var rows = new ArrayList<Delivery>();
        for (var schedule : summary.milestones()) {
            var version = summary.latestVersions().get(schedule.milestoneId());
            boolean closed = schedule.gradingLocked() || now.isAfter(schedule.closesAt());
            boolean upcoming = now.isBefore(schedule.opensAt());
            boolean overdue = !closed && now.isAfter(schedule.dueAt()) && version == null;
            String label;
            if (version != null) {
                var late = summary.classifications().get(schedule.milestoneId());
                label = (late == null ? "Đã nộp" : late ? "Đã nộp trễ" : "Đã nộp đúng hạn") + " · v" + version;
            } else if (upcoming) label = "Chưa mở";
            else if (overdue) label = "Quá hạn · Chưa nộp";
            else label = "Chưa nộp";
            rows.add(new Delivery(schedule, label, version != null, closed, upcoming, overdue));
        }
        rows.sort(Comparator.comparing((Delivery d) -> d.closed() || d.submitted())
                .thenComparing(d -> d.schedule().dueAt()).thenComparing(d -> d.schedule().milestoneId()));
        return rows;
    }
}
