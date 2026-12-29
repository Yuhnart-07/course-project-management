package vn.edu.ptit.courseproject.assessment.contracts.dto;

import java.util.List;
import java.util.Set;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record ScheduleCheck(
        boolean valid,
        Set<Long> affectedMilestoneIds,
        Set<Long> affectedProjectIds,
        List<String> blockers) {

    public ScheduleCheck {
        affectedMilestoneIds = Set.copyOf(affectedMilestoneIds);
        affectedProjectIds = Set.copyOf(affectedProjectIds);
        blockers = List.copyOf(blockers);
    }
}
