package vn.edu.ptit.courseproject.academic.dashboard.presentation;

import java.util.List;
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
import vn.edu.ptit.courseproject.shared.web.PageShell;

@NullMarked
@Controller
@Conditional(AcademicDatabaseCondition.class)
@RequestMapping("/dashboard")
public class DashboardController {
    private final DashboardService service;

    public DashboardController(DashboardService service) {
        this.service = service;
    }

    @GetMapping
    public String index(
            @RequestParam(name = "classId", required = false) @Nullable Long classId,
            @RequestParam(name = "status", required = false) @Nullable String status,
            Model model) {
        AccountRecord actor = service.requireActiveAccount();
        DashboardView dashboard = service.buildDashboard(classId, new ReportFilter(status, null, null));

        List<PageShell.Link> classLinks = dashboard.classes().stream()
                .map(c -> new PageShell.Link(c.code(), AcademicAdminNavigation.DASHBOARD_PATH + "?classId=" + c.id(), null))
                .toList();
        String currentClassLabel = dashboard.selectedClass() == null ? null : dashboard.selectedClass().code();

        model.addAttribute("shell", AcademicAdminNavigation.shellFor(
                actor,
                AcademicAdminNavigation.DASHBOARD_PATH,
                List.of(new PageShell.Link("Bảng điều khiển", null, null)),
                classLinks,
                currentClassLabel));
        model.addAttribute("dashboard", dashboard);
        model.addAttribute("statusFilter", status == null ? "" : status.trim());
        model.addAttribute("fmt", AcademicFormatters.INSTANCE);
        return "academic/dashboard/index";
    }
}
