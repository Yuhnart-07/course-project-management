package vn.edu.ptit.courseproject.academic.contracts.dto;

import java.util.Objects;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record AccountSummary(
        Long userId,
        String fullName,
        UserType userType,
        boolean enabled) {

    public AccountSummary {
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(fullName, "fullName");
        Objects.requireNonNull(userType, "userType");
    }
}
