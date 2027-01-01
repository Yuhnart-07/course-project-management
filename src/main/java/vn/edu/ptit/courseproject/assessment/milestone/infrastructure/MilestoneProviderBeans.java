package vn.edu.ptit.courseproject.assessment.milestone.infrastructure;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.simple.JdbcClient;
import vn.edu.ptit.courseproject.assessment.grading.infrastructure.JdbcAssessmentEvidence;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.edu.ptit.courseproject.academic.contracts.command.AuditLogWriter;
import vn.edu.ptit.courseproject.academic.contracts.query.AccountQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.LecturerQuery;
import vn.edu.ptit.courseproject.assessment.milestone.application.ClassProjectDirectory;
import vn.edu.ptit.courseproject.assessment.milestone.application.MilestoneQueryService;
import vn.edu.ptit.courseproject.assessment.milestone.application.MilestoneService;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.AssessmentMilestoneReadDao;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.AssessmentProjectLock;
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

/** Top-level deferred bean registration cho sub-module {@code milestone}. */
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
class MilestoneProviderBeans {

    // Also required in non-web contexts, before the grading UI is available.
    @Bean
    JdbcAssessmentEvidence assessmentEvidence(JdbcClient db, CurrentUser current) {
        return new JdbcAssessmentEvidence(db, current);
    }

    @Bean
    AssessmentMilestoneReadDao assessmentMilestoneReadDao(JdbcTemplate jdbc) {
        return new AssessmentMilestoneReadDao(jdbc);
    }

    @Bean
    AssessmentProjectLock assessmentProjectLock(JdbcTemplate jdbc, vn.edu.ptit.courseproject.registration.contracts.command.ProjectLockCommand locks) {
        return new AssessmentProjectLock(jdbc, locks);
    }

    @Bean
    ClassProjectDirectory classProjectDirectory(ProjectQuery projects) {
        return new JdbcClassProjectDirectory(projects);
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
                                      AssessmentProjectLock projectLock,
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
                milestones, extensions, readDao, projectLock, projectDirectory,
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
