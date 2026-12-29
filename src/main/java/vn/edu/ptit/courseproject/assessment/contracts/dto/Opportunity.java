package vn.edu.ptit.courseproject.assessment.contracts.dto;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;

/** Các căn cứ thời gian thuộc phạm vi người xem, đối chiếu cùng lịch hiệu lực. */
@NullMarked
public record Opportunity(
        Instant accessFrom,
        List<EffectiveSchedule> schedules,
        List<String> evidence,
        boolean unresolved) {

    public Opportunity {
        Objects.requireNonNull(accessFrom, "accessFrom");
        schedules = List.copyOf(schedules);
        evidence = List.copyOf(evidence);
    }
}
