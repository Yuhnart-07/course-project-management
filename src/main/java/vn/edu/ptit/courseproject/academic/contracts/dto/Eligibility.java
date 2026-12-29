package vn.edu.ptit.courseproject.academic.contracts.dto;

import java.util.Objects;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record Eligibility(
        boolean isActive,
        boolean enabled,
        Integer maxSupervisedGroups) {

    public Eligibility {
        Objects.requireNonNull(maxSupervisedGroups, "maxSupervisedGroups");
    }
}
