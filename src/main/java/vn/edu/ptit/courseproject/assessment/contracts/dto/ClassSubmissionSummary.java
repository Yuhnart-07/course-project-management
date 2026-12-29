package vn.edu.ptit.courseproject.assessment.contracts.dto;

import java.util.Map;
import org.jspecify.annotations.NullMarked;

/** byMilestone dùng milestoneId làm khóa sau khi lọc phạm vi. */
@NullMarked
public record ClassSubmissionSummary(
        Map<Long, MilestoneCounts> byMilestone,
        long missingCount,
        long lateCount) {

    public ClassSubmissionSummary {
        byMilestone = Map.copyOf(byMilestone);
    }
}
