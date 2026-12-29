package vn.edu.ptit.courseproject.registration.contracts.dto;

import java.util.List;
import java.util.Map;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record ProjectSummary(
        Map<ProjectStatus, Long> countsByStatus,
        long pendingCount,
        long overdueCount,
        List<String> warnings) {

    public ProjectSummary {
        countsByStatus = Map.copyOf(countsByStatus);
        warnings = List.copyOf(warnings);
    }
}
