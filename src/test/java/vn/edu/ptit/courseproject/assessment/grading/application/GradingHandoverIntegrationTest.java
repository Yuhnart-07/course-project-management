package vn.edu.ptit.courseproject.assessment.grading.application;

import java.util.List;
import org.junit.jupiter.api.Test;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.GradeEntryInput;
import vn.edu.ptit.courseproject.assessment.grading.support.GradingTestSupport;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport.*;

import org.springframework.context.annotation.Import;
import vn.edu.ptit.courseproject.assessment.grading.support.GradingTestDependencies;
import vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport;

@Import({MilestoneTestSupport.class, GradingTestDependencies.class})
class GradingHandoverIntegrationTest extends GradingTestSupport {

    @Test
    void preservesAuthorsOnConfirmUpdatesOnEditAndInvalidatesPriorReviewAcrossTwoHandovers() {
        // GV1 starts grading and enters full 6/6 scores
        var started = gradingService.beginGrading(
                PROJECT_A_ID, ASSIGNMENT_A_ID, projectVersion(PROJECT_A_ID), "handover-start");
        var draft1 = gradingService.saveDraft(PROJECT_A_ID, ASSIGNMENT_A_ID, 0, List.of(
                new GradeEntryInput(SV1_ID, progressCriterionId, "8.00", "GV1 nhận xét", false),
                new GradeEntryInput(SV1_ID, productCriterionId, "9.00", null, false),
                new GradeEntryInput(SV1_ID, reportCriterionId, "7.00", null, false),
                new GradeEntryInput(SV2_ID, progressCriterionId, "8.00", null, false),
                new GradeEntryInput(SV2_ID, productCriterionId, "8.00", null, false),
                new GradeEntryInput(SV2_ID, reportCriterionId, "8.00", null, false)));

        // Coordinator transfers responsibility from A1 (ADVISOR_ID) to A2 (OTHER_LECTURER_ID)
        long a2 = replaceAssignment(PROJECT_A_ID, ASSIGNMENT_A_ID, OTHER_LECTURER_ID, 500L, control.now.plusSeconds(10));
        as(COORD_ID);
        var ctx2 = gradingAssignmentCommand.transferGradingResponsibility(
                PROJECT_A_ID, ASSIGNMENT_A_ID, a2, draft1.newVersion(), "GV1 bận đột xuất");
        assertThat(ctx2.assignmentId()).isEqualTo(a2);
        assertThat(ctx2.reviewRequired()).isTrue();
        assertThat(ctx2.version()).isEqualTo(draft1.newVersion() + 1);

        // Old supervisor (GV1) is blocked immediately (AT06.3, AT06.8)
        as(ADVISOR_ID);
        assertThatThrownBy(() -> gradingService.saveDraft(PROJECT_A_ID, ASSIGNMENT_A_ID, ctx2.version(), List.of(
                new GradeEntryInput(SV1_ID, progressCriterionId, "10.00", null, false))))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.ACCESS_DENIED));

        // New supervisor (GV2) cannot finalize before reviewing all cells (AT06.3, AT06.7)
        as(OTHER_LECTURER_ID);
        assertThatThrownBy(() -> gradingService.finalizeGradeSheet(
                PROJECT_A_ID, a2, started.projectVersion(), ctx2.version(), "fin-before-review"))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.INVALID_STATE));

        // G1: cannot clear an existing score while review_required = true
        assertThatThrownBy(() -> gradingService.saveDraft(PROJECT_A_ID, a2, ctx2.version(), List.of(
                new GradeEntryInput(SV1_ID, progressCriterionId, "", null, false))))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.VALIDATION_FAILED));

        // GV2 confirms SV1/PROGRESS unchanged (keeps GV1 entered_by) and modifies SV1/PRODUCT (sets GV2 entered_by)
        var draft2 = gradingService.saveDraft(PROJECT_A_ID, a2, ctx2.version(), List.of(
                new GradeEntryInput(SV1_ID, progressCriterionId, "8.00", "GV2 đồng ý", true),
                new GradeEntryInput(SV1_ID, productCriterionId, "8.50", "GV2 điều chỉnh", false)));

        long progAuthor = jdbc.queryForObject(
                "select entered_by from grade_items where grade_sheet_id = ? and student_id = ? and criterion_id = ?",
                Long.class, started.sheetId(), SV1_ID, progressCriterionId);
        long prodAuthor = jdbc.queryForObject(
                "select entered_by from grade_items where grade_sheet_id = ? and student_id = ? and criterion_id = ?",
                Long.class, started.sheetId(), SV1_ID, productCriterionId);
        assertThat(progAuthor).isEqualTo(ADVISOR_ID);
        assertThat(prodAuthor).isEqualTo(OTHER_LECTURER_ID);

        // Second consecutive handover: A2 -> A3 (back to ADVISOR_ID, new assignment ID!)
        long a3 = replaceAssignment(PROJECT_A_ID, a2, ADVISOR_ID, 501L, control.now.plusSeconds(20));
        as(COORD_ID);
        var ctx3 = gradingAssignmentCommand.transferGradingResponsibility(
                PROJECT_A_ID, a2, a3, draft2.newVersion(), "Bàn giao lần 2");
        assertThat(ctx3.assignmentId()).isEqualTo(a3);
        assertThat(ctx3.reviewRequired()).isTrue();

        // Stale request from old assignment A1 (even though ADVISOR_ID is back!) is rejected with VERSION_CONFLICT
        as(ADVISOR_ID);
        assertThatThrownBy(() -> gradingService.saveDraft(PROJECT_A_ID, ASSIGNMENT_A_ID, ctx3.version(), List.of(
                new GradeEntryInput(SV1_ID, progressCriterionId, "8.00", null, true))))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.VERSION_CONFLICT));

        // Previous review marks from A2 do NOT satisfy A3 -> must review all 6 cells under A3
        assertThatThrownBy(() -> gradingService.finalizeGradeSheet(
                PROJECT_A_ID, a3, started.projectVersion(), ctx3.version(), "fin-stale-a2-review"))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.INVALID_STATE));

        var draft3 = gradingService.saveDraft(PROJECT_A_ID, a3, ctx3.version(), List.of(
                new GradeEntryInput(SV1_ID, progressCriterionId, "8.00", null, true),
                new GradeEntryInput(SV1_ID, productCriterionId, "8.50", null, true),
                new GradeEntryInput(SV1_ID, reportCriterionId, "7.00", null, true),
                new GradeEntryInput(SV2_ID, progressCriterionId, "8.00", null, true),
                new GradeEntryInput(SV2_ID, productCriterionId, "8.00", null, true),
                new GradeEntryInput(SV2_ID, reportCriterionId, "8.00", null, true)));

        // Still preserves GV2 as author of SV1/PRODUCT because A3 confirmed it unchanged!
        long prodAuthorAfterA3 = jdbc.queryForObject(
                "select entered_by from grade_items where grade_sheet_id = ? and student_id = ? and criterion_id = ?",
                Long.class, started.sheetId(), SV1_ID, productCriterionId);
        assertThat(prodAuthorAfterA3).isEqualTo(OTHER_LECTURER_ID);

        var fin = gradingService.finalizeGradeSheet(
                PROJECT_A_ID, a3, started.projectVersion(), draft3.newVersion(), "fin-a3-ok");
        assertThat(fin.sequenceNo()).isEqualTo(1);
        assertThat(jdbc.queryForObject("select review_required from grade_sheets where id = ?",
                Boolean.class, started.sheetId())).isFalse();
        assertThat(jdbc.queryForObject(
                "select entered_by from grade_finalization_items where finalization_id = ? and student_id = ? and criterion_id = ?",
                Long.class, fin.finalizationId(), SV1_ID, productCriterionId)).isEqualTo(OTHER_LECTURER_ID);
    }

    @Test
    void blocksTransferOnFinalizedSheetOrVersionMismatch() {
        var started = gradingService.beginGrading(
                PROJECT_A_ID, ASSIGNMENT_A_ID, projectVersion(PROJECT_A_ID), "tx-start");
        var draft = gradingService.saveDraft(PROJECT_A_ID, ASSIGNMENT_A_ID, 0, List.of(
                new GradeEntryInput(SV1_ID, progressCriterionId, "8", null, false),
                new GradeEntryInput(SV1_ID, productCriterionId, "8", null, false),
                new GradeEntryInput(SV1_ID, reportCriterionId, "8", null, false),
                new GradeEntryInput(SV2_ID, progressCriterionId, "8", null, false),
                new GradeEntryInput(SV2_ID, productCriterionId, "8", null, false),
                new GradeEntryInput(SV2_ID, reportCriterionId, "8", null, false)));

        // Wrong expected version -> VERSION_CONFLICT
        long a2 = replaceAssignment(PROJECT_A_ID, ASSIGNMENT_A_ID, OTHER_LECTURER_ID, 502L, control.now.plusSeconds(10));
        as(COORD_ID);
        assertThatThrownBy(() -> gradingAssignmentCommand.transferGradingResponsibility(
                PROJECT_A_ID, ASSIGNMENT_A_ID, a2, 0, "Sai version"))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.VERSION_CONFLICT));

        // Finalize under A2 -> transfer afterward fails with INVALID_STATE
        var ctx2 = gradingAssignmentCommand.transferGradingResponsibility(
                PROJECT_A_ID, ASSIGNMENT_A_ID, a2, draft.newVersion(), "Hợp lệ");
        as(OTHER_LECTURER_ID);
        gradingService.saveDraft(PROJECT_A_ID, a2, ctx2.version(), List.of(
                new GradeEntryInput(SV1_ID, progressCriterionId, "8", null, true),
                new GradeEntryInput(SV1_ID, productCriterionId, "8", null, true),
                new GradeEntryInput(SV1_ID, reportCriterionId, "8", null, true),
                new GradeEntryInput(SV2_ID, progressCriterionId, "8", null, true),
                new GradeEntryInput(SV2_ID, productCriterionId, "8", null, true),
                new GradeEntryInput(SV2_ID, reportCriterionId, "8", null, true)));
        gradingService.finalizeGradeSheet(
                PROJECT_A_ID, a2, started.projectVersion(), ctx2.version() + 1, "tx-fin");

        as(COORD_ID);
        assertThatThrownBy(() -> gradingAssignmentCommand.transferGradingResponsibility(
                PROJECT_A_ID, a2, 503L, ctx2.version() + 2, "Sau khi chốt"))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.INVALID_STATE));
        assertThat(gradingQuery.getGradingAssignmentContext(PROJECT_A_ID).status())
                .isEqualTo(GradeSheetStatus.FINALIZED);
    }

    @Test
    void allowsUncheckingReviewConfirmationWhileSheetRemainsDraft() {
        // H5: GV2 confirms a cell on draft save 1, then unchecks it on draft save 2 -> reviewed_assignment_id cleared
        var started = gradingService.beginGrading(
                PROJECT_A_ID, ASSIGNMENT_A_ID, projectVersion(PROJECT_A_ID), "h5-start");
        var draft1 = gradingService.saveDraft(PROJECT_A_ID, ASSIGNMENT_A_ID, 0, List.of(
                new GradeEntryInput(SV1_ID, progressCriterionId, "8.00", null, false),
                new GradeEntryInput(SV1_ID, productCriterionId, "8.00", null, false),
                new GradeEntryInput(SV1_ID, reportCriterionId, "8.00", null, false),
                new GradeEntryInput(SV2_ID, progressCriterionId, "8.00", null, false),
                new GradeEntryInput(SV2_ID, productCriterionId, "8.00", null, false),
                new GradeEntryInput(SV2_ID, reportCriterionId, "8.00", null, false)));

        long a2 = replaceAssignment(PROJECT_A_ID, ASSIGNMENT_A_ID, OTHER_LECTURER_ID, 510L, control.now.plusSeconds(10));
        as(COORD_ID);
        var ctx2 = gradingAssignmentCommand.transferGradingResponsibility(
                PROJECT_A_ID, ASSIGNMENT_A_ID, a2, draft1.newVersion(), "Bàn giao H5");

        as(OTHER_LECTURER_ID);
        var confirmed = gradingService.saveDraft(PROJECT_A_ID, a2, ctx2.version(), List.of(
                new GradeEntryInput(SV1_ID, progressCriterionId, "8.00", null, true),
                new GradeEntryInput(SV1_ID, productCriterionId, "8.00", null, true),
                new GradeEntryInput(SV1_ID, reportCriterionId, "8.00", null, true),
                new GradeEntryInput(SV2_ID, progressCriterionId, "8.00", null, true),
                new GradeEntryInput(SV2_ID, productCriterionId, "8.00", null, true),
                new GradeEntryInput(SV2_ID, reportCriterionId, "8.00", null, true)));

        Long reviewedAfterConfirm = jdbc.queryForObject(
                "select reviewed_assignment_id from grade_items where grade_sheet_id = ? and student_id = ? and criterion_id = ?",
                Long.class, started.sheetId(), SV1_ID, progressCriterionId);
        assertThat(reviewedAfterConfirm).isEqualTo(a2);

        // Uncheck SV1/PROGRESS on next draft save
        var unchecked = gradingService.saveDraft(PROJECT_A_ID, a2, confirmed.newVersion(), List.of(
                new GradeEntryInput(SV1_ID, progressCriterionId, "8.00", null, false)));
        Long reviewedAfterUncheck = jdbc.queryForObject(
                "select reviewed_assignment_id from grade_items where grade_sheet_id = ? and student_id = ? and criterion_id = ?",
                Long.class, started.sheetId(), SV1_ID, progressCriterionId);
        assertThat(reviewedAfterUncheck).isNull();

        // Finalize is blocked until re-confirmed
        assertThatThrownBy(() -> gradingService.finalizeGradeSheet(
                PROJECT_A_ID, a2, started.projectVersion(), unchecked.newVersion(), "h5-fin-blocked"))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.INVALID_STATE));
    }
}
