package vn.edu.ptit.courseproject.assessment.grading.application;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.GradeEntryInput;
import vn.edu.ptit.courseproject.assessment.grading.support.GradingTestSupport;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.MilestoneExtensionInput;
import vn.edu.ptit.courseproject.assessment.milestone.domain.ExtensionKind;
import vn.edu.ptit.courseproject.assessment.submission.application.dto.SubmissionInput;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.support.SubmissionFiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport.*;

import org.springframework.context.annotation.Import;
import vn.edu.ptit.courseproject.assessment.grading.support.GradingTestDependencies;
import vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport;

@Import({MilestoneTestSupport.class, GradingTestDependencies.class})
class GradingWorkflowIntegrationTest extends GradingTestSupport {

    @Test
    void enforcesStrictAfterCloseAndLocksLatestSubmissionEvenAtExactClose() throws IOException {
        // Submit v2 exactly at finalClosesAt
        control.now = finalClosesAt;
        as(SV1_ID);
        var finalV2 = submissionService.submit(
                new SubmissionInput(PROJECT_A_ID, finalId, MilestoneType.FINAL, ASSIGNMENT_A_ID,
                        projectVersion(PROJECT_A_ID), 1,
                        "v2." + UUID.nameUUIDFromBytes("grading-final-v2".getBytes(StandardCharsets.UTF_8)),
                        "", null, "final-v2.zip", "application/zip"),
                new ByteArrayInputStream(SubmissionFiles.zip(1024, 2)));

        // At exact close: still rejected with DEADLINE_VIOLATION (AT09.3, AT09.4)
        as(ADVISOR_ID);
        int pVer = projectVersion(PROJECT_A_ID);
        assertThatThrownBy(() -> gradingService.beginGrading(PROJECT_A_ID, ASSIGNMENT_A_ID, pVer, "start-at-close"))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.DEADLINE_VIOLATION));

        // 1 microsecond after close: succeeds and locks v2
        control.now = finalClosesAt.plusNanos(1000);
        var started = gradingService.beginGrading(PROJECT_A_ID, ASSIGNMENT_A_ID, pVer, "start-after-close");
        assertThat(started.reopened()).isFalse();
        assertThat(started.finalSubmissionId()).isEqualTo(finalV2.submissionId());
        assertThat(projectStatus(PROJECT_A_ID)).isEqualTo(ProjectStatus.GRADING);

        // Reopening while GRADING returns the same DRAFT sheet
        var reopened = gradingService.beginGrading(PROJECT_A_ID, ASSIGNMENT_A_ID, started.projectVersion(), "reopen-1");
        assertThat(reopened.reopened()).isTrue();
        assertThat(reopened.sheetId()).isEqualTo(started.sheetId());
        assertThat(count("grade_sheets")).isEqualTo(2); // PROJECT_C seed + PROJECT_A

        // Real grading lock blocks both new submissions and milestone extensions (AT07.9 / AT12.4)
        as(SV1_ID);
        assertThatThrownBy(() -> submissionService.submit(
                new SubmissionInput(PROJECT_A_ID, finalId, MilestoneType.FINAL, ASSIGNMENT_A_ID,
                        projectVersion(PROJECT_A_ID), 2,
                        "v2." + UUID.nameUUIDFromBytes("after-lock".getBytes(StandardCharsets.UTF_8)),
                        "", null, "late.zip", "application/zip"),
                new ByteArrayInputStream(SubmissionFiles.zip(1024, 3))))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.INVALID_STATE));

        as(COORD_ID);
        assertThatThrownBy(() -> milestoneService.extendMilestone(
                CLASS_ID, finalId,
                new MilestoneExtensionInput(PROJECT_A_ID, ExtensionKind.LATE_WINDOW,
                        finalClosesAt.plusSeconds(3600), finalClosesAt.plusSeconds(7200),
                        "Gia hạn sau khóa chấm", false)))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.INVALID_STATE));
    }

    @Test
    void rejectsStartWhenRubricUnlockedOrMissingFinalSubmission() {
        gradingControl.rubricUnlocked = true;
        int pVer = projectVersion(PROJECT_A_ID);
        assertThatThrownBy(() -> gradingService.beginGrading(PROJECT_A_ID, ASSIGNMENT_A_ID, pVer, "start-unlocked"))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.INVALID_STATE));

        // Project B has no final submission
        gradingControl.rubricUnlocked = false;
        int bVer = projectVersion(PROJECT_B_ID);
        assertThatThrownBy(() -> gradingService.beginGrading(PROJECT_B_ID, ASSIGNMENT_B_ID, bVer, "start-missing-sub"))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.INVALID_STATE));
    }

    @Test
    void fullCycleDraftFinalizeReturnAndRefinalizeWithDiffAndRounding() {
        var started = gradingService.beginGrading(PROJECT_A_ID, ASSIGNMENT_A_ID, projectVersion(PROJECT_A_ID), "start-full");

        // Partial draft save (2/6 cells)
        var draft1 = gradingService.saveDraft(PROJECT_A_ID, ASSIGNMENT_A_ID, 0, List.of(
                new GradeEntryInput(SV1_ID, progressCriterionId, "8", "Tốt", false),
                new GradeEntryInput(SV1_ID, productCriterionId, "9.00", null, false)));
        assertThat(draft1.newVersion()).isEqualTo(1);

        // Cannot finalize with missing 4/6 cells (AT11.1)
        assertThatThrownBy(() -> gradingService.finalizeGradeSheet(
                PROJECT_A_ID, ASSIGNMENT_A_ID, started.projectVersion(), 1, "fin-incomplete"))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.VALIDATION_FAILED));

        // Delete one cell while !review_required is allowed
        var draftDelete = gradingService.saveDraft(PROJECT_A_ID, ASSIGNMENT_A_ID, 1, List.of(
                new GradeEntryInput(SV1_ID, productCriterionId, "", null, false)));
        assertThat(draftDelete.deletedCount()).isEqualTo(1);

        // Stale sheet version rejected with VERSION_CONFLICT
        assertThatThrownBy(() -> gradingService.saveDraft(PROJECT_A_ID, ASSIGNMENT_A_ID, 1, List.of(
                new GradeEntryInput(SV1_ID, productCriterionId, "8.00", null, false))))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.VERSION_CONFLICT));

        // Complete all 6 cells: SV1 -> 8/9/7 = 8.20 (AT10.2), SV2 -> 8.00/8.01/8.00 = 8.01 (AT23.1)
        var draftFull = gradingService.saveDraft(PROJECT_A_ID, ASSIGNMENT_A_ID, draftDelete.newVersion(), List.of(
                new GradeEntryInput(SV1_ID, productCriterionId, "9.00", null, false),
                new GradeEntryInput(SV1_ID, reportCriterionId, "7.00", null, false),
                new GradeEntryInput(SV2_ID, progressCriterionId, "8.00", null, false),
                new GradeEntryInput(SV2_ID, productCriterionId, "8.01", null, false),
                new GradeEntryInput(SV2_ID, reportCriterionId, "8.00", null, false)));

        // Finalize #1
        var fin1 = gradingService.finalizeGradeSheet(
                PROJECT_A_ID, ASSIGNMENT_A_ID, started.projectVersion(), draftFull.newVersion(), "fin-1");
        assertThat(fin1.sequenceNo()).isEqualTo(1);
        assertThat(projectStatus(PROJECT_A_ID)).isEqualTo(ProjectStatus.GRADED);

        // Cannot edit draft after finalization
        assertThatThrownBy(() -> gradingService.saveDraft(PROJECT_A_ID, ASSIGNMENT_A_ID, fin1.sheetVersion(), List.of(
                new GradeEntryInput(SV1_ID, progressCriterionId, "9.00", null, false))))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.INVALID_STATE));

        // Simulate return by PGV and re-finalize #2 (AT12.5)
        simulateReturn(fin1.finalizationId(), started.sheetId(), PROJECT_A_ID,
                "Đề nghị xem lại điểm báo cáo của SV1", control.now.plusSeconds(30));

        int sheetVerAfterReturn = jdbc.queryForObject(
                "select version from grade_sheets where id = ?", Integer.class, started.sheetId());
        var draft2 = gradingService.saveDraft(PROJECT_A_ID, ASSIGNMENT_A_ID, sheetVerAfterReturn, List.of(
                new GradeEntryInput(SV1_ID, reportCriterionId, "8.50", "Đã điều chỉnh sau rà soát", false)));

        var fin2 = gradingService.finalizeGradeSheet(
                PROJECT_A_ID, ASSIGNMENT_A_ID, projectVersion(PROJECT_A_ID), draft2.newVersion(), "fin-2");
        assertThat(fin2.sequenceNo()).isEqualTo(2);

        var view = gradingViewService.view(PROJECT_A_ID);
        assertThat(view.finalizationHistory()).hasSize(2);
        assertThat(view.finalizationHistory().get(0).returnInfo()).isNotNull();
        assertThat(view.finalizationHistory().get(0).returnInfo().reason())
                .isEqualTo("Đề nghị xem lại điểm báo cáo của SV1");
        assertThat(view.finalizationHistory().get(0).rows().get(0).weightedTotal())
                .isEqualTo(new BigDecimal("8.20"));
        assertThat(view.finalizationHistory().get(1).diffsFromPrevious()).hasSize(1);
        assertThat(view.finalizationHistory().get(1).diffsFromPrevious().get(0).previousScore())
                .isEqualByComparingTo("7.00");
        assertThat(view.finalizationHistory().get(1).diffsFromPrevious().get(0).currentScore())
                .isEqualByComparingTo("8.50");
        // SV2 AT23.1: 8.00/8.01/8.00 -> 8.01
        assertThat(view.finalizationHistory().get(1).rows().get(1).weightedTotal())
                .isEqualTo(new BigDecimal("8.01"));
    }

    @Test
    void enforcesAllNinePairsForThreeMemberGroup() {
        addThirdMemberToGroupA(99L);
        var started = gradingService.beginGrading(PROJECT_A_ID, ASSIGNMENT_A_ID, projectVersion(PROJECT_A_ID), "start-3m");
        // Save 8/9 cells -> must block finalization (AT11.2)
        var d1 = gradingService.saveDraft(PROJECT_A_ID, ASSIGNMENT_A_ID, 0, List.of(
                new GradeEntryInput(SV1_ID, progressCriterionId, "8", null, false),
                new GradeEntryInput(SV1_ID, productCriterionId, "8", null, false),
                new GradeEntryInput(SV1_ID, reportCriterionId, "8", null, false),
                new GradeEntryInput(SV2_ID, progressCriterionId, "8", null, false),
                new GradeEntryInput(SV2_ID, productCriterionId, "8", null, false),
                new GradeEntryInput(SV2_ID, reportCriterionId, "8", null, false),
                new GradeEntryInput(99L, progressCriterionId, "8", null, false),
                new GradeEntryInput(99L, productCriterionId, "8", null, false)));
        assertThatThrownBy(() -> gradingService.finalizeGradeSheet(
                PROJECT_A_ID, ASSIGNMENT_A_ID, started.projectVersion(), d1.newVersion(), "fin-8-of-9"))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.VALIDATION_FAILED));

        var d2 = gradingService.saveDraft(PROJECT_A_ID, ASSIGNMENT_A_ID, d1.newVersion(), List.of(
                new GradeEntryInput(99L, reportCriterionId, "8", null, false)));
        var fin = gradingService.finalizeGradeSheet(
                PROJECT_A_ID, ASSIGNMENT_A_ID, started.projectVersion(), d2.newVersion(), "fin-9-of-9");
        assertThat(fin.sequenceNo()).isEqualTo(1);
    }

    @Test
    void rejectsFinalizationWhenNineRowsContainUnexpectedStudentOnPostgres() {
        // T_K4 (AT11.2 part 2): 3 members -> 9 rows total in grade_items, but 1 row belongs to SV_OUTSIDE_ID
        addThirdMemberToGroupA(99L);
        var started = gradingService.beginGrading(PROJECT_A_ID, ASSIGNMENT_A_ID, projectVersion(PROJECT_A_ID), "start-at11-2");
        var draft8 = gradingService.saveDraft(PROJECT_A_ID, ASSIGNMENT_A_ID, 0, List.of(
                new GradeEntryInput(SV1_ID, progressCriterionId, "8", null, false),
                new GradeEntryInput(SV1_ID, productCriterionId, "8", null, false),
                new GradeEntryInput(SV1_ID, reportCriterionId, "8", null, false),
                new GradeEntryInput(SV2_ID, progressCriterionId, "8", null, false),
                new GradeEntryInput(SV2_ID, productCriterionId, "8", null, false),
                new GradeEntryInput(SV2_ID, reportCriterionId, "8", null, false),
                new GradeEntryInput(99L, progressCriterionId, "8", null, false),
                new GradeEntryInput(99L, productCriterionId, "8", null, false)));
        jdbc.update("""
                insert into grade_items(grade_sheet_id, student_id, criterion_id, score, entered_by, created_at, updated_at)
                values (?, ?, ?, 8.00, ?, now(), now())
                """, started.sheetId(), SV_OUTSIDE_ID, reportCriterionId, ADVISOR_ID);
        assertThat(count("grade_items")).isEqualTo(9);

        assertThatThrownBy(() -> gradingService.finalizeGradeSheet(
                PROJECT_A_ID, ASSIGNMENT_A_ID, started.projectVersion(), draft8.newVersion(), "fin-bad-9"))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.VALIDATION_FAILED));
        assertThat(count("grade_finalizations")).isZero();
        assertThat(projectStatus(PROJECT_A_ID)).isEqualTo(ProjectStatus.GRADING);
    }

    @Test
    void displaysCurrentEffectiveCloseAfterExtensionBeforeGradingStarts() {
        // H1: Group already submitted under original close, then coordinator extends FINAL milestone
        control.now = FIXED_NOW.plusSeconds(1800);
        Instant extendedClose = finalClosesAt.plusSeconds(86400);
        as(COORD_ID);
        milestoneService.extendMilestone(
                CLASS_ID, finalId,
                new MilestoneExtensionInput(PROJECT_A_ID, ExtensionKind.LATE_WINDOW,
                        FIXED_NOW.plusSeconds(3600), extendedClose, "Gia hạn cuối kỳ", false));

        // Time is past original finalClosesAt, but still before extendedClose
        control.now = finalClosesAt.plusSeconds(60);
        as(ADVISOR_ID);
        var view = gradingViewService.view(PROJECT_A_ID);
        assertThat(view.submissionInfo()).isNotNull();
        assertThat(view.submissionInfo().effectiveCloseAt()).isEqualTo(extendedClose);
        assertThat(view.canStartGrading()).isFalse();
        assertThat(view.startBlocker()).contains("Chưa qua thời điểm đóng");
    }

    @Test
    void rollsBackEverythingWhenProjectCommandOrAuditFails() {
        int sheetsBefore = count("grade_sheets");
        int dedupBefore = count("request_deduplications");
        int auditBefore = count("audit_logs");

        // Begin grading fails in ProjectCommand -> rollback sheet, dedup, audit
        gradingControl.failProjectCommand = true;
        assertThatThrownBy(() -> gradingService.beginGrading(
                PROJECT_A_ID, ASSIGNMENT_A_ID, projectVersion(PROJECT_A_ID), "start-fail-cmd"))
                .isInstanceOf(RuntimeException.class);
        assertThat(count("grade_sheets")).isEqualTo(sheetsBefore);
        assertThat(count("request_deduplications")).isEqualTo(dedupBefore);
        assertThat(count("audit_logs")).isEqualTo(auditBefore);

        // Begin grading fails in AuditLogWriter -> rollback sheet, project status, dedup
        gradingControl.failProjectCommand = false;
        control.failAudit = true;
        assertThatThrownBy(() -> gradingService.beginGrading(
                PROJECT_A_ID, ASSIGNMENT_A_ID, projectVersion(PROJECT_A_ID), "start-fail-audit"))
                .isInstanceOf(RuntimeException.class);
        assertThat(count("grade_sheets")).isEqualTo(sheetsBefore);
        assertThat(projectStatus(PROJECT_A_ID)).isEqualTo(ProjectStatus.FINAL_SUBMITTED);
        assertThat(count("request_deduplications")).isEqualTo(dedupBefore);

        // Start cleanly, fill draft, then fail finalize on AuditLogWriter
        control.failAudit = false;
        var started = gradingService.beginGrading(
                PROJECT_A_ID, ASSIGNMENT_A_ID, projectVersion(PROJECT_A_ID), "start-ok");
        var draft = gradingService.saveDraft(PROJECT_A_ID, ASSIGNMENT_A_ID, 0, List.of(
                new GradeEntryInput(SV1_ID, progressCriterionId, "8", null, false),
                new GradeEntryInput(SV1_ID, productCriterionId, "8", null, false),
                new GradeEntryInput(SV1_ID, reportCriterionId, "8", null, false),
                new GradeEntryInput(SV2_ID, progressCriterionId, "8", null, false),
                new GradeEntryInput(SV2_ID, productCriterionId, "8", null, false),
                new GradeEntryInput(SV2_ID, reportCriterionId, "8", null, false)));
        control.failAudit = true;
        assertThatThrownBy(() -> gradingService.finalizeGradeSheet(
                PROJECT_A_ID, ASSIGNMENT_A_ID, started.projectVersion(), draft.newVersion(), "fin-fail-audit"))
                .isInstanceOf(RuntimeException.class);
        assertThat(count("grade_finalizations")).isZero();
        assertThat(count("grade_finalization_items")).isZero();
        assertThat(projectStatus(PROJECT_A_ID)).isEqualTo(ProjectStatus.GRADING);
        assertThat(jdbc.queryForObject("select status from grade_sheets where id = ?",
                String.class, started.sheetId())).isEqualTo(GradeSheetStatus.DRAFT.name());
    }
}
