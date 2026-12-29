package vn.edu.ptit.courseproject.assessment.contracts.dto;

import java.util.Map;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record GradingSummary(
        Map<GradeSheetStatus, Long> countsByStatus,
        long waitingForGrading,
        long waitingForPublication) {

    public GradingSummary {
        countsByStatus = Map.copyOf(countsByStatus);
    }
}
