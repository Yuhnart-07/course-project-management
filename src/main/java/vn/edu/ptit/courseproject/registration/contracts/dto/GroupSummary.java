package vn.edu.ptit.courseproject.registration.contracts.dto;

import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record GroupSummary(
        Long groupId,
        Long classId,
        String name,
        Long leaderId,
        @Nullable Instant lockedAt,
        @Nullable Instant dissolvedAt) {

    public GroupSummary {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(classId, "classId");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(leaderId, "leaderId");
    }
}
