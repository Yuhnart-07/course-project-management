package vn.edu.ptit.courseproject.academic.contracts.dto;

import java.util.Objects;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record LecturerSummary(
        Long lecturerId,
        String fullName,
        boolean isActive,
        Integer maxSupervisedGroups) {

    public LecturerSummary {
        Objects.requireNonNull(lecturerId, "lecturerId");
        Objects.requireNonNull(fullName, "fullName");
        Objects.requireNonNull(maxSupervisedGroups, "maxSupervisedGroups");
    }
}
