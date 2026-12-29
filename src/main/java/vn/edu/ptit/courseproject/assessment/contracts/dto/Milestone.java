package vn.edu.ptit.courseproject.assessment.contracts.dto;

import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record Milestone(
        Long milestoneId,
        MilestoneType type,
        Instant opensAt,
        Instant dueAt,
        Instant closesAt) {

    public Milestone {
        Objects.requireNonNull(milestoneId, "milestoneId");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(opensAt, "opensAt");
        Objects.requireNonNull(dueAt, "dueAt");
        Objects.requireNonNull(closesAt, "closesAt");
    }
}
