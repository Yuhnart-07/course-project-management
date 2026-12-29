package vn.edu.ptit.courseproject.assessment.contracts.dto;

import java.time.Instant;
import java.util.Objects;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

/** projectId để trống cho lịch chung của lớp, có giá trị cho lịch riêng của hồ sơ. */
@NullMarked
public record ScheduleChange(@Nullable Long projectId, Long milestoneId, Instant opensAt,
                             Instant dueAt, Instant closesAt) {
    public ScheduleChange {
        Objects.requireNonNull(milestoneId, "milestoneId");
        Objects.requireNonNull(opensAt, "opensAt");
        Objects.requireNonNull(dueAt, "dueAt");
        Objects.requireNonNull(closesAt, "closesAt");
    }
}
