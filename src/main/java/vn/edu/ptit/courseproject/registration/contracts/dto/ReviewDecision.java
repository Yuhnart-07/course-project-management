package vn.edu.ptit.courseproject.registration.contracts.dto;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record ReviewDecision(
        Decision decision,
        Instant decidedAt,
        @Nullable String reason,
        @Nullable Instant notifiedAt,
        @Nullable Instant resubmitDueAt,
        @Nullable Duration requiredResendDuration) {

    public ReviewDecision {
        Objects.requireNonNull(decision, "decision");
        Objects.requireNonNull(decidedAt, "decidedAt");
    }
}
