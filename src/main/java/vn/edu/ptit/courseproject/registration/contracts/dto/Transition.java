package vn.edu.ptit.courseproject.registration.contracts.dto;

import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record Transition(
        Long projectId,
        ProjectStatus fromStatus,
        ProjectStatus toStatus,
        Integer version,
        @Nullable Long endedAssignmentId) {

    public Transition {
        Objects.requireNonNull(projectId, "projectId");
        Objects.requireNonNull(fromStatus, "fromStatus");
        Objects.requireNonNull(toStatus, "toStatus");
        Objects.requireNonNull(version, "version");
    }
}
