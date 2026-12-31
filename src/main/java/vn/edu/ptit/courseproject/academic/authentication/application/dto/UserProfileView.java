package vn.edu.ptit.courseproject.academic.authentication.application.dto;

import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;

@NullMarked
public record UserProfileView(
        Long userId,
        String username,
        String fullName,
        String email,
        UserType userType,
        @Nullable String studentCode,
        boolean mustChangePassword) {

    public UserProfileView {
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(username, "username");
        Objects.requireNonNull(fullName, "fullName");
        Objects.requireNonNull(email, "email");
        Objects.requireNonNull(userType, "userType");
    }

    public String roleLabel() {
        return switch (userType) {
            case ADMIN -> "Phòng Giáo vụ";
            case LECTURER -> "Giảng viên";
            case STUDENT -> "Sinh viên";
        };
    }
}
