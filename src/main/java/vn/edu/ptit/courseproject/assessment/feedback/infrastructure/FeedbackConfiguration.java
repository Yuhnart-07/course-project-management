package vn.edu.ptit.courseproject.assessment.feedback.infrastructure;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DeferredImportSelector;
import org.springframework.context.annotation.Import;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.core.type.AnnotationMetadata;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.edu.ptit.courseproject.academic.contracts.command.AuditLogWriter;
import vn.edu.ptit.courseproject.academic.contracts.query.AccountQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.LecturerQuery;
import vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery;
import vn.edu.ptit.courseproject.assessment.feedback.application.FeedbackAccess;
import vn.edu.ptit.courseproject.assessment.feedback.application.FeedbackQueryService;
import vn.edu.ptit.courseproject.assessment.feedback.application.FeedbackService;
import vn.edu.ptit.courseproject.assessment.feedback.application.FeedbackWriter;
import vn.edu.ptit.courseproject.assessment.feedback.application.SupervisedProjectQueryService;
import vn.edu.ptit.courseproject.assessment.feedback.infrastructure.persistence.FeedbackRepository;
import vn.edu.ptit.courseproject.assessment.feedback.presentation.FeedbackController;
import vn.edu.ptit.courseproject.assessment.feedback.presentation.SupervisedProjectController;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.AssessmentMilestoneReadDao;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.JpaMilestoneExtensionRepository;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.JpaMilestoneRepository;
import vn.edu.ptit.courseproject.assessment.submission.application.SubmissionHistoryService;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.persistence.SubmissionReadDao;
import vn.edu.ptit.courseproject.registration.contracts.command.BusinessExceptionCommand;
import vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.BusinessExceptionQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.GroupQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

/**
 * Đăng ký bean của Sub-module feedback sau khi các cấu hình M2/M3 và M1 (milestone, submission)
 * được nạp nhờ DeferredImportSelector. Không dùng @Primary và giữ nguyên DevStubConfiguration.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@Import(FeedbackConfiguration.DeferredRegistration.class)
public class FeedbackConfiguration {

    public static final class RegisteredViaBeansOnly implements Condition {
        @Override
        public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
            return false;
        }
    }

    static final class DeferredRegistration implements DeferredImportSelector {
        @Override
        public String[] selectImports(AnnotationMetadata metadata) {
            return new String[]{FeedbackBeans.class.getName()};
        }
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnBean({
            AccountQuery.class,
            ClassQuery.class,
            LecturerQuery.class,
            ProjectQuery.class,
            GroupQuery.class,
            AssignmentQuery.class,
            AuditLogWriter.class,
            BusinessExceptionQuery.class,
            BusinessExceptionCommand.class
    })
    static class FeedbackBeans {

        @Bean
        FeedbackAccess feedbackAccess(CurrentUser currentUser, AccountQuery accounts,
                                      ProjectQuery projects, GroupQuery groups,
                                      AssignmentQuery assignments) {
            return new FeedbackAccess(currentUser, accounts, projects, groups, assignments);
        }

        @Bean
        FeedbackRepository feedbackRepository(JdbcTemplate jdbc) {
            return new FeedbackRepository(jdbc);
        }

        @Bean
        FeedbackWriter feedbackWriter(FeedbackAccess access, ClassQuery classes,
                                      JpaMilestoneRepository milestoneRepo,
                                      MilestoneQuery schedules,
                                      FeedbackRepository repository,
                                      AuditLogWriter audit,
                                      ServerTime clock) {
            return new FeedbackWriter(access, classes, milestoneRepo, schedules, repository, audit, clock);
        }

        @Bean
        FeedbackService feedbackService(FeedbackAccess access,
                                        SubmissionReadDao submissionReadDao,
                                        FeedbackRepository repository,
                                        FeedbackWriter writer) {
            return new FeedbackService(access, submissionReadDao, repository, writer);
        }

        @Bean
        FeedbackQueryService feedbackQueryService(FeedbackAccess access,
                                                  AccountQuery accounts,
                                                  ClassQuery classes,
                                                  GroupQuery groups,
                                                  MilestoneQuery schedules,
                                                  JpaMilestoneRepository milestoneRepo,
                                                  SubmissionReadDao submissionReadDao,
                                                  FeedbackRepository feedbackRepository,
                                                  ServerTime clock) {
            return new FeedbackQueryService(access, accounts, classes, groups, schedules,
                    milestoneRepo, submissionReadDao, feedbackRepository, clock);
        }

        @Bean
        SupervisedProjectQueryService supervisedProjectQueryService(FeedbackAccess access,
                                                                    AccountQuery accounts,
                                                                    ClassQuery classes,
                                                                    GroupQuery groups,
                                                                    ProjectQuery projects,
                                                                    MilestoneQuery schedules,
                                                                    JpaMilestoneRepository milestoneRepo,
                                                                    JpaMilestoneExtensionRepository extensionRepo,
                                                                    AssessmentMilestoneReadDao milestoneReadDao,
                                                                    FeedbackRepository feedbackRepository,
                                                                    ServerTime clock) {
            return new SupervisedProjectQueryService(access, accounts, classes, groups, projects,
                    schedules, milestoneRepo, extensionRepo, milestoneReadDao, feedbackRepository, clock);
        }

        @Bean
        FeedbackController feedbackController(FeedbackAccess access,
                                              FeedbackQueryService queryService,
                                              FeedbackService feedbackService,
                                              org.springframework.beans.factory.ObjectProvider<SubmissionHistoryService> submissionHistory) {
            return new FeedbackController(access, queryService, feedbackService, submissionHistory);
        }

        @Bean
        SupervisedProjectController supervisedProjectController(FeedbackAccess access,
                                                                SupervisedProjectQueryService queryService,
                                                                org.springframework.beans.factory.ObjectProvider<SubmissionHistoryService> submissionHistory) {
            return new SupervisedProjectController(access, queryService, submissionHistory);
        }
    }
}
