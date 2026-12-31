package vn.edu.ptit.courseproject.academic.dashboard.application;

import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.authentication.domain.AuthAccountRepository;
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
import vn.edu.ptit.courseproject.registration.contracts.dto.ExceptionSummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectSummary;
import vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.BusinessExceptionQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.EnrollmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.pagination.ReportFilter;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;

@NullMarked
@Service
@Conditional(AcademicDatabaseCondition.class)
public class DashboardService {
    private final CourseClassRepository classRepository;
    private final LecturerAllocationRepository lecturerRepository;
    private final AuthAccountRepository authAccountRepository;
    private final CurrentUser currentUser;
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
            AuthAccountRepository authAccountRepository,
            CurrentUser currentUser,
            ObjectProvider<EnrollmentQuery> enrollmentQueryProvider,
            ObjectProvider<ProjectQuery> projectQueryProvider,
            ObjectProvider<AssignmentQuery> assignmentQueryProvider,
            ObjectProvider<BusinessExceptionQuery> exceptionQueryProvider,
            ObjectProvider<SubmissionQuery> submissionQueryProvider,
            ObjectProvider<GradingQuery> gradingQueryProvider,
            ObjectProvider<PublishedResultQuery> publishedResultQueryProvider) {
        this.classRepository = Objects.requireNonNull(classRepository, "classRepository");
        this.lecturerRepository = Objects.requireNonNull(lecturerRepository, "lecturerRepository");
        this.authAccountRepository = Objects.requireNonNull(authAccountRepository, "authAccountRepository");
        this.currentUser = Objects.requireNonNull(currentUser, "currentUser");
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
        Long userId = currentUser.requireUserId();
        AccountRecord account = authAccountRepository.findByUserId(userId)
                .orElseThrow(() -> new ContractException(ErrorCode.ACCESS_DENIED));
        if (!account.enabled() || account.mustChangePassword()) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        return account;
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
            return new DashboardView(actor.userType(), false, classes, null, null, null, null, null, null, List.of());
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
            return new DashboardView(UserType.STUDENT, false, classes, detail, null, null, null, null, null, List.of());
        }

        ProjectQuery projectQuery = projectQueryProvider.getIfAvailable();
        ProjectSummary projectSummary = projectQuery == null ? null : projectQuery.getClassProjectSummary(targetClassId, filter);

        AssignmentQuery assignmentQuery = assignmentQueryProvider.getIfAvailable();
        CapacitySummary capacitySummary = (actor.userType() == UserType.ADMIN || isCoordinator) && assignmentQuery != null
                ? assignmentQuery.getCapacitySummary(targetClassId)
                : null;

        SubmissionQuery submissionQuery = submissionQueryProvider.getIfAvailable();
        ClassSubmissionSummary submissionSummary = submissionQuery == null
                ? null
                : submissionQuery.getClassSubmissionSummary(targetClassId, filter);

        GradingQuery gradingQuery = gradingQueryProvider.getIfAvailable();
        GradingSummary gradingSummary = gradingQuery == null
                ? null
                : gradingQuery.getClassGradingSummary(targetClassId, filter);

        PublishedResultQuery publishedQuery = publishedResultQueryProvider.getIfAvailable();
        PublishedSummary publishedSummary = publishedQuery == null
                ? null
                : publishedQuery.getPublishedResultSummary(targetClassId, filter);

        BusinessExceptionQuery exceptionQuery = exceptionQueryProvider.getIfAvailable();
        List<ExceptionSummary> openExceptions = (actor.userType() == UserType.ADMIN || isCoordinator) && exceptionQuery != null
                ? exceptionQuery.getOpenExceptions(targetClassId)
                : List.of();

        return new DashboardView(
                actor.userType(),
                isCoordinator,
                classes,
                detail,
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
            return classRepository.findByLecturerId(actor.userId());
        }
        EnrollmentQuery enrollmentQuery = enrollmentQueryProvider.getIfAvailable();
        if (enrollmentQuery == null) {
            return List.of();
        }
        return classRepository.findPage(null, 200, 0).stream()
                .filter(c -> enrollmentQuery.isInScope(c.id(), actor.userId()))
                .toList();
    }
}
