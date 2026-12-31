package vn.edu.ptit.courseproject.academic.dashboard.application;

import java.util.List;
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
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus;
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
    @Transactional(readOnly = true)
    public DashboardView buildDashboard(@Nullable Long requestedClassId, ReportFilter filter) {
        AccountRecord actor = requireActiveAccount();
        List<CourseClassSummary> classes = accessibleClasses(actor);
        Long targetClassId = requestedClassId != null
                ? requestedClassId
                : (classes.isEmpty() ? null : classes.get(0).id());

        if (targetClassId == null) {
            return new DashboardView(actor.userType(), false, classes, null, null, null, null, null, null, null, List.of());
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
            return new DashboardView(UserType.STUDENT, false, classes, detail, null, null, null, null, null, null, List.of());
        }

        // C-07: Chuẩn hóa filter.status riêng cho từng hợp đồng để tránh gửi enum không hợp lệ gây VALIDATION_FAILED
        String normalizedStatus = filter.status() == null || filter.status().isBlank()
                ? null
                : filter.status().trim().toUpperCase(Locale.ROOT);
        ReportFilter projectFilter = new ReportFilter(
                isProjectStatus(normalizedStatus) ? normalizedStatus : null,
                filter.milestoneId(),
                filter.assignmentId());
        ReportFilter gradingFilter = new ReportFilter(
                isGradeSheetStatus(normalizedStatus) ? normalizedStatus : null,
                filter.milestoneId(),
                filter.assignmentId());
        ReportFilter publishedFilter = new ReportFilter(null, filter.milestoneId(), filter.assignmentId());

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
                : safeCall(() -> submissionQuery.getClassSubmissionSummary(targetClassId, projectFilter));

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
                classes,
                detail,
                enrollmentSummary,
                projectSummary,
                capacitySummary,
                submissionSummary,
                gradingSummary,
                publishedSummary,
                openExceptions);
    }

    private List<CourseClassSummary> accessibleClasses(AccountRecord actor) {
        if (actor.userType() == UserType.ADMIN) {
            return classRepository.findPage(null, 200, 0);
        }
        if (actor.userType() == UserType.LECTURER) {
            return classRepository.findByLecturerIdIncludingHistorical(actor.userId());
        }
        return classRepository.findPage(null, 200, 0).stream()
                .filter(c -> actorGuard.isStudentInScope(c.id(), actor.userId()))
                .toList();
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

    private static boolean isGradeSheetStatus(@Nullable String status) {
        if (status == null) {
            return false;
        }
        try {
            GradeSheetStatus.valueOf(status);
            return true;
        } catch (IllegalArgumentException ignored) {
            return false;
        }
    }
}
