package vn.edu.ptit.courseproject.academic.account.domain;

import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import vn.edu.ptit.courseproject.academic.contracts.dto.AccountSummary;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;

@NullMarked
public record ManagedAccount(
        Long userId,
        String username,
        String email,
        String fullName,
        UserType userType,
        @Nullable String studentCode,
        boolean enabled,
        boolean mustChangePassword,
        int credentialsVersion,
        Instant createdAt,
        Instant updatedAt) {

    public ManagedAccount {
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(username, "username");
        Objects.requireNonNull(email, "email");
        Objects.requireNonNull(fullName, "fullName");
        Objects.requireNonNull(userType, "userType");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public AccountSummary toSummary() {
        return new AccountSummary(userId, fullName, userType, enabled);
    }

    public String roleLabel() {
        return switch (userType) {
            case ADMIN -> "Phòng Giáo vụ";
            case LECTURER -> "Giảng viên";
            case STUDENT -> "Sinh viên";
        };
    }
}
