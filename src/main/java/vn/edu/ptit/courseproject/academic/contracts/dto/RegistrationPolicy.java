package vn.edu.ptit.courseproject.academic.contracts.dto;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record RegistrationPolicy(
        Long classId,
        Integer minMembers,
        Integer maxMembers,
        @Nullable Instant registrationOpensAt,
        @Nullable Instant registrationDueAt,
        @Nullable Instant resubmissionDueAt,
        @Nullable Instant reviewDueAt,
        @Nullable Instant actualOpenAt,
        Duration resendDuration) {

    public RegistrationPolicy {
        Objects.requireNonNull(classId, "classId");
        Objects.requireNonNull(minMembers, "minMembers");
        Objects.requireNonNull(maxMembers, "maxMembers");
        Objects.requireNonNull(resendDuration, "resendDuration");
    }
}
