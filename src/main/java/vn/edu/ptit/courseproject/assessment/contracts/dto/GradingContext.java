package vn.edu.ptit.courseproject.assessment.contracts.dto;

import java.util.Objects;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record GradingContext(
        Long sheetId,
        Integer version,
        Long assignmentId,
        Long finalSubmissionId,
        GradeSheetStatus status,
        boolean reviewRequired) {

    public GradingContext {
        Objects.requireNonNull(sheetId, "sheetId");
        Objects.requireNonNull(version, "version");
        Objects.requireNonNull(assignmentId, "assignmentId");
        Objects.requireNonNull(finalSubmissionId, "finalSubmissionId");
        Objects.requireNonNull(status, "status");
    }
}
