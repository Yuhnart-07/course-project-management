package vn.edu.ptit.courseproject.academic.dashboard.application;

import java.util.List;
import vn.edu.ptit.courseproject.assessment.contracts.dto.SubmissionSummary;
import vn.edu.ptit.courseproject.shared.pagination.PageRequest;
import vn.edu.ptit.courseproject.registration.contracts.dto.AssignmentOption;
import vn.edu.ptit.courseproject.registration.contracts.query.GroupQuery;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Supplier;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.authentication.application.AcademicActorGuard;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassDetail;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassRepository;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassSummary;
import vn.edu.ptit.courseproject.academic.dashboard.application.dto.DashboardView;
import vn.edu.ptit.courseproject.academic.lecturer.domain.LecturerAllocationRepository;
import vn.edu.ptit.courseproject.assessment.contracts.dto.ClassSubmissionSummary;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradingSummary;
import vn.edu.ptit.courseproject.assessment.contracts.dto.PublishedSummary;
import vn.edu.ptit.courseproject.assessment.contracts.query.GradingQuery;
import vn.edu.ptit.courseproject.assessment.contracts.query.PublishedResultQuery;
import vn.edu.ptit.courseproject.assessment.contracts.query.SubmissionQuery;
import vn.edu.ptit.courseproject.registration.contracts.dto.CapacitySummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.EnrollmentSummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.ExceptionSummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectSummary;
import vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.BusinessExceptionQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.EnrollmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.pagination.ReportFilter;

@NullMarked
@Service
@Conditional(AcademicDatabaseCondition.class)
public class DashboardService {
    private final ObjectProvider<GroupQuery> groups;
    private final CourseClassRepository classRepository;
    private final LecturerAllocationRepository lecturerRepository;
    private final AcademicActorGuard actorGuard;
    private final ObjectProvider<EnrollmentQuery> enrollmentQueryProvider;
    private final ObjectProvider<ProjectQuery> projectQueryProvider;
    private final ObjectProvider<AssignmentQuery> assignmentQueryProvider;
    private final ObjectProvider<BusinessExceptionQuery> exceptionQueryProvider;
    private final ObjectProvider<SubmissionQuery> submissionQueryProvider;
    private final ObjectProvider<GradingQuery> gradingQueryProvider;
    private final ObjectProvider<PublishedResultQuery> publishedResultQueryProvider;

    public DashboardService(
            ObjectProvider<GroupQuery> groups,
            CourseClassRepository classRepository,
            LecturerAllocationRepository lecturerRepository,
            AcademicActorGuard actorGuard,
            ObjectProvider<EnrollmentQuery> enrollmentQueryProvider,
            ObjectProvider<ProjectQuery> projectQueryProvider,
            ObjectProvider<AssignmentQuery> assignmentQueryProvider,
            ObjectProvider<BusinessExceptionQuery> exceptionQueryProvider,
            ObjectProvider<SubmissionQuery> submissionQueryProvider,
            ObjectProvider<GradingQuery> gradingQueryProvider,
            ObjectProvider<PublishedResultQuery> publishedResultQueryProvider) {
        this.groups = groups;
        this.classRepository = Objects.requireNonNull(classRepository, "classRepository");
        this.lecturerRepository = Objects.requireNonNull(lecturerRepository, "lecturerRepository");
        this.actorGuard = Objects.requireNonNull(actorGuard, "actorGuard");
        this.enrollmentQueryProvider = Objects.requireNonNull(enrollmentQueryProvider, "enrollmentQueryProvider");
        this.projectQueryProvider = Objects.requireNonNull(projectQueryProvider, "projectQueryProvider");
        this.assignmentQueryProvider = Objects.requireNonNull(assignmentQueryProvider, "assignmentQueryProvider");
        this.exceptionQueryProvider = Objects.requireNonNull(exceptionQueryProvider, "exceptionQueryProvider");
        this.submissionQueryProvider = Objects.requireNonNull(submissionQueryProvider, "submissionQueryProvider");
        this.gradingQueryProvider = Objects.requireNonNull(gradingQueryProvider, "gradingQueryProvider");
        this.publishedResultQueryProvider = Objects.requireNonNull(publishedResultQueryProvider, "publishedResultQueryProvider");
    }

    @Transactional(readOnly = true)
    public AccountRecord requireActiveAccount() {
        return actorGuard.requireActiveActor();
    }

    /** UC-043 (GVPT), UC-045 (GVHD), UC-047 (SV), UC-068 (Phòng Giáo vụ): Bảng điều khiển theo quyền. */
    public DashboardView buildDashboard(@Nullable Long requestedClassId, ReportFilter filter) {
        return buildDashboard(requestedClassId, filter, null);
    }

    public DashboardView buildDashboard(@Nullable Long requestedClassId, ReportFilter filter,
            @Nullable Long remembered) {
        AccountRecord actor = requireActiveAccount();
        List<CourseClassSummary> classes = accessibleClasses(actor);
        Long targetClassId = requestedClassId != null ? requestedClassId
                : CourseClassSummary.preferredId(classes, remembered);

        if (targetClassId == null) {
            return new DashboardView(actor.userType(), false, false, classes, null, null, null, null, null, null, null, List.of(), null, false);
        }

        boolean inAccessible = classes.stream().anyMatch(c -> c.id().equals(targetClassId));
        if (!inAccessible) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }

        CourseClassDetail detail = classRepository.findDetailById(targetClassId)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
        boolean isCoordinator = actor.userType() == UserType.LECTURER
                && lecturerRepository.isCurrentCoordinator(targetClassId, actor.userId());

        if (actor.userType() == UserType.STUDENT) {
            var project = enrollmentQueryProvider.getObject().getMyProject(targetClassId).orElse(null);
            boolean official = project != null && project.status() != ProjectStatus.DRAFT
                    && groups.getObject().isOfficialMember(project.projectId(), actor.userId());
            return new DashboardView(UserType.STUDENT, false, true, classes, detail, null, null, null, null, null, null, List.of(),
                    project, official);
        }

        // C-07: Chuẩn hóa filter.status riêng cho từng hợp đồng để tránh gửi enum không hợp lệ gây VALIDATION_FAILED
        String normalizedStatus = filter.status() == null || filter.status().isBlank()
                ? null
                : filter.status().trim().toUpperCase(Locale.ROOT);
        ReportFilter projectFilter = new ReportFilter(
                isProjectStatus(normalizedStatus) ? normalizedStatus : null,
                null,
                filter.assignmentId());
        ReportFilter gradingFilter = new ReportFilter(null, null, filter.assignmentId());
        ReportFilter publishedFilter = new ReportFilter(null, null, filter.assignmentId());

        boolean classLevelViewer = actor.userType() == UserType.ADMIN || isCoordinator;

        EnrollmentQuery enrollmentQuery = enrollmentQueryProvider.getIfAvailable();
        EnrollmentSummary enrollmentSummary = classLevelViewer && enrollmentQuery != null
                ? safeCall(() -> enrollmentQuery.getEnrollmentSummary(targetClassId))
                : null;

        ProjectQuery projectQuery = projectQueryProvider.getIfAvailable();
        ProjectSummary projectSummary = projectQuery == null
                ? null
                : safeCall(() -> projectQuery.getClassProjectSummary(targetClassId, projectFilter));

        AssignmentQuery assignmentQuery = assignmentQueryProvider.getIfAvailable();
        CapacitySummary capacitySummary = classLevelViewer && assignmentQuery != null
                ? safeCall(() -> assignmentQuery.getCapacitySummary(targetClassId))
                : null;

        SubmissionQuery submissionQuery = submissionQueryProvider.getIfAvailable();
        ClassSubmissionSummary submissionSummary = submissionQuery == null
                ? null
                : safeCall(() -> submissionQuery.getClassSubmissionSummary(targetClassId,
                        new ReportFilter(projectFilter.status(), filter.milestoneId(), filter.assignmentId())));

        GradingQuery gradingQuery = gradingQueryProvider.getIfAvailable();
        GradingSummary gradingSummary = gradingQuery == null
                ? null
                : safeCall(() -> gradingQuery.getClassGradingSummary(targetClassId, gradingFilter));

        PublishedResultQuery publishedQuery = publishedResultQueryProvider.getIfAvailable();
        PublishedSummary publishedSummary = publishedQuery == null
                ? null
                : safeCall(() -> publishedQuery.getPublishedResultSummary(targetClassId, publishedFilter));

        BusinessExceptionQuery exceptionQuery = exceptionQueryProvider.getIfAvailable();
        List<ExceptionSummary> openExceptions = classLevelViewer && exceptionQuery != null
                ? exceptionQuery.getOpenExceptions(targetClassId)
                : List.of();

        return new DashboardView(
                actor.userType(),
                isCoordinator,
                actor.userType() == UserType.ADMIN || actorGuard.hasActiveAllocation(targetClassId, actor.userId()),
                classes,
                detail,
                enrollmentSummary,
                projectSummary,
                capacitySummary,
                submissionSummary,
                gradingSummary,
                publishedSummary,
                openExceptions, null, false);
    }

    public @Nullable SubmissionSummary groupSubmissions(Long projectId) {
        var query = submissionQueryProvider.getIfAvailable();
        return query == null ? null : safeCall(() -> query.getSubmissionSummary(projectId));
    }

    public @Nullable ProjectSummary classTotals(DashboardView dashboard, @Nullable String status) {
        if (dashboard.selectedClass() == null || dashboard.projectSummary() == null
                || status == null || status.isBlank()) return dashboard.projectSummary();
        return safeCall(() -> projectQueryProvider.getObject().getClassProjectSummary(
                dashboard.selectedClass().id(), new ReportFilter(null, null, null)));
    }

    public record GroupInfo(@Nullable String title, @Nullable Long supervisorId) {}

    public GroupInfo groupInfo(Long projectId) {
        var projects = projectQueryProvider.getObject();
        var project = projects.getProject(projectId);
        var history = projects.getProjectHistory(projectId, new PageRequest(0, 1, "revisionNo", true));
        return new GroupInfo(history.items().isEmpty() ? null : history.items().get(0).snapshot().title(),
                project.supervisorId());
    }

    public List<AssignmentOption> supervisedProjects(AccountRecord actor, DashboardView dashboard) {
        var selected = dashboard.selectedClass();
        if (actor.userType() != UserType.LECTURER || selected == null) return List.of();
        var assignments = assignmentQueryProvider.getObject().getVisibleAssignments(selected.id());
        if (!dashboard.coordinatorOfSelectedClass()) return assignments;

        // Coordinators see the whole class in reports, but only their own projects here.
        var projects = projectQueryProvider.getObject();
        return assignments.stream().filter(option -> {
            var project = projects.getProject(option.projectId());
            if (!selected.id().equals(project.classId()) || project.status() != option.status()
                    || !actor.userId().equals(project.supervisorId())) return false;
            return switch (project.status()) {
                case COMPLETED, NOT_COMPLETED -> project.currentAssignmentId() == null;
                default -> option.assignmentId().equals(project.currentAssignmentId());
            };
        }).toList();
    }

    private List<CourseClassSummary> accessibleClasses(AccountRecord actor) {
        if (actor.userType() == UserType.ADMIN) {
            return classRepository.findAllSummaries();
        }
        if (actor.userType() == UserType.LECTURER) {
            return classRepository.findByLecturerIdIncludingHistorical(actor.userId());
        }
        return classRepository.findSummariesByIds(actorGuard.myClassIds());
    }

    private static <T> @Nullable T safeCall(Supplier<T> supplier) {
        try {
            return supplier.get();
        } catch (ContractException ex) {
            if (ex.code() == ErrorCode.ACCESS_DENIED) {
                return null;
            }
            throw ex;
        }
    }

    private static boolean isProjectStatus(@Nullable String status) {
        if (status == null) {
            return false;
        }
        try {
            ProjectStatus.valueOf(status);
            return true;
        } catch (IllegalArgumentException ignored) {
            return false;
        }
    }

}
