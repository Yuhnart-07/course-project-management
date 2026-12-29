package vn.edu.ptit.courseproject.academic.contracts.dto;

import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record ClassPlan(
        Long classId,
        @Nullable Instant planStartsAt,
        @Nullable Instant planEndsAt,
        @Nullable Instant reviewDueAt) {

    public ClassPlan {
        Objects.requireNonNull(classId, "classId");
    }
}
