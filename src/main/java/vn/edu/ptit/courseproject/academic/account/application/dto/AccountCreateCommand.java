package vn.edu.ptit.courseproject.academic.account.application.dto;

import org.jspecify.annotations.Nullable;

public record AccountCreateCommand(
        @Nullable String username,
        @Nullable String email,
        @Nullable String fullName,
        @Nullable String userType,
        @Nullable String studentCode) {
}
