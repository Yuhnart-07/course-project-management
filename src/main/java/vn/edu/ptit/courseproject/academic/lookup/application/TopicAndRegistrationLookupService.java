package vn.edu.ptit.courseproject.academic.lookup.application;

import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.authentication.domain.AuthAccountRepository;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassRepository;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassSummary;
import vn.edu.ptit.courseproject.academic.lecturer.domain.LecturerAllocationRepository;
import vn.edu.ptit.courseproject.registration.contracts.dto.HistoryItem;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectContext;
import vn.edu.ptit.courseproject.registration.contracts.dto.TopicSummary;
import vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.EnrollmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.GroupQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.TopicQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.pagination.PageRequest;
import vn.edu.ptit.courseproject.shared.pagination.PageResult;
import vn.edu.ptit.courseproject.shared.pagination.ReportFilter;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;

@NullMarked
@Service
@Conditional(AcademicDatabaseCondition.class)
public class TopicAndRegistrationLookupService {
    private final CourseClassRepository classRepository;
    private final LecturerAllocationRepository lecturerRepository;
    private final AuthAccountRepository authAccountRepository;
    private final CurrentUser currentUser;
    private final ObjectProvider<EnrollmentQuery> enrollmentQueryProvider;
    private final ObjectProvider<TopicQuery> topicQueryProvider;
    private final ObjectProvider<ProjectQuery> projectQueryProvider;
    private final ObjectProvider<GroupQuery> groupQueryProvider;
    private final ObjectProvider<AssignmentQuery> assignmentQueryProvider;

    public TopicAndRegistrationLookupService(
            CourseClassRepository classRepository,
            LecturerAllocationRepository lecturerRepository,
            AuthAccountRepository authAccountRepository,
            CurrentUser currentUser,
            ObjectProvider<EnrollmentQuery> enrollmentQueryProvider,
            ObjectProvider<TopicQuery> topicQueryProvider,
            ObjectProvider<ProjectQuery> projectQueryProvider,
            ObjectProvider<GroupQuery> groupQueryProvider,
            ObjectProvider<AssignmentQuery> assignmentQueryProvider) {
        this.classRepository = Objects.requireNonNull(classRepository, "classRepository");
        this.lecturerRepository = Objects.requireNonNull(lecturerRepository, "lecturerRepository");
        this.authAccountRepository = Objects.requireNonNull(authAccountRepository, "authAccountRepository");
        this.currentUser = Objects.requireNonNull(currentUser, "currentUser");
        this.enrollmentQueryProvider = Objects.requireNonNull(enrollmentQueryProvider, "enrollmentQueryProvider");
        this.topicQueryProvider = Objects.requireNonNull(topicQueryProvider, "topicQueryProvider");
        this.projectQueryProvider = Objects.requireNonNull(projectQueryProvider, "projectQueryProvider");
        this.groupQueryProvider = Objects.requireNonNull(groupQueryProvider, "groupQueryProvider");
        this.assignmentQueryProvider = Objects.requireNonNull(assignmentQueryProvider, "assignmentQueryProvider");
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

    @Transactional(readOnly = true)
    public List<CourseClassSummary> listAccessibleClasses(AccountRecord actor) {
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

    /** UC-019 (GV phụ trách lớp) & UC-020 (Sinh viên): Tra cứu đề tài đúng phạm vi lớp. */
    @Transactional(readOnly = true)
    public PageResult<TopicSummary> searchTopics(Long classId, ReportFilter filter, PageRequest page) {
        AccountRecord actor = requireActiveAccount();
        if (classRepository.findById(classId).isEmpty()) {
            throw new ContractException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        if (!canViewClassTopics(actor, classId)) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        TopicQuery topicQuery = topicQueryProvider.getIfAvailable();
        if (topicQuery == null) {
            return new PageResult<>(List.of(), 0L);
        }
        return topicQuery.searchTopics(classId, filter, page);
    }

    /** UC-021: Xem hồ sơ đăng ký và lịch sử xét duyệt theo phạm vi quyền. */
    @Transactional(readOnly = true)
    public ProjectHistoryResult getProjectHistory(Long projectId, PageRequest page) {
        AccountRecord actor = requireActiveAccount();
        ProjectQuery projectQuery = projectQueryProvider.getIfAvailable();
        if (projectQuery == null) {
            throw new ContractException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        ProjectContext context = projectQuery.getProject(projectId);
        if (!canViewProjectHistory(actor, context)) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        PageResult<HistoryItem> history = projectQuery.getProjectHistory(projectId, page);
        return new ProjectHistoryResult(context, history);
    }

    private boolean canViewClassTopics(AccountRecord actor, Long classId) {
        if (actor.userType() == UserType.ADMIN) {
            return true;
        }
        if (actor.userType() == UserType.LECTURER) {
            return lecturerRepository.isCurrentCoordinator(classId, actor.userId())
                    || lecturerRepository.findByClassIdAndLecturerId(classId, actor.userId())
                            .map(r -> r.isActive())
                            .orElse(false);
        }
        EnrollmentQuery enrollmentQuery = enrollmentQueryProvider.getIfAvailable();
        return enrollmentQuery != null && enrollmentQuery.isInScope(classId, actor.userId());
    }

    private boolean canViewProjectHistory(AccountRecord actor, ProjectContext context) {
        if (actor.userType() == UserType.ADMIN) {
            return true;
        }
        if (actor.userType() == UserType.LECTURER) {
            if (lecturerRepository.isCurrentCoordinator(context.classId(), actor.userId())) {
                return true;
            }
            if (actor.userId().equals(context.supervisorId())) {
                return true;
            }
            AssignmentQuery assignmentQuery = assignmentQueryProvider.getIfAvailable();
            return assignmentQuery != null
                    && assignmentQuery.getFinalAssignment(context.projectId())
                            .map(a -> actor.userId().equals(a.lecturerId()))
                            .orElse(false);
        }
        GroupQuery groupQuery = groupQueryProvider.getIfAvailable();
        return groupQuery != null && groupQuery.isOfficialMember(context.projectId(), actor.userId());
    }

    public record ProjectHistoryResult(ProjectContext project, PageResult<HistoryItem> history) {
    }
}
