package vn.edu.ptit.courseproject.assessment.submission.infrastructure;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import vn.edu.ptit.courseproject.academic.contracts.command.AuditLogWriter;
import vn.edu.ptit.courseproject.academic.contracts.query.AccountQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.LecturerQuery;
import vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery;
import vn.edu.ptit.courseproject.assessment.contracts.query.SubmissionQuery;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.AssessmentMilestoneReadDao;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.AssessmentProjectLock;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.JpaMilestoneExtensionRepository;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.JpaMilestoneRepository;
import vn.edu.ptit.courseproject.assessment.submission.application.SubmissionAccess;
import vn.edu.ptit.courseproject.assessment.submission.application.SubmissionHistoryService;
import vn.edu.ptit.courseproject.assessment.submission.application.SubmissionProjectScope;
import vn.edu.ptit.courseproject.assessment.submission.application.SubmissionQueryService;
import vn.edu.ptit.courseproject.assessment.submission.application.SubmissionScheduleReader;
import vn.edu.ptit.courseproject.assessment.submission.application.SubmissionService;
import vn.edu.ptit.courseproject.assessment.submission.application.SubmissionWriter;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.persistence.JdbcSubmissionProjectScope;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.persistence.SubmissionReadDao;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.persistence.SubmissionRepository;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.storage.LocalSubmissionStorage;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.storage.SubmissionPublication;
import vn.edu.ptit.courseproject.assessment.submission.presentation.SubmissionController;
import vn.edu.ptit.courseproject.registration.contracts.command.BusinessExceptionCommand;
import vn.edu.ptit.courseproject.registration.contracts.command.ProjectCommand;
import vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.BusinessExceptionQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.GroupQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

/** Top-level deferred bean registration cho sub-module {@code submission}. */
@ConditionalOnBean({AccountQuery.class, ClassQuery.class, LecturerQuery.class, ProjectQuery.class,
        GroupQuery.class, AssignmentQuery.class, AuditLogWriter.class,
        BusinessExceptionQuery.class, BusinessExceptionCommand.class})
class SubmissionProviderBeans {

    @Bean
    SubmissionAccess submissionAccess(CurrentUser user, AccountQuery accounts, ProjectQuery projects,
            GroupQuery groups, AssignmentQuery assignments, LecturerQuery lecturers) {
        return new SubmissionAccess(user, accounts, projects, groups, assignments, lecturers);
    }

    @Bean
    SubmissionScheduleReader submissionScheduleReader(
            JpaMilestoneRepository milestones, JpaMilestoneExtensionRepository extensions, AssessmentMilestoneReadDao locks) {
        return new SubmissionScheduleReader(milestones, extensions, locks);
    }

    @Bean
    SubmissionRepository submissionRepository(JdbcTemplate jdbc) {
        return new SubmissionRepository(jdbc);
    }

    @Bean
    SubmissionReadDao submissionReadDao(NamedParameterJdbcTemplate jdbc) {
        return new SubmissionReadDao(jdbc);
    }

    @Bean
    SubmissionHistoryService submissionHistoryService(SubmissionAccess access, AccountQuery accounts,
            ClassQuery classes, GroupQuery groups, JpaMilestoneRepository milestones,
            JpaMilestoneExtensionRepository extensions, AssessmentMilestoneReadDao milestoneReads,
            SubmissionReadDao dao, ObjectProvider<LocalSubmissionStorage> storage) {
        return new SubmissionHistoryService(access, accounts, classes, groups, milestones,
                extensions, milestoneReads, dao, storage);
    }

    @Bean
    @ConditionalOnMissingBean(SubmissionProjectScope.class)
    SubmissionProjectScope submissionProjectScope(JdbcTemplate jdbc, LecturerQuery lecturers) {
        return new JdbcSubmissionProjectScope(jdbc, lecturers);
    }

    @Bean
    SubmissionQuery submissionQuery(SubmissionAccess access, ClassQuery classes, MilestoneQuery schedules,
            SubmissionReadDao dao, SubmissionProjectScope scope, SubmissionScheduleReader reader) {
        return new SubmissionQueryService(access, classes, schedules, dao, scope, reader);
    }

    @Bean
    SubmissionWriter submissionWriter(SubmissionAccess access, ClassQuery classes, AssignmentQuery assignments,
            JpaMilestoneRepository milestones, MilestoneQuery schedules, SubmissionRepository repository,
            AssessmentProjectLock projectLock, ObjectProvider<SubmissionPublication> publication,
            ObjectProvider<ProjectCommand> projects, AuditLogWriter audit, ServerTime clock) {
        return new SubmissionWriter(access, classes, assignments, milestones, schedules, repository,
                projectLock, publication, projects, audit, clock);
    }

    @Bean
    SubmissionService submissionService(SubmissionAccess access, MilestoneQuery schedules,
            SubmissionRepository repository, ObjectProvider<LocalSubmissionStorage> storage, SubmissionWriter writer) {
        return new SubmissionService(access, schedules, repository, storage, writer);
    }

    @Bean
    SubmissionController submissionController(SubmissionAccess access, SubmissionHistoryService history,
            SubmissionService service, MilestoneQuery schedules, ClassQuery classes, ServerTime clock) {
        return new SubmissionController(access, history, service, schedules, classes, clock);
    }
}
