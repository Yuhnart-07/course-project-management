package vn.edu.ptit.courseproject.academic.semester.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record Semester(
        Long id,
        String code,
        String name,
        LocalDate startsOn,
        LocalDate endsOn,
        Instant createdAt,
        Instant updatedAt) {

    public Semester {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(startsOn, "startsOn");
        Objects.requireNonNull(endsOn, "endsOn");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
