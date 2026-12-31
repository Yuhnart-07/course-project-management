package vn.edu.ptit.courseproject.academic.authentication.presentation.form;

import org.jspecify.annotations.Nullable;

public record ChangePasswordForm(
        @Nullable String currentPassword,
        @Nullable String newPassword,
        @Nullable String confirmPassword) {
}
