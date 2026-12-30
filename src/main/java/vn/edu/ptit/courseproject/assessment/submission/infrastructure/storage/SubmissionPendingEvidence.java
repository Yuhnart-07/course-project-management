package vn.edu.ptit.courseproject.assessment.submission.infrastructure.storage;

import java.io.IOException;
import java.nio.file.*;
import java.util.Optional;

/** A request or file can have at most one unresolved publication. */
final class SubmissionPendingEvidence {
    private SubmissionPendingEvidence() {}

    static Optional<Path> unique(Path directory, String pattern) throws IOException {
        try (var entries = Files.newDirectoryStream(directory, pattern)) {
            var paths = entries.iterator();
            if (!paths.hasNext()) return Optional.empty();
            var first = paths.next();
            if (paths.hasNext()) throw LocalSubmissionStorage.failed();
            return Optional.of(first);
        }
    }
}
