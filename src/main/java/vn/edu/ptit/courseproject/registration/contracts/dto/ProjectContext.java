package vn.edu.ptit.courseproject.registration.contracts.dto;

import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record ProjectContext(
        Long projectId,
        Long classId,
        Long groupId,
        @Nullable Long topicId,
        ProjectStatus status,
        Integer version,
        @Nullable Long currentAssignmentId,
        @Nullable Long supervisorId) {

    public ProjectContext {
        Objects.requireNonNull(projectId, "projectId");
        Objects.requireNonNull(classId, "classId");
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(version, "version");
    }
}
