package vn.edu.ptit.courseproject.academic.account.presentation.form;

import org.jspecify.annotations.Nullable;

public record AccountCreateForm(
        @Nullable String username,
        @Nullable String email,
        @Nullable String fullName,
        @Nullable String userType,
        @Nullable String studentCode) {
}
