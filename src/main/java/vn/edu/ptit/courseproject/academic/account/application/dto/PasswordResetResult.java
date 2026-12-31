package vn.edu.ptit.courseproject.academic.account.application.dto;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record PasswordResetResult(Long userId, String username, String temporaryPassword) {
}
