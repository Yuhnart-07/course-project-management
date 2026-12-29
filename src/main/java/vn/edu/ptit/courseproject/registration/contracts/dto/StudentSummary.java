package vn.edu.ptit.courseproject.registration.contracts.dto;

import java.util.Objects;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record StudentSummary(
        Long studentId,
        String studentCode,
        String fullName,
        boolean inScope) {

    public StudentSummary {
        Objects.requireNonNull(studentId, "studentId");
        Objects.requireNonNull(studentCode, "studentCode");
        Objects.requireNonNull(fullName, "fullName");
    }
}
