package vn.edu.ptit.courseproject.assessment.contracts.dto;

import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

/** changes chứa thay đổi lịch theo hồ sơ và mốc để đối chiếu với kế hoạch lớp. */
@NullMarked
public record ProposedPlan(
        @Nullable Instant planStartsAt,
        @Nullable Instant planEndsAt,
        @Nullable Instant registrationOpensAt,
        @Nullable Instant registrationDueAt,
        @Nullable Instant resubmissionDueAt,
        @Nullable Instant reviewDueAt,
        List<ScheduleChange> changes) {

    public ProposedPlan {
        changes = List.copyOf(changes);
    }
}
