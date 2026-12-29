package vn.edu.ptit.courseproject.assessment.contracts.dto;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;

/** Khóa của hai bản đồ là milestoneId. classifications ghi isLate tại lần nộp tương ứng. */
@NullMarked
public record SubmissionSummary(
        Long projectId,
        List<EffectiveSchedule> milestones,
        Map<Long, Integer> latestVersions,
        Map<Long, Boolean> classifications) {

    public SubmissionSummary {
        Objects.requireNonNull(projectId, "projectId");
        milestones = List.copyOf(milestones);
        latestVersions = Map.copyOf(latestVersions);
        classifications = Map.copyOf(classifications);
    }
}
