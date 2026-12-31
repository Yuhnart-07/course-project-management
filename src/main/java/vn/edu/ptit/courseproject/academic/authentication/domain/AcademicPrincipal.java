package vn.edu.ptit.courseproject.academic.authentication.domain;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.shared.security.AuthenticatedUser;

@NullMarked
public record AcademicPrincipal(
        Long userId,
        String username,
        UserType userType,
        int credentialsVersion,
        boolean mustChangePassword) implements AuthenticatedUser, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    public AcademicPrincipal {
        Objects.requireNonNull(userId, "userId");
        if (userId <= 0) {
            throw new IllegalArgumentException("userId must be positive");
        }
        Objects.requireNonNull(username, "username");
        Objects.requireNonNull(userType, "userType");
    }
}
