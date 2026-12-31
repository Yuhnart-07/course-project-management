package vn.edu.ptit.courseproject.assessment.grading.infrastructure;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.edu.ptit.courseproject.academic.contracts.command.AuditLogWriter;
import vn.edu.ptit.courseproject.academic.contracts.query.AccountQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.LecturerQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.RubricQuery;
import vn.edu.ptit.courseproject.assessment.contracts.command.GradingAssignmentCommand;
import vn.edu.ptit.courseproject.assessment.contracts.query.GradingQuery;
import vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery;
import vn.edu.ptit.courseproject.assessment.feedback.application.SupervisedProjectQueryService;
import vn.edu.ptit.courseproject.assessment.grading.application.GradingAccess;
import vn.edu.ptit.courseproject.assessment.grading.application.GradingAssignmentService;
import vn.edu.ptit.courseproject.assessment.grading.application.GradingDraftWriter;
import vn.edu.ptit.courseproject.assessment.grading.application.GradingFinalizeWriter;
import vn.edu.ptit.courseproject.assessment.grading.application.GradingProjectScope;
import vn.edu.ptit.courseproject.assessment.grading.application.GradingQueryService;
import vn.edu.ptit.courseproject.assessment.grading.application.GradingService;
import vn.edu.ptit.courseproject.assessment.grading.application.GradingStartWriter;
import vn.edu.ptit.courseproject.assessment.grading.application.GradingViewService;
import vn.edu.ptit.courseproject.assessment.grading.infrastructure.persistence.GradingRepository;
import vn.edu.ptit.courseproject.assessment.grading.presentation.GradingController;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.AssessmentProjectLock;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.JpaMilestoneRepository;
import vn.edu.ptit.courseproject.assessment.submission.application.SubmissionHistoryService;
import vn.edu.ptit.courseproject.assessment.submission.application.SubmissionProjectScope;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.persistence.SubmissionReadDao;
import vn.edu.ptit.courseproject.registration.contracts.command.ProjectCommand;
import vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.GroupQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

/** Top-level deferred bean registration cho sub-module {@code grading}. */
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
class GradingProviderBeans {

    @Bean
    GradingAccess gradingAccess(CurrentUser currentUser,
                                AccountQuery accounts,
                                LecturerQuery lecturers,
                                ProjectQuery projects,
                                GroupQuery groups,
                                AssignmentQuery assignments) {
        return new GradingAccess(currentUser, accounts, lecturers, projects, groups, assignments);
    }

    @Bean
    GradingRepository gradingRepository(JdbcTemplate jdbc) {
        return new GradingRepository(jdbc);
    }

    @Bean
    GradingStartWriter gradingStartWriter(GradingAccess access,
                                          ClassQuery classes,
                                          JpaMilestoneRepository milestoneRepo,
                                          MilestoneQuery schedules,
                                          GroupQuery groups,
                                          RubricQuery rubrics,
                                          ProjectCommand projectCommand,
                                          GradingRepository repository,
                                          AssessmentProjectLock projectLock,
                                          AuditLogWriter audit,
                                          ServerTime clock) {
        return new GradingStartWriter(access, classes, milestoneRepo, schedules, groups,
                rubrics, projectCommand, repository, projectLock, audit, clock);
    }

    @Bean
    GradingDraftWriter gradingDraftWriter(GradingAccess access,
                                          ClassQuery classes,
                                          GroupQuery groups,
                                          RubricQuery rubrics,
                                          GradingRepository repository,
                                          AuditLogWriter audit,
                                          ServerTime clock) {
        return new GradingDraftWriter(access, classes, groups, rubrics, repository, audit, clock);
    }

    @Bean
    GradingFinalizeWriter gradingFinalizeWriter(GradingAccess access,
                                                ClassQuery classes,
                                                GroupQuery groups,
                                                RubricQuery rubrics,
                                                ProjectCommand projectCommand,
                                                GradingRepository repository,
                                                AssessmentProjectLock projectLock,
                                                AuditLogWriter audit,
                                                ServerTime clock) {
        return new GradingFinalizeWriter(access, classes, groups, rubrics, projectCommand,
                repository, projectLock, audit, clock);
    }

    @Bean
    GradingService gradingService(GradingAccess access,
                                  GradingRepository repository,
                                  GradingStartWriter startWriter,
                                  GradingDraftWriter draftWriter,
                                  GradingFinalizeWriter finalizeWriter) {
        return new GradingService(access, repository, startWriter, draftWriter, finalizeWriter);
    }

    @Bean
    GradingAssignmentCommand gradingAssignmentCommand(GradingAccess access,
                                                      ClassQuery classes,
                                                      AssignmentQuery assignments,
                                                      GradingRepository repository,
                                                      AuditLogWriter audit,
                                                      ServerTime clock) {
        return new GradingAssignmentService(access, classes, assignments, repository, audit, clock);
    }

    @Bean
    GradingQuery gradingQuery(GradingAccess access,
                              ClassQuery classes,
                              GradingRepository repository,
                              ObjectProvider<GradingProjectScope> gradingScope,
                              ObjectProvider<SubmissionProjectScope> submissionScope) {
        GradingProjectScope resolvedScope = gradingScope.getIfAvailable();
        if (resolvedScope == null) {
            SubmissionProjectScope subScope = submissionScope.getIfAvailable();
            if (subScope != null) {
                resolvedScope = (classId, actor) -> subScope.visibleProjects(classId, actor).stream()
                        .map(e -> new GradingProjectScope.Entry(e.projectId(), e.status(), e.assignmentId()))
                        .toList();
            }
        }
        return new GradingQueryService(access, classes, repository, resolvedScope);
    }

    @Bean
    GradingViewService gradingViewService(GradingAccess access,
                                          AccountQuery accounts,
                                          ClassQuery classes,
                                          GroupQuery groups,
                                          RubricQuery rubrics,
                                          MilestoneQuery schedules,
                                          JpaMilestoneRepository milestoneRepo,
                                          SubmissionReadDao submissionReadDao,
                                          GradingRepository repository,
                                          ServerTime clock) {
        return new GradingViewService(access, accounts, classes, groups, rubrics, schedules,
                milestoneRepo, submissionReadDao, repository, clock);
    }

    @Bean
    GradingController gradingController(GradingAccess access,
                                        GradingViewService viewService,
                                        GradingService gradingService,
                                        ObjectProvider<SubmissionHistoryService> submissionHistory,
                                        ObjectProvider<SupervisedProjectQueryService> supervisionService) {
        return new GradingController(access, viewService, gradingService, submissionHistory, supervisionService);
    }
}
