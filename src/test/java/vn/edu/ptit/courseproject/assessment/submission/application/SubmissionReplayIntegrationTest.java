package vn.edu.ptit.courseproject.assessment.submission.application;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.submission.support.SubmissionTestSupport;
import vn.edu.ptit.courseproject.shared.exception.*;
import static org.assertj.core.api.Assertions.*;
import static vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport.*;

@org.springframework.context.annotation.Import(SubmissionTestSupport.Dependencies.class)
class SubmissionReplayIntegrationTest extends SubmissionTestSupport {
    @Test void replaysRecordedLegacyKeyAndRequiresReloadForUnknownLegacyKey() throws Exception {
        var first = send(input(progressId, MilestoneType.PROGRESS, 1, 0, "migration"), 1);
        String key = java.util.UUID.randomUUID().toString();
        var legacy = new vn.edu.ptit.courseproject.assessment.submission.application.dto.SubmissionInput(
                PROJECT_A_ID, progressId, MilestoneType.PROGRESS, null, 1, 0, key, "", null, "report.zip", "application/zip");
        assertThatThrownBy(() -> send(legacy, 1)).isInstanceOfSatisfying(ContractException.class,
                e -> assertThat(e.code()).isEqualTo(ErrorCode.VERSION_CONFLICT));
        String checksum = jdbc.queryForObject("select checksum_sha256 from submissions where id=?", String.class, first.submissionId());
        jdbc.update("update request_deduplications set request_hash=?, idempotency_key=? where resource_id=?",
                SubmissionFingerprint.of(legacy, checksum), key, first.submissionId());
        assertThat(send(legacy, 1)).isEqualTo(first);
        jdbc.update("update accounts set enabled=false where user_id=?", SV1_ID);
        assertThatThrownBy(() -> send(legacy, 1)).isInstanceOfSatisfying(ContractException.class,
                e -> assertThat(e.code()).isEqualTo(ErrorCode.ACCESS_DENIED));
    }

    @Test void rejectsReceiptPointingAtLaterVersionWithIdenticalBytes() throws Exception {
        var original = input(progressId, MilestoneType.PROGRESS, 1, 0, "original");
        var first = send(original, 1);
        var second = send(input(progressId, MilestoneType.PROGRESS, 1, 1, "next"), 1);
        jdbc.update("update request_deduplications set resource_id=? where resource_id=?", second.submissionId(), first.submissionId());
        assertThatThrownBy(() -> send(original, 1)).isInstanceOfSatisfying(ContractException.class,
                error -> assertThat(error.code()).isEqualTo(ErrorCode.FILE_STORAGE_FAILED));
    }

    @Test void staleRequestReturnsOriginalReceiptOnlyWhenContentsAndScopeMatch() throws Exception {
        var input = input(finalId, MilestoneType.FINAL, 1, 0, "retry");
        var receipt = send(input, 1);
        send(input(finalId, MilestoneType.FINAL, 2, 1, "second"), 2);
        control.now = FIXED_NOW.plusSeconds(20000);
        assertThat(send(input, 1)).isEqualTo(receipt);
        assertThatThrownBy(() -> send(input, 2)).isInstanceOfSatisfying(ContractException.class,
                error -> assertThat(error.code()).isEqualTo(ErrorCode.DUPLICATE_REQUEST_CONFLICT));
        as(SV_OUTSIDE_ID);
        assertThatThrownBy(() -> send(input, 1)).isInstanceOfSatisfying(ContractException.class,
                error -> assertThat(error.code()).isEqualTo(ErrorCode.ACCESS_DENIED));
        assertThat(rows("submissions")).isEqualTo(2);
    }
}
