package vn.edu.ptit.courseproject.academic.contracts.dto;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record Rubric(
        Long classId,
        List<Criterion> criteria,
        @Nullable Instant lockedAt) {

    public Rubric {
        Objects.requireNonNull(classId, "classId");
        criteria = List.copyOf(criteria);
    }
}
