package vn.edu.ptit.courseproject.academic.audit.domain;

import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record AuditLogEntry(
        @Nullable Long actorId,
        String action,
        String entityType,
        Long entityId,
        @Nullable String fromStatus,
        @Nullable String toStatus,
        @Nullable String reason,
        Instant occurredAt,
        @Nullable String details,
        Instant createdAt) {

    public AuditLogEntry {
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(entityType, "entityType");
        Objects.requireNonNull(entityId, "entityId");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(createdAt, "createdAt");
    }
}
