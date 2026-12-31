package vn.edu.ptit.courseproject.academic.lecturer.domain;

import java.util.Objects;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record LecturerOption(
        Long lecturerId,
        String username,
        String fullName,
        String email) {

    public LecturerOption {
        Objects.requireNonNull(lecturerId, "lecturerId");
        Objects.requireNonNull(username, "username");
        Objects.requireNonNull(fullName, "fullName");
        Objects.requireNonNull(email, "email");
    }
}
