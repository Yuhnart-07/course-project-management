package vn.edu.ptit.courseproject.assessment.contracts.dto;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record MilestoneCounts(
        long submittedCount,
        long missingCount,
        long lateCount) {
}
