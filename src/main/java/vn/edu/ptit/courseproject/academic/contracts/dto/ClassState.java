package vn.edu.ptit.courseproject.academic.contracts.dto;

import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record ClassState(
        ClassStatus status,
        @Nullable Instant activeAt,
        @Nullable Instant actualOpenAt,
        @Nullable Instant rubricLockedAt,
        @Nullable Instant closedAt) {

    public ClassState {
        Objects.requireNonNull(status, "status");
    }
}
