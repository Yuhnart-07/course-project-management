package vn.edu.ptit.courseproject.registration.contracts.dto;

import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record Assignment(
        Long assignmentId,
        Long lecturerId,
        Instant startedAt,
        @Nullable Instant endedAt) {

    public Assignment {
        Objects.requireNonNull(assignmentId, "assignmentId");
        Objects.requireNonNull(lecturerId, "lecturerId");
        Objects.requireNonNull(startedAt, "startedAt");
    }
}
