package vn.edu.ptit.courseproject.assessment.contracts.dto;

import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record GradingStatus(
        Long projectId,
        @Nullable GradeSheetStatus status,
        @Nullable Instant gradingStartedAt,
        @Nullable Instant publishedAt) {

    public GradingStatus {
        Objects.requireNonNull(projectId, "projectId");
    }
}
