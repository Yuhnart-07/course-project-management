package vn.edu.ptit.courseproject.academic.account.application.dto;

import org.jspecify.annotations.Nullable;

public record AccountUpdateCommand(
        @Nullable String email,
        @Nullable String fullName,
        @Nullable String studentCode) {
}
