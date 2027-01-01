package vn.edu.ptit.courseproject.academic.dashboard.presentation;

import org.jspecify.annotations.NullMarked;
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

    public DashboardController(DashboardService service, ObjectProvider<MilestoneQuery> milestones) {
        this.milestones = milestones;
        this.service = service;
    }

    @GetMapping
    public String index(
            @RequestParam(name = "classId", required = false) @Nullable Long classId,
            @RequestParam(name = "status", required = false) @Nullable String status,
            @RequestParam(name = "milestoneId", required = false) @Nullable Long milestoneId,
            Model model) {
        AccountRecord actor = service.requireActiveAccount();
        DashboardView dashboard = service.buildDashboard(classId, new ReportFilter(status, milestoneId, null));
        var query = milestones.getIfAvailable();
        model.addAttribute("milestoneId", milestoneId);
        model.addAttribute("milestones", query != null && dashboard.selectedClass() != null
                && dashboard.submissionSummary() != null
                ? query.getClassMilestones(dashboard.selectedClass().id()) : java.util.List.of());

        model.addAttribute("shell", AcademicAdminNavigation.classShell(actor,
                AcademicAdminNavigation.DASHBOARD_PATH, "Bảng điều khiển", dashboard.classes(),
                dashboard.selectedClass() == null ? null : dashboard.selectedClass().id()));
        model.addAttribute("supervised", service.supervisedProjects(actor, dashboard));
        model.addAttribute("dashboard", dashboard);
        model.addAttribute("statusFilter", status == null ? "" : status.trim());
        model.addAttribute("fmt", AcademicFormatters.INSTANCE);
        return "academic/dashboard/index";
    }
}
