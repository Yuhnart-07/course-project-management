package vn.edu.ptit.courseproject.assessment.submission.infrastructure;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.*;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.core.type.AnnotationMetadata;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import vn.edu.ptit.courseproject.academic.contracts.command.AuditLogWriter;
import vn.edu.ptit.courseproject.academic.contracts.query.*;
import vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.*;
import vn.edu.ptit.courseproject.assessment.submission.application.*;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.persistence.SubmissionReadDao;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.persistence.SubmissionRepository;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.storage.*;
import vn.edu.ptit.courseproject.assessment.submission.presentation.SubmissionController;
import vn.edu.ptit.courseproject.registration.contracts.command.BusinessExceptionCommand;
import vn.edu.ptit.courseproject.registration.contracts.command.ProjectCommand;
import vn.edu.ptit.courseproject.registration.contracts.query.*;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

@Configuration(proxyBeanMethods = false)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@Import(SubmissionConfiguration.DeferredRegistration.class)
public class SubmissionConfiguration {
    public static final class RegisteredViaBeansOnly implements Condition {
        @Override
        public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
            return false;
        }
    }

    static final class DeferredRegistration implements DeferredImportSelector {
        @Override
        public String[] selectImports(AnnotationMetadata metadata) {
            return new String[]{SubmissionBeans.class.getName()};
        }
    }

    @ConditionalOnBean({AccountQuery.class, ClassQuery.class, LecturerQuery.class, ProjectQuery.class,
            GroupQuery.class, AssignmentQuery.class, AuditLogWriter.class,
            BusinessExceptionQuery.class, BusinessExceptionCommand.class})
    static class SubmissionBeans {
        @Bean SubmissionAccess submissionAccess(CurrentUser user, AccountQuery accounts, ProjectQuery projects,
                GroupQuery groups, AssignmentQuery assignments, LecturerQuery lecturers) {
            return new SubmissionAccess(user, accounts, projects, groups, assignments, lecturers);
        }

        @Bean vn.edu.ptit.courseproject.assessment.submission.application.SubmissionScheduleReader submissionScheduleReader(
                JpaMilestoneRepository milestones, JpaMilestoneExtensionRepository extensions, AssessmentMilestoneReadDao locks) {
            return new vn.edu.ptit.courseproject.assessment.submission.application.SubmissionScheduleReader(milestones, extensions, locks);
        }

        @Bean SubmissionRepository submissionRepository(JdbcTemplate jdbc) {
            return new SubmissionRepository(jdbc);
        }

        @Bean SubmissionReadDao submissionReadDao(NamedParameterJdbcTemplate jdbc) {
            return new SubmissionReadDao(jdbc);
        }

        @Bean SubmissionHistoryService submissionHistoryService(SubmissionAccess access, AccountQuery accounts,
                ClassQuery classes, GroupQuery groups, JpaMilestoneRepository milestones,
                JpaMilestoneExtensionRepository extensions, AssessmentMilestoneReadDao milestoneReads,
                SubmissionReadDao dao, ObjectProvider<LocalSubmissionStorage> storage) {
            return new SubmissionHistoryService(access, accounts, classes, groups, milestones,
                    extensions, milestoneReads, dao, storage);
        }

        @Bean
        SubmissionWriter submissionWriter(SubmissionAccess access, ClassQuery classes, AssignmentQuery assignments,
                JpaMilestoneRepository milestones, MilestoneQuery schedules, SubmissionRepository repository,
                ObjectProvider<SubmissionPublication> publication, ObjectProvider<ProjectCommand> projects,
                AuditLogWriter audit, ServerTime clock) {
            return new SubmissionWriter(access, classes, assignments, milestones, schedules, repository,
                    publication, projects, audit, clock);
        }

        @Bean
        SubmissionService submissionService(SubmissionAccess access, MilestoneQuery schedules,
                SubmissionRepository repository, ObjectProvider<LocalSubmissionStorage> storage, SubmissionWriter writer) {
            return new SubmissionService(access, schedules, repository, storage, writer);
        }

        @Bean SubmissionController submissionController(SubmissionAccess access, SubmissionHistoryService history,
                SubmissionService service, MilestoneQuery schedules, ClassQuery classes, ServerTime clock) {
            return new SubmissionController(access, history, service, schedules, classes, clock);
        }
    }
}
