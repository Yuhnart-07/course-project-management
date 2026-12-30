package vn.edu.ptit.courseproject.assessment.submission.application;

import org.junit.jupiter.api.Test;
import java.nio.file.Files;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.MilestoneExtensionInput;
import vn.edu.ptit.courseproject.assessment.milestone.domain.ExtensionKind;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.submission.support.SubmissionTestSupport;
import vn.edu.ptit.courseproject.shared.exception.*;
import static org.assertj.core.api.Assertions.*;
import static vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport.*;

@org.springframework.context.annotation.Import(SubmissionTestSupport.Dependencies.class)
class SubmissionServiceIntegrationTest extends SubmissionTestSupport {
    @Test void finalFirstTransitionsAndProgressStillAccepted() throws Exception {
        var first = send(input(finalId, MilestoneType.FINAL, 1, 0, "first"), 1);
        var second = send(input(finalId, MilestoneType.FINAL, 2, 1, "second"), 2);
        var progress = send(input(progressId, MilestoneType.PROGRESS, 2, 0, "progress"), 3);
        assertThat(first.version()).isEqualTo(1);
        assertThat(second.version()).isEqualTo(2);
        assertThat(progress.version()).isEqualTo(1);
        assertThat(jdbc.queryForObject("select status from projects where id = ?", String.class, PROJECT_A_ID))
                .isEqualTo("FINAL_SUBMITTED");
        assertThat(rows("submissions")).isEqualTo(3);
        assertThat(rows("request_deduplications")).isEqualTo(3);
        assertThat(jdbc.queryForObject("select count(*) from audit_logs where entity_type='SUBMISSION' and actor_id=?",
                Integer.class, SV1_ID)).isEqualTo(3);
    }

    @Test void auditFailureRollsBackFinalSubmissionAndKey() throws Exception {
        var published = storageParent.resolve("private/submissions");
        long before = fileCount(published);
        control.failAudit = true;
        assertThatThrownBy(() -> send(input(finalId, MilestoneType.FINAL, 1, 0, "audit"), 1))
                .isInstanceOf(IllegalStateException.class).hasMessage("Simulated audit log failure");
        assertThat(rows("submissions")).isZero();
        assertThat(rows("request_deduplications")).isZero();
        assertThat(jdbc.queryForObject("select status from projects where id = ?", String.class, PROJECT_A_ID))
                .isEqualTo("IN_PROGRESS");
        assertThat(fileCount(published)).isEqualTo(before);
        assertThat(fileCount(storageParent.resolve("private/temporary"))).isZero();
    }

    @Test void extensionOnlyChangesSubsequentClassificationForThatGroup() throws Exception {
        control.now = FIXED_NOW.plusSeconds(4000);
        var before = send(input(progressId, MilestoneType.PROGRESS, 1, 0, "late"), 1);
        assertThat(before.late()).isTrue();
        as(COORD_ID);
        milestoneService.extendMilestone(CLASS_ID, progressId,
                new MilestoneExtensionInput(PROJECT_A_ID, ExtensionKind.ON_TIME,
                        FIXED_NOW.plusSeconds(5000), null, "Gia hạn riêng", false));
        as(SV1_ID);
        var after = send(input(progressId, MilestoneType.PROGRESS, 1, 1, "on-time"), 2);
        assertThat(after.late()).isFalse();
        assertThat(jdbc.queryForObject("select is_late from submissions where id=?", Boolean.class,
                before.submissionId())).isTrue();
        as(SV2_ID);
        var other = send(new vn.edu.ptit.courseproject.assessment.submission.application.dto.SubmissionInput(
                PROJECT_B_ID, progressId, MilestoneType.PROGRESS, ASSIGNMENT_B_ID, 1, 0, "v2." + java.util.UUID.randomUUID(),
                "", null, "report.zip", "application/zip"), 3);
        assertThat(other.late()).isTrue();
    }

    @Test void protectsMilestoneTypeAndDeletionAfterSubmission() throws Exception {
        send(input(progressId, MilestoneType.PROGRESS, 1, 0, "protect"), 1);
        as(COORD_ID);
        assertThatThrownBy(() -> milestoneService.deleteMilestone(CLASS_ID, progressId)).isInstanceOf(ContractException.class);
        var changed = new vn.edu.ptit.courseproject.assessment.milestone.application.dto.MilestoneInput(
                "Tiến độ", MilestoneType.FINAL, FIXED_NOW.minusSeconds(3600), FIXED_NOW.plusSeconds(3600),
                true, FIXED_NOW.plusSeconds(7200));
        assertThatThrownBy(() -> milestoneService.updateMilestone(CLASS_ID, progressId, changed)).isInstanceOf(ContractException.class);
        assertThat(rows("submissions")).isOne();
    }

    @Test void corruptUnrelatedLegacyMarkerDoesNotBlockFreshRequest() throws Exception {
        var marker = storageParent.resolve("private/temporary").resolve(java.util.UUID.randomUUID() + ".pending");
        Files.write(marker, new byte[]{1});
        try {
            assertThat(send(input(progressId, MilestoneType.PROGRESS, 1, 0, "independent"), 1).version()).isOne();
            assertThat(Files.exists(marker)).isTrue();
        } finally {
            Files.delete(marker);
        }
    }

    @Test void staleAssignmentRejectedEvenWithCurrentProjectVersion() {
        var stale = new vn.edu.ptit.courseproject.assessment.submission.application.dto.SubmissionInput(
                PROJECT_A_ID, progressId, MilestoneType.PROGRESS, ASSIGNMENT_B_ID, 1, 0,
                "v2." + java.util.UUID.randomUUID(), "", null, "report.zip", "application/zip");
        assertThatThrownBy(() -> send(stale, 1)).isInstanceOfSatisfying(ContractException.class,
                ex -> assertThat(ex.code()).isEqualTo(ErrorCode.VERSION_CONFLICT));
        assertThat(rows("submissions")).isZero();
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.EnumSource(value=vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus.class,
            names={"IN_PROGRESS","FINAL_SUBMITTED"}, mode=org.junit.jupiter.params.provider.EnumSource.Mode.EXCLUDE)
    void rejectsEveryOtherProjectStatusThroughService(vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus status) {
        jdbc.update("update projects set status=? where id=?", status.name(), PROJECT_A_ID);
        assertThatThrownBy(() -> send(input(progressId, MilestoneType.PROGRESS, 1, 0, "state"), 1))
                .isInstanceOf(ContractException.class);
        assertThat(rows("submissions")).isZero();
        assertThat(rows("request_deduplications")).isZero();
    }

    private static long fileCount(java.nio.file.Path directory) throws java.io.IOException {
        if (Files.notExists(directory)) {
            return 0;
        }
        try (var entries = Files.list(directory)) {
            return entries.count();
        }
    }
}
