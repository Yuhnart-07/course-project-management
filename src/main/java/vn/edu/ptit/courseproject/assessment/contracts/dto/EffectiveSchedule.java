package vn.edu.ptit.courseproject.assessment.contracts.dto;

import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record EffectiveSchedule(
        Long projectId,
        Long milestoneId,
        MilestoneType milestoneType,
        Instant opensAt,
        Instant dueAt,
        Instant closesAt,
        boolean gradingLocked) {

    public EffectiveSchedule {
        Objects.requireNonNull(projectId, "projectId");
        Objects.requireNonNull(milestoneId, "milestoneId");
        Objects.requireNonNull(milestoneType, "milestoneType");
        Objects.requireNonNull(opensAt, "opensAt");
        Objects.requireNonNull(dueAt, "dueAt");
        Objects.requireNonNull(closesAt, "closesAt");
    }
}
