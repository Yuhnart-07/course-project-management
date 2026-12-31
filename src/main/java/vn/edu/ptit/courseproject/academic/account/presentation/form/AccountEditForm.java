package vn.edu.ptit.courseproject.academic.account.presentation.form;

import org.jspecify.annotations.Nullable;

public record AccountEditForm(
        @Nullable String email,
        @Nullable String fullName,
        @Nullable String studentCode) {
}
