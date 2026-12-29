package vn.edu.ptit.courseproject.academic.contracts.dto;

import java.util.Objects;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record ClassInfo(
        Long classId,
        String code,
        Long courseId,
        Long semesterId,
        ClassStatus status) {

    public ClassInfo {
        Objects.requireNonNull(classId, "classId");
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(courseId, "courseId");
        Objects.requireNonNull(semesterId, "semesterId");
        Objects.requireNonNull(status, "status");
    }
}
