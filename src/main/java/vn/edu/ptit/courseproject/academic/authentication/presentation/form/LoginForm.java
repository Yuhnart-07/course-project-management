package vn.edu.ptit.courseproject.academic.authentication.presentation.form;

import org.jspecify.annotations.Nullable;

public record LoginForm(
        @Nullable String username,
        @Nullable String password) {
}
