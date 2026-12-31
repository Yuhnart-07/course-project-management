package vn.edu.ptit.courseproject.academic.courseclass.application.dto;

import java.time.Instant;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record PlanAdjustmentCommand(
        @Nullable Instant planStartsAt,
        @Nullable Instant planEndsAt,
        @Nullable Instant registrationOpensAt,
        @Nullable Instant registrationDueAt,
        @Nullable Instant resubmissionDueAt,
        @Nullable Instant reviewDueAt,
        boolean rescheduleUnopenedRegistration,
        @Nullable Long exceptionId,
        @Nullable Long projectId,
        @Nullable String reason) {
}
