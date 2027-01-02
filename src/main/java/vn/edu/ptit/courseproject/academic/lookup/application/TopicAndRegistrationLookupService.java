package vn.edu.ptit.courseproject.academic.lookup.application;

import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.authentication.application.AcademicActorGuard;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassRepository;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassSummary;
import vn.edu.ptit.courseproject.academic.lecturer.domain.LecturerAllocationRepository;
import vn.edu.ptit.courseproject.registration.contracts.dto.HistoryItem;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectContext;
import vn.edu.ptit.courseproject.registration.contracts.dto.TopicSummary;
import vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.GroupQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.TopicQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.pagination.PageRequest;
import vn.edu.ptit.courseproject.shared.pagination.PageResult;
import vn.edu.ptit.courseproject.shared.pagination.ReportFilter;

@NullMarked
@Service
@Conditional(AcademicDatabaseCondition.class)
public class TopicAndRegistrationLookupService {
    private final CourseClassRepository classRepository;
    private final LecturerAllocationRepository lecturerRepository;
    private final AcademicActorGuard actorGuard;
    private final ObjectProvider<TopicQuery> topicQueryProvider;
    private final ObjectProvider<ProjectQuery> projectQueryProvider;
    private final ObjectProvider<GroupQuery> groupQueryProvider;
    private final ObjectProvider<AssignmentQuery> assignmentQueryProvider;

    public TopicAndRegistrationLookupService(
            CourseClassRepository classRepository,
            LecturerAllocationRepository lecturerRepository,
            AcademicActorGuard actorGuard,
            ObjectProvider<TopicQuery> topicQueryProvider,
            ObjectProvider<ProjectQuery> projectQueryProvider,
            ObjectProvider<GroupQuery> groupQueryProvider,
            ObjectProvider<AssignmentQuery> assignmentQueryProvider) {
        this.classRepository = Objects.requireNonNull(classRepository, "classRepository");
        this.lecturerRepository = Objects.requireNonNull(lecturerRepository, "lecturerRepository");
        this.actorGuard = Objects.requireNonNull(actorGuard, "actorGuard");
        this.topicQueryProvider = Objects.requireNonNull(topicQueryProvider, "topicQueryProvider");
        this.projectQueryProvider = Objects.requireNonNull(projectQueryProvider, "projectQueryProvider");
        this.groupQueryProvider = Objects.requireNonNull(groupQueryProvider, "groupQueryProvider");
        this.assignmentQueryProvider = Objects.requireNonNull(assignmentQueryProvider, "assignmentQueryProvider");
    }

    @Transactional(readOnly = true)
    public AccountRecord requireActiveAccount() {
        return actorGuard.requireActiveActor();
    }

    @Transactional(readOnly = true)
    public List<CourseClassSummary> listAccessibleClasses(AccountRecord actor) {
        if (actor.userType() == UserType.ADMIN) {
            return classRepository.findAllSummaries();
        }
        if (actor.userType() == UserType.LECTURER) {
            // UC-019: Chỉ GV phụ trách lớp hiện hành được tra cứu kho đề tài lớp
            return classRepository.findByCoordinatorId(actor.userId());
        }
        return classRepository.findSummariesByIds(actorGuard.myClassIds());
    }

    /** UC-019 (GV phụ trách lớp) & UC-020 (Sinh viên): Tra cứu đề tài đúng phạm vi lớp. */
    @Transactional(readOnly = true)
    public PageResult<TopicSummary> searchTopics(Long classId, ReportFilter filter, PageRequest page) {
        return searchTopics(classId, "", page);
    }

    @Transactional(readOnly = true)
    public PageResult<TopicSummary> searchTopics(Long classId, String keyword, PageRequest page) {
        AccountRecord actor = requireActiveAccount();
        if (!canViewClassTopics(actor, classId)) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        if (classRepository.findById(classId).isEmpty()) {
            throw new ContractException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        TopicQuery topicQuery = topicQueryProvider.getIfAvailable();
        if (topicQuery == null) {
            return new PageResult<>(List.of(), 0L);
        }
        // C-07: Không truyền status tùy ý sang TopicQuery của M2 để tránh VALIDATION_FAILED
        var filter = new ReportFilter(null, null, null);
        if (keyword.isBlank()) {
            return topicQuery.searchTopics(classId, filter, page);
        }
        String term = keyword.trim().toLowerCase(java.util.Locale.ROOT);
        long start = (long) page.page() * page.size();
        long matches = 0;
        var items = new java.util.ArrayList<TopicSummary>();
        int batch = 200;
        long total = -1;
        for (int index = 0; total < 0 || (long) index * batch < total; index++) {
            var source = topicQuery.searchTopics(classId, filter,
                    new PageRequest(index, batch, "topicId", page.descending()));
            if (total < 0) {
                total = source.total();
            }
            if (source.total() != total || source.items().size() != Math.min(batch, total - (long) index * batch)) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
            for (var topic : source.items()) {
                if (topic.title().toLowerCase(java.util.Locale.ROOT).contains(term)
                        || topic.description().toLowerCase(java.util.Locale.ROOT).contains(term)) {
                    if (matches >= start && items.size() < page.size()) {
                        items.add(topic);
                    }
                    matches++;
                }
            }
        }
        return new PageResult<>(items, matches);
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
        var group = groupQueryProvider.getObject().getGroup(context.groupId());
        String title = classRepository.findDetailById(context.classId())
                .map(c -> "Hồ sơ đăng ký · " + (group == null ? "" : group.name() + " · ") + "Lớp " + c.code())
                .orElse("Hồ sơ đăng ký");
        return new ProjectHistoryResult(context, history, title);
    }

    private boolean canViewClassTopics(AccountRecord actor, Long classId) {
        if (actor.userType() == UserType.ADMIN) {
            return true;
        }
        if (actor.userType() == UserType.LECTURER) {
            return lecturerRepository.isCurrentCoordinator(classId, actor.userId());
        }
        return actorGuard.isStudentInScope(classId, actor.userId());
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

    public record ProjectHistoryResult(ProjectContext project, PageResult<HistoryItem> history, String title) {
    }
}
