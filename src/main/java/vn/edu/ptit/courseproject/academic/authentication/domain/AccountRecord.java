package vn.edu.ptit.courseproject.academic.authentication.domain;

import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;

@NullMarked
public record AccountRecord(
        Long userId,
        String username,
        String email,
        String fullName,
        UserType userType,
        @Nullable String studentCode,
        String passwordHash,
        boolean mustChangePassword,
        int credentialsVersion,
        boolean enabled) {

    public AccountRecord {
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(username, "username");
        Objects.requireNonNull(email, "email");
        Objects.requireNonNull(fullName, "fullName");
        Objects.requireNonNull(userType, "userType");
        Objects.requireNonNull(passwordHash, "passwordHash");
    }

    public AcademicPrincipal toPrincipal() {
        return new AcademicPrincipal(userId, username, userType, credentialsVersion, mustChangePassword);
    }
}
