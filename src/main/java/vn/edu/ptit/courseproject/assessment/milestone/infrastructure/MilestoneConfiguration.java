package vn.edu.ptit.courseproject.assessment.milestone.infrastructure;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DeferredImportSelector;
import org.springframework.context.annotation.Import;
import org.springframework.core.type.AnnotationMetadata;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.edu.ptit.courseproject.academic.contracts.command.AuditLogWriter;
import vn.edu.ptit.courseproject.academic.contracts.query.AccountQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.LecturerQuery;
import vn.edu.ptit.courseproject.assessment.milestone.application.ClassProjectDirectory;
import vn.edu.ptit.courseproject.assessment.milestone.application.MilestoneQueryService;
import vn.edu.ptit.courseproject.assessment.milestone.application.MilestoneService;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.AssessmentMilestoneReadDao;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.JdbcClassProjectDirectory;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.JpaMilestoneExtensionRepository;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.JpaMilestoneRepository;
import vn.edu.ptit.courseproject.assessment.milestone.presentation.MilestoneController;
import vn.edu.ptit.courseproject.assessment.milestone.presentation.ProjectMilestoneController;
import vn.edu.ptit.courseproject.registration.contracts.command.BusinessExceptionCommand;
import vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.BusinessExceptionQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.GroupQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

/**
 * Đăng ký bean của Sub-module milestone sau khi các cấu hình M2/M3 (bao gồm @TestConfiguration)
 * đã được nạp nhờ DeferredImportSelector. Không dùng @Primary và giữ nguyên DevStubConfiguration.
 */
@Configuration(proxyBeanMethods = false)
@Import(MilestoneConfiguration.DeferredRegistration.class)
public class MilestoneConfiguration {

    public static final class RegisteredViaBeansOnly implements org.springframework.context.annotation.Condition {
        @Override
        public boolean matches(org.springframework.context.annotation.ConditionContext context,
                               org.springframework.core.type.AnnotatedTypeMetadata metadata) {
            return false;
        }
    }

    static final class DeferredRegistration implements DeferredImportSelector {
        @Override
        public String[] selectImports(AnnotationMetadata importingClassMetadata) {
            return new String[]{MilestoneBeans.class.getName()};
        }
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnBean({
            ClassQuery.class,
            LecturerQuery.class,
            AccountQuery.class,
            AuditLogWriter.class,
            ProjectQuery.class,
            GroupQuery.class,
            AssignmentQuery.class,
            BusinessExceptionQuery.class,
            BusinessExceptionCommand.class
    })
    static class MilestoneBeans {

        @Bean
        AssessmentMilestoneReadDao assessmentMilestoneReadDao(JdbcTemplate jdbc) {
            return new AssessmentMilestoneReadDao(jdbc);
        }

        @Bean
        ClassProjectDirectory classProjectDirectory(JdbcTemplate jdbc) {
            return new JdbcClassProjectDirectory(jdbc);
        }

        @Bean
        MilestoneQueryService milestoneQueryService(JpaMilestoneRepository milestones,
                                                    JpaMilestoneExtensionRepository extensions,
                                                    AssessmentMilestoneReadDao readDao,
                                                    ClassProjectDirectory projectDirectory,
                                                    ClassQuery classQuery,
                                                    LecturerQuery lecturerQuery,
                                                    AccountQuery accountQuery,
                                                    ProjectQuery projectQuery,
                                                    GroupQuery groupQuery,
                                                    AssignmentQuery assignmentQuery,
                                                    BusinessExceptionQuery exceptionQuery,
                                                    CurrentUser currentUser,
                                                    ServerTime serverTime) {
            return new MilestoneQueryService(
                    milestones, extensions, readDao, projectDirectory,
                    classQuery, lecturerQuery, accountQuery,
                    projectQuery, groupQuery, assignmentQuery, exceptionQuery,
                    currentUser, serverTime);
        }

        @Bean
        MilestoneService milestoneService(JpaMilestoneRepository milestones,
                                          JpaMilestoneExtensionRepository extensions,
                                          AssessmentMilestoneReadDao readDao,
                                          ClassProjectDirectory projectDirectory,
                                          ClassQuery classQuery,
                                          LecturerQuery lecturerQuery,
                                          AccountQuery accountQuery,
                                          AuditLogWriter auditLogWriter,
                                          ProjectQuery projectQuery,
                                          AssignmentQuery assignmentQuery,
                                          BusinessExceptionQuery exceptionQuery,
                                          BusinessExceptionCommand exceptionCommand,
                                          CurrentUser currentUser,
                                          ServerTime serverTime) {
            return new MilestoneService(
                    milestones, extensions, readDao, projectDirectory,
                    classQuery, lecturerQuery, accountQuery, auditLogWriter,
                    projectQuery, assignmentQuery, exceptionQuery, exceptionCommand,
                    currentUser, serverTime);
        }

        @Bean
        @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
        MilestoneController milestoneController(MilestoneService milestoneService,
                                                MilestoneQueryService milestoneQueryService,
                                                ClassQuery classQuery,
                                                ServerTime serverTime) {
            return new MilestoneController(milestoneService, milestoneQueryService, classQuery, serverTime);
        }

        @Bean
        @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
        ProjectMilestoneController projectMilestoneController(MilestoneQueryService milestoneQueryService,
                                                              ServerTime serverTime) {
            return new ProjectMilestoneController(milestoneQueryService, serverTime);
        }
    }
}
