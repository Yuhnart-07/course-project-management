package vn.edu.ptit.courseproject.academic.course.domain;

import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record Course(
        Long id,
        String code,
        String name,
        boolean active,
        Instant createdAt,
        Instant updatedAt) {

    public Course {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
