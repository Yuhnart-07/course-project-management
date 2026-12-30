package vn.edu.ptit.courseproject.assessment.publication.application;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.GradeEntryInput;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.MilestoneExtensionInput;
import vn.edu.ptit.courseproject.assessment.milestone.domain.ExtensionKind;
import vn.edu.ptit.courseproject.assessment.publication.support.PublicationTestSupport;
import vn.edu.ptit.courseproject.assessment.submission.application.dto.SubmissionInput;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.support.SubmissionFiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport.*;

class PublicationWorkflowIntegrationTest extends PublicationTestSupport {

    @Autowired
    private vn.edu.ptit.courseproject.assessment.publication.infrastructure.persistence.PublicationRepository pubRepo;

    @Test
    void inspectsFinalizedSheetAndBlocksNeverFinalizedDraftAt12_2() {
        // UC-055 on finalized Group A
        var view = publicationViewService.detail(PROJECT_A_ID);
        assertThat(view.sheetStatus()).isEqualTo(GradeSheetStatus.FINALIZED);
        assertThat(view.integrityReport()).isNotNull();
        assertThat(view.integrityReport().passed()).isTrue();
        assertThat(view.integrityReport().checks()).hasSize(6);
        assertThat(view.activeRows()).hasSize(2);
        assertThat(view.lockedSubmission()).isNotNull();
        assertThat(view.lockedSubmission().versionNo()).isEqualTo(1);
        assertThat(view.canDecide()).isTrue();
        assertThat(view.returnedDraftOnly()).isFalse();

        // Group A scores: SV1=8.20 (8/9/7), SV2=8.01 (8/8.01/8)
        assertThat(view.activeRows().stream()
                .filter(r -> r.studentId().equals(SV1_ID)).findFirst().orElseThrow().weightedTotal())
                .isEqualByComparingTo("8.20");
        assertThat(view.activeRows().stream()
                .filter(r -> r.studentId().equals(SV2_ID)).findFirst().orElseThrow().weightedTotal())
                .isEqualByComparingTo("8.01");

        // AT12.2: Group C is DRAFT and never finalized -> INVALID_STATE
        assertThatThrownBy(() -> publicationViewService.detail(PROJECT_C_ID))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.INVALID_STATE));

        // Queue excludes never-finalized Group C
        var queue = publicationViewService.queue("all", null, 0, 20);
        assertThat(queue.pendingCount()).isEqualTo(1);
        assertThat(queue.publishedCount()).isZero();
        assertThat(queue.returnedCount()).isZero();
        assertThat(queue.items()).extracting(i -> i.projectId()).containsExactly(PROJECT_A_ID);
    }

    @Test
    void returnsSheetKeepsLocksAllowsRefinalizeWithDiffAndRejectsStaleFinalizationAt12_3_4_5_9() {
        // AT12.3: blank reason rejected
        assertThatThrownBy(() -> publicationService.returnGradeSheet(
                PROJECT_A_ID, finalizationA1Id, projectAVersion, sheetAVersion, "   ", "ret-blank"))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.VALIDATION_FAILED));
        assertThat(sheetStatus(PROJECT_A_ID)).isEqualTo("FINALIZED");
        assertThat(projectStatus(PROJECT_A_ID)).isEqualTo(ProjectStatus.GRADED);

        // AT12.3: valid return succeeds and updates both statuses atomically
        var ret = publicationService.returnGradeSheet(
                PROJECT_A_ID, finalizationA1Id, projectAVersion, sheetAVersion,
                "Cần đối chiếu lại điểm Báo cáo", "ret-valid-1");
        assertThat(ret.replayed()).isFalse();
        assertThat(sheetStatus(PROJECT_A_ID)).isEqualTo("DRAFT");
        assertThat(projectStatus(PROJECT_A_ID)).isEqualTo(ProjectStatus.GRADING);
        assertThat(jdbc.queryForObject("select current_finalization_id from grade_sheets where id = ?",
                Long.class, sheetAId)).isNull();
        assertThat(jdbc.queryForObject("select ended_at from supervisor_assignments where id = ?",
                java.sql.Timestamp.class, ASSIGNMENT_A_ID)).isNull();
        assertThat(count("grade_returns")).isEqualTo(1);

        // AT12.2: ADMIN viewing returned DRAFT sees ONLY immutable history #1, canDecide=false
        var returnedView = publicationViewService.detail(PROJECT_A_ID);
        assertThat(returnedView.returnedDraftOnly()).isTrue();
        assertThat(returnedView.canDecide()).isFalse();
        assertThat(returnedView.history()).hasSize(1);
        assertThat(returnedView.history().get(0).returnInfo().reason()).isEqualTo("Cần đối chiếu lại điểm Báo cáo");

        // AT12.4: submission lock remains active after return (cannot submit or extend project)
        as(SV1_ID);
        assertThatThrownBy(() -> submissionService.submit(
                new SubmissionInput(PROJECT_A_ID, finalId, MilestoneType.FINAL, ASSIGNMENT_A_ID,
                        projectVersion(PROJECT_A_ID), 1,
                        "v2." + UUID.nameUUIDFromBytes("after-return".getBytes(StandardCharsets.UTF_8)),
                        "", null, "after.zip", "application/zip"),
                new ByteArrayInputStream(SubmissionFiles.zip(1024, 2))))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.INVALID_STATE));
        as(COORD_ID);
        assertThatThrownBy(() -> milestoneService.extendMilestone(CLASS_ID, finalId,
                new MilestoneExtensionInput(PROJECT_A_ID, ExtensionKind.ON_TIME,
                        finalClosesAt.plusSeconds(3600), finalClosesAt.plusSeconds(7200),
                        "Thử gia hạn sau trả", false)))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.INVALID_STATE));

        // AT12.5: Advisor adjusts score and re-finalizes as #2
        as(ADVISOR_ID);
        var draft2 = gradingService.saveDraft(PROJECT_A_ID, ASSIGNMENT_A_ID, sheetVersion(PROJECT_A_ID), List.of(
                new GradeEntryInput(SV1_ID, reportCriterionId, "9.00", "Đã bổ sung minh chứng", false)));
        var fin2 = gradingService.finalizeGradeSheet(PROJECT_A_ID, ASSIGNMENT_A_ID,
                projectVersion(PROJECT_A_ID), draft2.newVersion(), "pub-fin-a-2");
        assertThat(fin2.sequenceNo()).isEqualTo(2);

        // AT12.5: ADMIN sees 2 finalizations and exact diff (7.00 -> 9.00)
        as(ADMIN_ID);
        var view2 = publicationViewService.detail(PROJECT_A_ID);
        assertThat(view2.history()).hasSize(2);
        assertThat(view2.history().get(0).sequenceNo()).isEqualTo(2);
        assertThat(view2.history().get(0).diffsFromPrevious()).hasSize(1);
        assertThat(view2.history().get(0).diffsFromPrevious().get(0).previousScore()).isEqualByComparingTo("7.00");
        assertThat(view2.history().get(0).diffsFromPrevious().get(0).currentScore()).isEqualByComparingTo("9.00");

        // AT12.9: stale finalizationId (#1) rejected on both return and publish after #2 exists
        assertThatThrownBy(() -> publicationService.returnGradeSheet(
                PROJECT_A_ID, finalizationA1Id, projectVersion(PROJECT_A_ID), sheetVersion(PROJECT_A_ID),
                "Lệnh trả cũ", "ret-stale"))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.VERSION_CONFLICT));
        assertThatThrownBy(() -> publicationService.publishGradeSheet(
                PROJECT_A_ID, finalizationA1Id, ASSIGNMENT_A_ID,
                projectVersion(PROJECT_A_ID), sheetVersion(PROJECT_A_ID), "pub-stale"))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.VERSION_CONFLICT));
    }

    @Test
    void publishesIndependentlyEndsAssignmentAndRejectsDraftOrRepeatPublishAt12_6_7_10() {
        // AT12.6: publishing a DRAFT sheet (Group C) is rejected
        assertThatThrownBy(() -> publicationService.publishGradeSheet(
                PROJECT_C_ID, 99999L, ASSIGNMENT_C_ID, projectVersion(PROJECT_C_ID), 0, "pub-draft"))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.INVALID_STATE));

        // AT12.7: Group B is still IN_PROGRESS, yet Group A publishes independently
        assertThat(projectStatus(PROJECT_B_ID)).isEqualTo(ProjectStatus.IN_PROGRESS);
        var pub = publicationService.publishGradeSheet(
                PROJECT_A_ID, finalizationA1Id, ASSIGNMENT_A_ID, projectAVersion, sheetAVersion, "pub-ok-a");
        assertThat(pub.studentCount()).isEqualTo(2);
        assertThat(pub.endedAssignmentId()).isEqualTo(ASSIGNMENT_A_ID);
        assertThat(sheetStatus(PROJECT_A_ID)).isEqualTo("PUBLISHED");
        assertThat(projectStatus(PROJECT_A_ID)).isEqualTo(ProjectStatus.COMPLETED);
        assertThat(jdbc.queryForObject("select ended_at from supervisor_assignments where id = ?",
                java.sql.Timestamp.class, ASSIGNMENT_A_ID)).isNotNull();
        assertThat(jdbc.queryForObject("select published_finalization_id from grade_sheets where id = ?",
                Long.class, sheetAId)).isEqualTo(finalizationA1Id);

        // AT12.10: returning or re-publishing an already PUBLISHED sheet (matching version) is INVALID_STATE
        int publishedSheetVer = sheetVersion(PROJECT_A_ID);
        int completedProjectVer = projectVersion(PROJECT_A_ID);
        assertThatThrownBy(() -> publicationService.returnGradeSheet(
                PROJECT_A_ID, finalizationA1Id, completedProjectVer, publishedSheetVer,
                "Thử trả sau công bố", "ret-after-pub"))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.INVALID_STATE));
        assertThatThrownBy(() -> publicationService.publishGradeSheet(
                PROJECT_A_ID, finalizationA1Id, ASSIGNMENT_A_ID, completedProjectVer, publishedSheetVer, "pub-again"))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.INVALID_STATE));
    }

    @Test
    void rollsBackReturnAndPublishAtomicallyWhenProjectCommandOrAuditFails() {
        int auditBefore = count("audit_logs");

        // Return fails inside ProjectCommand -> no grade_returns row, sheet still FINALIZED
        pubControl.failProjectCommand = true;
        assertThatThrownBy(() -> publicationService.returnGradeSheet(
                PROJECT_A_ID, finalizationA1Id, projectAVersion, sheetAVersion, "Lỗi cmd", "ret-fail-cmd"))
                .isInstanceOf(IllegalStateException.class);
        assertThat(count("grade_returns")).isZero();
        assertThat(sheetStatus(PROJECT_A_ID)).isEqualTo("FINALIZED");
        assertThat(projectStatus(PROJECT_A_ID)).isEqualTo(ProjectStatus.GRADED);

        // Publish fails inside AuditLogWriter -> sheet still FINALIZED, project still GRADED, assignment still active
        pubControl.failProjectCommand = false;
        control.failAudit = true;
        assertThatThrownBy(() -> publicationService.publishGradeSheet(
                PROJECT_A_ID, finalizationA1Id, ASSIGNMENT_A_ID, projectAVersion, sheetAVersion, "pub-fail-audit"))
                .isInstanceOf(IllegalStateException.class);
        assertThat(sheetStatus(PROJECT_A_ID)).isEqualTo("FINALIZED");
        assertThat(projectStatus(PROJECT_A_ID)).isEqualTo(ProjectStatus.GRADED);
        assertThat(jdbc.queryForObject("select ended_at from supervisor_assignments where id = ?",
                java.sql.Timestamp.class, ASSIGNMENT_A_ID)).isNull();
        assertThat(count("audit_logs")).isEqualTo(auditBefore);
        assertThat(pubRepo.findRecordedRequest(ADMIN_ID, "PUBLISH_GRADE", "pub-fail-audit")).isEmpty();
    }

    @Test
    void rejectsReturnAndPublishOnClosedClassAndOpensCorruptSnapshotForReturn_TP5() {
        // K_P5: corrupt snapshot weight_percent (sum != 100%) -> detail still opens with weightedTotal=null and failed integrity
        jdbc.update("""
                update grade_finalization_items
                set weight_percent = 25
                where finalization_id = ? and student_id = ? and criterion_id = ?
                """, finalizationA1Id, SV1_ID, progressCriterionId);

        var corruptView = publicationViewService.detail(PROJECT_A_ID);
        assertThat(corruptView.integrityReport()).isNotNull();
        assertThat(corruptView.integrityReport().passed()).isFalse();
        assertThat(corruptView.integrityReport().checks())
                .anyMatch(c -> c.code().equals("SCORES_AND_WEIGHTS") && !c.passed());
        assertThat(corruptView.activeRows().stream()
                .filter(r -> r.studentId().equals(SV1_ID)).findFirst().orElseThrow().weightedTotal())
                .isNull();

        // Publish is blocked (INVALID_STATE), return is STILL allowed so PGV can send it back
        assertThatThrownBy(() -> publicationService.publishGradeSheet(
                PROJECT_A_ID, finalizationA1Id, ASSIGNMENT_A_ID, projectAVersion, sheetAVersion, "tp5-pub-corrupt"))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.INVALID_STATE));
        var returned = publicationService.returnGradeSheet(
                PROJECT_A_ID, finalizationA1Id, projectAVersion, sheetAVersion, "Lệch trọng số bản chốt", "tp5-ret-corrupt");
        assertThat(returned.replayed()).isFalse();

        // Restore a valid finalized sheet (#2) and close the class -> both return and publish must reject INVALID_STATE
        as(ADVISOR_ID);
        var fin2 = gradingService.finalizeGradeSheet(
                PROJECT_A_ID, ASSIGNMENT_A_ID, projectVersion(PROJECT_A_ID), sheetVersion(PROJECT_A_ID), "tp5-fin-2");
        jdbc.update("update course_classes set status = 'CLOSED', closed_at = now() where id = ?", CLASS_ID);

        as(ADMIN_ID);
        assertThatThrownBy(() -> publicationService.returnGradeSheet(
                PROJECT_A_ID, fin2.finalizationId(), projectVersion(PROJECT_A_ID), fin2.sheetVersion(),
                "Thử trả lớp đã đóng", "tp5-ret-closed"))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.INVALID_STATE));
        assertThatThrownBy(() -> publicationService.publishGradeSheet(
                PROJECT_A_ID, fin2.finalizationId(), ASSIGNMENT_A_ID,
                projectVersion(PROJECT_A_ID), fin2.sheetVersion(), "tp5-pub-closed"))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.INVALID_STATE));
    }
}
