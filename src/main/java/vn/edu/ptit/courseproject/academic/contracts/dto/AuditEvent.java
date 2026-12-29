package vn.edu.ptit.courseproject.academic.contracts.dto;

import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

/** details là JSON tùy chọn. Academic xác định chủ thể và thời điểm từ máy chủ. */
@NullMarked
public record AuditEvent(
        String action,
        String entityType,
        Long entityId,
        @Nullable String fromStatus,
        @Nullable String toStatus,
        @Nullable String reason,
        @Nullable String details) {

    public AuditEvent {
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(entityType, "entityType");
        Objects.requireNonNull(entityId, "entityId");
    }
}
