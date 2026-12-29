package vn.edu.ptit.courseproject.assessment.submission;

import java.nio.file.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.ConfigurableApplicationContext;
import vn.edu.ptit.courseproject.CourseProjectApplication;
import vn.edu.ptit.courseproject.shared.exception.*;

import static org.assertj.core.api.Assertions.*;

class DockerStorageStartupTest {
    @TempDir Path tempRoot;

    private ConfigurableApplicationContext start(String storageRoot) {
        return CourseProjectApplication.application()
                .profiles("docker", "test")
                .run(
                        "--server.port=0",
                        "--server.address=127.0.0.1",
                        "--spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration",
                        "--submission.storage-root=" + storageRoot
                );
    }

    @Test
    void rejectsBlankStorageRootOnDockerProfile() {
        assertThatThrownBy(() -> {
            try (var ctx = start("")) {
                fail("Expected startup failure for blank storage root");
            }
        }).hasRootCauseInstanceOf(IllegalStateException.class)
          .rootCause().hasMessageContaining("SUBMISSION_STORAGE_ROOT is required");
    }

    @Test
    void rejectsRelativeAndInsideWorkdirStorageRootsOnDockerProfile() {
        for (String bad : new String[]{"relative/storage", Path.of("target/invalid-docker-storage").toAbsolutePath().toString()}) {
            assertThatThrownBy(() -> {
                try (var ctx = start(bad)) {
                    fail("Expected startup failure for invalid storage root: " + bad);
                }
            }).hasRootCauseInstanceOf(ContractException.class)
              .rootCause()
              .satisfies(ex -> assertThat(((ContractException) ex).code()).isEqualTo(ErrorCode.FILE_STORAGE_FAILED));
        }
    }

    @Test
    void startsAndInitializesDirectoriesForValidStorageRootOnDockerProfile() {
        Path valid = tempRoot.resolve("docker-storage");
        try (var ctx = start(valid.toString())) {
            assertThat(ctx.isRunning()).isTrue();
            assertThat(Files.isDirectory(valid.resolve("temporary"))).isTrue();
            assertThat(Files.isDirectory(valid.resolve("submissions"))).isTrue();
        }
    }
}
