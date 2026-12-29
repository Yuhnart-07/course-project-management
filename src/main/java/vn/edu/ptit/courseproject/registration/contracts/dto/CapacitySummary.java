package vn.edu.ptit.courseproject.registration.contracts.dto;

import java.util.List;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record CapacitySummary(
        long minGroups,
        long maxGroups,
        long availableSlots,
        long waitingGroups,
        List<String> warnings) {

    public CapacitySummary {
        warnings = List.copyOf(warnings);
    }
}
