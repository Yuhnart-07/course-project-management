package vn.edu.ptit.courseproject.registration.contracts.dto;

import java.util.List;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record EnrollmentSummary(
        long inScopeCount,
        long lockedCount,
        long remainingCount,
        boolean feasible,
        List<String> warnings) {

    public EnrollmentSummary {
        warnings = List.copyOf(warnings);
    }
}
