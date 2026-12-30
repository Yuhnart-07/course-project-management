package vn.edu.ptit.courseproject.assessment.submission.application;

import java.nio.file.Files;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.annotation.Import;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.submission.support.SubmissionTestSupport;
import static org.assertj.core.api.Assertions.*;
import static vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport.PROJECT_A_ID;

@Import(SubmissionTestSupport.Dependencies.class)
class SubmissionFailureIntegrationTest extends SubmissionTestSupport {
    @org.springframework.beans.factory.annotation.Autowired SubmissionWriter writer;
    @org.springframework.beans.factory.annotation.Autowired SubmissionAccess access;
    @org.springframework.beans.factory.annotation.Autowired vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery schedules;
    @org.springframework.beans.factory.annotation.Autowired vn.edu.ptit.courseproject.assessment.submission.infrastructure.persistence.SubmissionRepository repository;
    @org.springframework.beans.factory.annotation.Autowired org.springframework.beans.factory.ObjectProvider<vn.edu.ptit.courseproject.assessment.submission.infrastructure.storage.LocalSubmissionStorage> stores;

    @org.junit.jupiter.api.Test void retrievesCommittedReceiptAfterAcknowledgementLost() throws Exception {
        var input = input(finalId, MilestoneType.FINAL, 1, 0, "ack");
        // Throw after returning from the actual transactional writer via the service coordinator.
        var acknowledgement = org.mockito.Mockito.mock(SubmissionWriter.class);
        org.mockito.Mockito.when(acknowledgement.isAvailable()).thenReturn(true);
        org.mockito.Mockito.when(acknowledgement.write(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any())).thenAnswer(call -> {
            writer.write(call.getArgument(0), call.getArgument(1), call.getArgument(2), call.getArgument(3));
            throw new org.springframework.transaction.TransactionSystemException("Simulated lost acknowledgement");
        });
        var coordinator = new SubmissionService(access, schedules, repository, stores, acknowledgement);
        var committed = coordinator.submit(input, new java.io.ByteArrayInputStream(
                vn.edu.ptit.courseproject.support.SubmissionFiles.zip(1024, 1)));
        assertThat(send(input, 1)).isEqualTo(committed);
        assertThat(rows("submissions")).isOne();
        assertThat(rows("request_deduplications")).isOne();
    }

    @ParameterizedTest
    @ValueSource(strings = {"submissions", "projects", "request_deduplications"})
    void rejectsWriteAndRestoresEveryEarlierStep(String table) throws Exception {
        // NOT VALID leaves the setup intact and rejects the next insert or update.
        jdbc.execute("alter table " + table + " add constraint simulated_failure check(false) not valid");
        try {
            assertThatThrownBy(() -> send(input(finalId, MilestoneType.FINAL, 1, 0, "fault"), 1))
                    .isInstanceOf(org.springframework.dao.DataAccessException.class);
        } finally {
            jdbc.execute("alter table " + table + " drop constraint simulated_failure");
        }
        assertThat(rows("submissions")).isZero();
        assertThat(rows("request_deduplications")).isZero();
        assertThat(jdbc.queryForObject("select status from projects where id=?", String.class, PROJECT_A_ID))
                .isEqualTo("IN_PROGRESS");
        assertThat(jdbc.queryForObject("select version from projects where id=?", Integer.class, PROJECT_A_ID)).isOne();
        assertThat(jdbc.queryForObject("select count(*) from audit_logs where entity_type='SUBMISSION'", Integer.class)).isZero();
        for (String folder : new String[]{"temporary", "submissions"}) {
            try (var files = Files.list(storageParent.resolve("private").resolve(folder))) {
                assertThat(files.count()).isZero();
            }
        }
    }
}
