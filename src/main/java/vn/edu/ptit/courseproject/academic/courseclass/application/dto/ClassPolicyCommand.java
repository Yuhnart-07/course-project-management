package vn.edu.ptit.courseproject.academic.courseclass.application.dto;

import java.time.Duration;
import java.time.Instant;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record ClassPolicyCommand(
        @Nullable Integer minMembers,
        @Nullable Integer maxMembers,
        @Nullable Instant registrationOpensAt,
        @Nullable Instant registrationDueAt,
        @Nullable Instant resubmissionDueAt,
        @Nullable Instant reviewDueAt,
        @Nullable Instant planStartsAt,
        @Nullable Instant planEndsAt,
        @Nullable Duration resendDuration) {
}
