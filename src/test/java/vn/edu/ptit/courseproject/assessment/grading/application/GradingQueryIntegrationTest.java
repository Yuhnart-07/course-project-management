package vn.edu.ptit.courseproject.assessment.grading.application;

import java.util.List;
import org.junit.jupiter.api.Test;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.GradeEntryInput;
import vn.edu.ptit.courseproject.assessment.grading.support.GradingTestSupport;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.pagination.ReportFilter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport.*;

import org.springframework.context.annotation.Import;
import vn.edu.ptit.courseproject.assessment.grading.support.GradingTestDependencies;
import vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport;

@Import({MilestoneTestSupport.class, GradingTestDependencies.class})
class GradingQueryIntegrationTest extends GradingTestSupport {

    @Test
    void returnsStatusBeforeAndAfterStartingGradingAndEnforcesScope() {
        // Project A is FINAL_SUBMITTED (no sheet yet)
        as(SV1_ID);
        var before = gradingQuery.getGradingStatus(PROJECT_A_ID);
        assertThat(before.status()).isNull();
        assertThat(before.gradingStartedAt()).isNull();

        as(ADVISOR_ID);
        gradingService.beginGrading(PROJECT_A_ID, ASSIGNMENT_A_ID, projectVersion(PROJECT_A_ID), "q-start");

        for (long id : new long[]{ADMIN_ID, COORD_ID, ADVISOR_ID, SV1_ID}) {
            as(id);
            var status = gradingQuery.getGradingStatus(PROJECT_A_ID);
            assertThat(status.status()).isEqualTo(GradeSheetStatus.DRAFT);
            assertThat(status.gradingStartedAt()).isNotNull();
            assertThat(status.publishedAt()).isNull();
        }

        as(SV_OUTSIDE_ID);
        assertThatThrownBy(() -> gradingQuery.getGradingStatus(PROJECT_A_ID))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.ACCESS_DENIED));
    }

    @Test
    void summarizesClassGradingWithoutLeakingDraftItems() {
        as(COORD_ID);
        // Initially: PROJECT_A FINAL_SUBMITTED (no sheet), PROJECT_B IN_PROGRESS, PROJECT_C GRADING (DRAFT sheet)
        var summaryBefore = gradingQuery.getClassGradingSummary(CLASS_ID, new ReportFilter(null, null, null));
        assertThat(summaryBefore.waitingForGrading()).isEqualTo(1);
        assertThat(summaryBefore.waitingForPublication()).isZero();
        assertThat(summaryBefore.countsByStatus().get(GradeSheetStatus.DRAFT)).isEqualTo(1);

        // Start & finalize PROJECT_A
        as(ADVISOR_ID);
        var started = gradingService.beginGrading(PROJECT_A_ID, ASSIGNMENT_A_ID, projectVersion(PROJECT_A_ID), "q-s2");
        var draft = gradingService.saveDraft(PROJECT_A_ID, ASSIGNMENT_A_ID, 0, List.of(
                new GradeEntryInput(SV1_ID, progressCriterionId, "8", null, false),
                new GradeEntryInput(SV1_ID, productCriterionId, "8", null, false),
                new GradeEntryInput(SV1_ID, reportCriterionId, "8", null, false),
                new GradeEntryInput(SV2_ID, progressCriterionId, "8", null, false),
                new GradeEntryInput(SV2_ID, productCriterionId, "8", null, false),
                new GradeEntryInput(SV2_ID, reportCriterionId, "8", null, false)));
        gradingService.finalizeGradeSheet(PROJECT_A_ID, ASSIGNMENT_A_ID, started.projectVersion(), draft.newVersion(), "q-f2");

        as(ADMIN_ID);
        var summaryAfter = gradingQuery.getClassGradingSummary(CLASS_ID, new ReportFilter(null, null, null));
        assertThat(summaryAfter.waitingForGrading()).isZero();
        assertThat(summaryAfter.waitingForPublication()).isEqualTo(1);
        assertThat(summaryAfter.countsByStatus().get(GradeSheetStatus.FINALIZED)).isEqualTo(1);
        assertThat(summaryAfter.countsByStatus().get(GradeSheetStatus.DRAFT)).isEqualTo(1);

        // Assignment context on PROJECT_B (no sheet) returns INVALID_STATE
        assertThatThrownBy(() -> gradingQuery.getGradingAssignmentContext(PROJECT_B_ID))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.INVALID_STATE));

        // Assignment context on PROJECT_A exposes only metadata (no scores)
        var ctx = gradingQuery.getGradingAssignmentContext(PROJECT_A_ID);
        assertThat(ctx.status()).isEqualTo(GradeSheetStatus.FINALIZED);
        assertThat(ctx.assignmentId()).isEqualTo(ASSIGNMENT_A_ID);

        // Student blocked from class grading summary
        as(SV1_ID);
        assertThatThrownBy(() -> gradingQuery.getClassGradingSummary(CLASS_ID, new ReportFilter(null, null, null)))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.ACCESS_DENIED));
    }

    @Test
    void filtersByStatusAndAssignmentAndAvoidsNPlusOneQueries() {
        // T_K7: ReportFilter checks
        as(COORD_ID);
        var onlyDraft = gradingQuery.getClassGradingSummary(CLASS_ID, new ReportFilter("DRAFT", null, null));
        assertThat(onlyDraft.countsByStatus().get(GradeSheetStatus.DRAFT)).isEqualTo(1);
        assertThat(onlyDraft.countsByStatus().get(GradeSheetStatus.FINALIZED)).isZero();
        assertThat(onlyDraft.waitingForGrading()).isZero();

        var byAssignment = gradingQuery.getClassGradingSummary(CLASS_ID, new ReportFilter(null, null, ASSIGNMENT_A_ID));
        assertThat(byAssignment.waitingForGrading()).isEqualTo(1);
        assertThat(byAssignment.countsByStatus().get(GradeSheetStatus.DRAFT)).isZero();

        assertThatThrownBy(() -> gradingQuery.getClassGradingSummary(CLASS_ID, new ReportFilter("UNKNOWN", null, null)))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.VALIDATION_FAILED));
        assertThatThrownBy(() -> gradingQuery.getClassGradingSummary(CLASS_ID, new ReportFilter(null, null, 99999L)))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.ACCESS_DENIED));

        // T_K7: SQL query count invariance with pg_stat_statements (3 projects vs 20 projects)
        jdbc.execute("create extension if not exists pg_stat_statements");
        long selectCallsSmall = measureSummaryGradeSheetCalls();

        for (int i = 1; i <= 17; i++) {
            long gid = 2000L + i;
            long pid = 3000L + i;
            long aid = 4000L + i;
            jdbc.update("""
                    insert into student_groups(id, class_id, name, leader_id, membership_locked_at, created_at, updated_at)
                    values (?, ?, ?, ?, '2026-10-05T00:00:00Z', now(), now())
                    """, gid, CLASS_ID, "Nhóm đo " + i, SV1_ID);
            jdbc.update("""
                    insert into projects(id, group_id, topic_id, status, version, created_at, updated_at)
                    values (?, ?, 10, 'FINAL_SUBMITTED', 1, now(), now())
                    """, pid, gid);
            jdbc.update("""
                    insert into supervisor_assignments(id, project_id, lecturer_id, assigned_by, started_at, created_at, updated_at)
                    values (?, ?, ?, ?, '2026-10-21T00:00:00Z', now(), now())
                    """, aid, pid, ADVISOR_ID, COORD_ID);
        }

        long selectCallsLarge = measureSummaryGradeSheetCalls();
        assertThat(selectCallsLarge).isEqualTo(selectCallsSmall);
    }

    private long measureSummaryGradeSheetCalls() {
        jdbc.execute("select pg_stat_statements_reset()");
        gradingQuery.getClassGradingSummary(CLASS_ID, new ReportFilter(null, null, null));
        Long calls = jdbc.queryForObject("""
                select coalesce(sum(calls), 0)
                from pg_stat_statements
                where lower(query) like '%from grade_sheets%'
                """, Long.class);
        return calls == null ? 0L : calls;
    }
}
