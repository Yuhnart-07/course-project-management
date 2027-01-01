package vn.edu.ptit.courseproject.academic.courseclass.presentation.form;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record PlanAdjustmentForm(
        @Nullable String planStartsAt,
        @Nullable String planEndsAt,
        @Nullable String registrationOpensAt,
        @Nullable String registrationDueAt,
        @Nullable String resubmissionDueAt,
        @Nullable String reviewDueAt,
        @Nullable Boolean rescheduleUnopenedRegistration,
        @Nullable Long exceptionId,
        @Nullable Long projectId,
        @Nullable String reason) {
}
