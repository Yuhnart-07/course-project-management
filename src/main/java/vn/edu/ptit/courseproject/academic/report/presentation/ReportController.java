package vn.edu.ptit.courseproject.academic.report.presentation;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import vn.edu.ptit.courseproject.academic.account.presentation.AcademicAdminNavigation;
import vn.edu.ptit.courseproject.academic.account.presentation.AcademicFormatters;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassSummary;
import vn.edu.ptit.courseproject.academic.report.application.ResultReportService;
import vn.edu.ptit.courseproject.assessment.contracts.dto.PersonalResult;
import vn.edu.ptit.courseproject.assessment.contracts.dto.PublishedRow;
import vn.edu.ptit.courseproject.shared.pagination.PageRequest;
import vn.edu.ptit.courseproject.shared.pagination.PageResult;
import vn.edu.ptit.courseproject.shared.pagination.ReportFilter;
import vn.edu.ptit.courseproject.shared.web.PageLinks;
import vn.edu.ptit.courseproject.shared.web.PageShell;

@NullMarked
@Controller
@Conditional(AcademicDatabaseCondition.class)
@RequestMapping("/reports/results")
public class ReportController {
    private static final int PAGE_SIZE = 20;

    private final ResultReportService service;

    private final org.springframework.beans.factory.ObjectProvider<vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery> assignments;

    public ReportController(ResultReportService service,
            org.springframework.beans.factory.ObjectProvider<vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery> assignments) {
        this.assignments = assignments;
        this.service = service;
    }

    @GetMapping
    public String results(
            @RequestParam(name = "classId", required = false) @Nullable Long classId,
            @RequestParam(name = "projectId", required = false) @Nullable Long projectId,
            @RequestParam(name = "assignmentId", required = false) @Nullable Long assignmentId,
            @RequestParam(name = "milestoneId", required = false) @Nullable Long milestoneId,
            @RequestParam(name = "page", defaultValue = "0") int page,
            Model model) {
        AccountRecord actor = service.requireActiveAccount();
        if (actor.userType() == UserType.STUDENT) {
            ResultReportService.StudentPersonalReportView report = service.loadStudentPersonalReport(classId, projectId);
            model.addAttribute("shell", report.classes().isEmpty()
                    ? AcademicAdminNavigation.shellFor(
                            actor,
                            AcademicAdminNavigation.RESULTS_PATH,
                            List.of(new PageShell.Link("Kết quả cá nhân", null, null)))
                    : AcademicAdminNavigation.classShell(
                            actor,
                            AcademicAdminNavigation.RESULTS_PATH,
                            "Kết quả cá nhân",
                            report.classes(),
                            report.selectedClassId()));
            model.addAttribute("classes", report.classes());
            model.addAttribute("selectedClassId", report.selectedClassId());
            model.addAttribute("projectId", report.projectId());
            model.addAttribute("personalResult", report.personalResult());
            model.addAttribute("fmt", AcademicFormatters.INSTANCE);
            return "academic/report/personal-result";
        }

        List<CourseClassSummary> classes = service.listReportClasses(actor);
        Long targetClassId = classId != null ? classId : (classes.isEmpty() ? null : classes.get(0).id());
        PageRequest pageRequest = new PageRequest(Math.max(page, 0), PAGE_SIZE, null, true);
        PageResult<PublishedRow> result = targetClassId == null
                ? new PageResult<>(List.of(), 0L)
                : service.searchPublishedResults(targetClassId, new ReportFilter(null, milestoneId, assignmentId), pageRequest);

        model.addAttribute("shell", AcademicAdminNavigation.classShell(actor,
                AcademicAdminNavigation.RESULTS_PATH, "Kết quả đã công bố", classes, targetClassId));
        model.addAttribute("milestoneId", milestoneId);
        var query = assignments.getIfAvailable();
        model.addAttribute("assignmentOptions", targetClassId == null || query == null ? List.of()
                : query.getVisibleAssignments(targetClassId).stream()
                        .filter(a -> a.status() == vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus.COMPLETED)
                        .toList());
        model.addAttribute("assignmentId", assignmentId);
        model.addAttribute("classes", classes);
        model.addAttribute("selectedClassId", targetClassId);
        model.addAttribute("results", result.items());
        model.addAttribute("fmt", AcademicFormatters.INSTANCE);
        model.addAttribute("canExportCsv", targetClassId != null && service.canExport(actor, targetClassId, result.total()));
        model.addAttribute("paging", PageLinks.of(pageRequest, result,
                p -> "/reports/results?page=" + p + (targetClassId != null ? "&classId=" + targetClassId : "")
                        + (milestoneId != null ? "&milestoneId=" + milestoneId : "")
                        + (assignmentId != null ? "&assignmentId=" + assignmentId : "")));
        return "academic/report/results";
    }

    @GetMapping("/personal/{projectId}")
    public String personalResult(@PathVariable Long projectId, Model model) {
        AccountRecord actor = service.requireActiveAccount();
        Optional<PersonalResult> personal = service.getPersonalResult(projectId);
        model.addAttribute("shell", AcademicAdminNavigation.shellFor(
                actor,
                AcademicAdminNavigation.RESULTS_PATH,
                List.of(new PageShell.Link("Kết quả cá nhân", null, null))));
        model.addAttribute("projectId", projectId);
        model.addAttribute("personalResult", personal.orElse(null));
        model.addAttribute("fmt", AcademicFormatters.INSTANCE);
        return "academic/report/personal-result";
    }

    @org.springframework.web.bind.annotation.PostMapping("/export")
    public ResponseEntity<byte[]> exportCsv(
            @RequestParam("classId") Long classId,
            @RequestParam(name = "milestoneId", required = false) @Nullable Long milestoneId,
            @RequestParam(name = "assignmentId", required = false) @Nullable Long assignmentId) {
        byte[] csv = service.exportPublishedResultsCsv(classId, new ReportFilter(null, milestoneId, assignmentId));
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType("text", "csv", StandardCharsets.UTF_8));
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("ket-qua-lop-" + classId + ".csv", StandardCharsets.UTF_8)
                .build());
        return ResponseEntity.ok().headers(headers).body(csv);
    }
}
