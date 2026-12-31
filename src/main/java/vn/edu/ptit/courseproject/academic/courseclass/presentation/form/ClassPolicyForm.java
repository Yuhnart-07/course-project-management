package vn.edu.ptit.courseproject.academic.courseclass.presentation.form;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record ClassPolicyForm(
        @Nullable Integer minMembers,
        @Nullable Integer maxMembers,
        @Nullable String registrationOpensAt,
        @Nullable String registrationDueAt,
        @Nullable String resubmissionDueAt,
        @Nullable String reviewDueAt,
        @Nullable String planStartsAt,
        @Nullable String planEndsAt,
        @Nullable Long resendDurationHours) {
}
