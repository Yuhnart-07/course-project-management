package vn.edu.ptit.courseproject.assessment.submission.infrastructure.storage;

import java.nio.file.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class SubmissionPendingEvidenceTest {
    @TempDir Path directory;

    @Test void damagedMarkerBlocksOnlyItsScopedRequestAndSurvivesRestart() throws Exception {
        var store = new LocalSubmissionStorage(directory);
        var key = "v2." + UUID.randomUUID();
        var first = new SubmissionPublication.Request(1, "SUBMIT", key, "hash");
        var other = new SubmissionPublication.Request(2, "SUBMIT", key, "hash");
        var marker = directory.resolve("temporary").resolve(first.scope() + "." + UUID.randomUUID() + ".pending-v2");
        Files.write(marker, new byte[]{1});
        for (int i = 0; i < 2; i++) {
            var publication = new SubmissionPublication(store, mock(JdbcTemplate.class), mock(PlatformTransactionManager.class));
            assertThatThrownBy(() -> publication.requireResolved(first)).isInstanceOf(ContractException.class);
            assertThatCode(() -> publication.requireResolved(other)).doesNotThrowAnyException();
            assertThat(Files.readAllBytes(marker)).containsExactly(1);
        }
    }
}
