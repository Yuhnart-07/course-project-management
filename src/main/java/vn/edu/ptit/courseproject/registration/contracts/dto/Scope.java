package vn.edu.ptit.courseproject.registration.contracts.dto;

import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record Scope(
        Long classId,
        @Nullable Long projectId,
        @Nullable Long studentId) {

    public Scope {
        Objects.requireNonNull(classId, "classId");
    }
}
