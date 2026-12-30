package vn.edu.ptit.courseproject.assessment.publication.infrastructure;

import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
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
import vn.edu.ptit.courseproject.academic.contracts.query.RubricQuery;
import vn.edu.ptit.courseproject.assessment.contracts.query.PublishedResultQuery;
import vn.edu.ptit.courseproject.assessment.grading.application.GradingProjectScope;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.JpaMilestoneRepository;
import vn.edu.ptit.courseproject.assessment.publication.application.PublicationAccess;
import vn.edu.ptit.courseproject.assessment.publication.application.PublicationProjectScope;
import vn.edu.ptit.courseproject.assessment.publication.application.PublicationPublishWriter;
import vn.edu.ptit.courseproject.assessment.publication.application.PublicationReturnWriter;
import vn.edu.ptit.courseproject.assessment.publication.application.PublicationService;
import vn.edu.ptit.courseproject.assessment.publication.application.PublicationViewService;
import vn.edu.ptit.courseproject.assessment.publication.application.PublishedResultQueryService;
import vn.edu.ptit.courseproject.assessment.publication.infrastructure.persistence.PublicationRepository;
import vn.edu.ptit.courseproject.assessment.publication.presentation.PublicationController;
import vn.edu.ptit.courseproject.assessment.submission.application.SubmissionProjectScope;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.persistence.SubmissionReadDao;
import vn.edu.ptit.courseproject.registration.contracts.command.ProjectCommand;
import vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.GroupQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

/**
 * Đăng ký bean của Sub-module {@code publication} sau khi các hợp đồng M2/M3 và M1 được nạp.
 * Không dùng {@code @Primary} và giữ nguyên {@code DevStubConfiguration}.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@Import(PublicationConfiguration.DeferredRegistration.class)
public class PublicationConfiguration {

    public static final class RegisteredViaBeansOnly implements Condition {
        @Override
        public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
            return false;
        }
    }

    static final class DeferredRegistration implements DeferredImportSelector {
        @Override
        public String[] selectImports(AnnotationMetadata metadata) {
            return new String[]{PublicationBeans.class.getName()};
        }
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnBean({
            AccountQuery.class,
            ClassQuery.class,
            LecturerQuery.class,
            RubricQuery.class,
            ProjectQuery.class,
            GroupQuery.class,
            AssignmentQuery.class,
            ProjectCommand.class,
            AuditLogWriter.class
    })
    static class PublicationBeans {

        @Bean
        PublicationAccess publicationAccess(CurrentUser currentUser,
                                            AccountQuery accounts,
                                            ClassQuery classes,
                                            LecturerQuery lecturers,
                                            GroupQuery groups) {
            return new PublicationAccess(currentUser, accounts, classes, lecturers, groups);
        }

        @Bean
        PublicationRepository publicationRepository(JdbcTemplate jdbc) {
            return new PublicationRepository(jdbc);
        }

        @Bean
        PublicationReturnWriter publicationReturnWriter(PublicationAccess access,
                                                        ClassQuery classes,
                                                        ProjectQuery projects,
                                                        AssignmentQuery assignments,
                                                        ProjectCommand projectCommand,
                                                        PublicationRepository repository,
                                                        AuditLogWriter audit,
                                                        ServerTime clock) {
            return new PublicationReturnWriter(access, classes, projects, assignments,
                    projectCommand, repository, audit, clock);
        }

        @Bean
        PublicationPublishWriter publicationPublishWriter(PublicationAccess access,
                                                          ClassQuery classes,
                                                          ProjectQuery projects,
                                                          GroupQuery groups,
                                                          AssignmentQuery assignments,
                                                          RubricQuery rubrics,
                                                          JpaMilestoneRepository milestoneRepo,
                                                          SubmissionReadDao submissionReadDao,
                                                          ProjectCommand projectCommand,
                                                          PublicationRepository repository,
                                                          AuditLogWriter audit,
                                                          ServerTime clock) {
            return new PublicationPublishWriter(access, classes, projects, groups, assignments, rubrics,
                    milestoneRepo, submissionReadDao, projectCommand, repository, audit, clock);
        }

        @Bean
        PublicationService publicationService(PublicationAccess access,
                                              ProjectQuery projects,
                                              PublicationRepository repository,
                                              PublicationReturnWriter returnWriter,
                                              PublicationPublishWriter publishWriter) {
            return new PublicationService(access, projects, repository, returnWriter, publishWriter);
        }

        @Bean
        PublishedResultQuery publishedResultQuery(PublicationAccess access,
                                                  ProjectQuery projects,
                                                  GroupQuery groups,
                                                  RubricQuery rubrics,
                                                  PublicationRepository repository,
                                                  ObjectProvider<PublicationProjectScope> pubScope,
                                                  ObjectProvider<GradingProjectScope> gradingScope,
                                                  ObjectProvider<SubmissionProjectScope> submissionScope) {
            return new PublishedResultQueryService(access, projects, groups, rubrics, repository,
                    resolveScope(pubScope, gradingScope, submissionScope));
        }

        @Bean
        PublicationViewService publicationViewService(PublicationAccess access,
                                                      AccountQuery accounts,
                                                      ClassQuery classes,
                                                      ProjectQuery projects,
                                                      GroupQuery groups,
                                                      AssignmentQuery assignments,
                                                      RubricQuery rubrics,
                                                      JpaMilestoneRepository milestoneRepo,
                                                      SubmissionReadDao submissionReadDao,
                                                      PublicationRepository repository,
                                                      ObjectProvider<PublicationProjectScope> pubScope,
                                                      ObjectProvider<GradingProjectScope> gradingScope,
                                                      ObjectProvider<SubmissionProjectScope> submissionScope) {
            return new PublicationViewService(access, accounts, classes, projects, groups, assignments, rubrics,
                    milestoneRepo, submissionReadDao, repository,
                    resolveScope(pubScope, gradingScope, submissionScope));
        }

        @Bean
        PublicationController publicationController(PublicationAccess access,
                                                    PublicationViewService viewService,
                                                    PublicationService publicationService) {
            return new PublicationController(access, viewService, publicationService);
        }

        private static @Nullable PublicationProjectScope resolveScope(
                ObjectProvider<PublicationProjectScope> pubScope,
                ObjectProvider<GradingProjectScope> gradingScope,
                ObjectProvider<SubmissionProjectScope> submissionScope) {
            PublicationProjectScope direct = pubScope.getIfAvailable();
            if (direct != null) {
                return direct;
            }
            GradingProjectScope grading = gradingScope.getIfAvailable();
            if (grading != null) {
                return (classId, actor) -> grading.visibleProjects(classId, actor).stream()
                        .map(e -> new PublicationProjectScope.ProjectEntry(e.projectId(), classId, e.status(), e.assignmentId()))
                        .toList();
            }
            SubmissionProjectScope sub = submissionScope.getIfAvailable();
            if (sub != null) {
                return (classId, actor) -> sub.visibleProjects(classId, actor).stream()
                        .map(e -> new PublicationProjectScope.ProjectEntry(e.projectId(), classId, e.status(), e.assignmentId()))
                        .toList();
            }
            return null;
        }
    }
}
