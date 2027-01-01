package vn.edu.ptit.courseproject.academic.audit.application;

import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.audit.domain.AuditLogEntry;
import vn.edu.ptit.courseproject.academic.audit.domain.AuditLogRepository;
import vn.edu.ptit.courseproject.academic.contracts.command.AuditLogWriter;
import vn.edu.ptit.courseproject.academic.contracts.dto.AuditEvent;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

@NullMarked
@Service
@Conditional(AcademicDatabaseCondition.class)
public class DatabaseAuditLogWriter implements AuditLogWriter {
    private static final tools.jackson.databind.json.JsonMapper JSON =
            tools.jackson.databind.json.JsonMapper.builder()
                    .enable(tools.jackson.databind.DeserializationFeature.FAIL_ON_TRAILING_TOKENS).build();
    private static final int MAX_ACTION_LENGTH = 50;
    private static final int MAX_ENTITY_TYPE_LENGTH = 50;
    private static final int MAX_STATUS_LENGTH = 30;

    private final AuditLogRepository repository;
    private final CurrentUser currentUser;
    private final ServerTime serverTime;

    public DatabaseAuditLogWriter(
            AuditLogRepository repository,
            CurrentUser currentUser,
            ServerTime serverTime) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.currentUser = Objects.requireNonNull(currentUser, "currentUser");
        this.serverTime = Objects.requireNonNull(serverTime, "serverTime");
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public void record(AuditEvent event) {
        Objects.requireNonNull(event, "event");
        String action = normalizeRequired(event.action(), MAX_ACTION_LENGTH);
        String entityType = normalizeRequired(event.entityType(), MAX_ENTITY_TYPE_LENGTH);
        String fromStatus = normalizeOptional(event.fromStatus(), MAX_STATUS_LENGTH);
        String toStatus = normalizeOptional(event.toStatus(), MAX_STATUS_LENGTH);
        String reason = normalizeText(event.reason());
        String details = normalizeText(event.details());

        Long actorId = currentUser.userId().orElse(null);
        if (actorId == null) {
            String systemContext = SystemAuditContext.current()
                    .orElseThrow(() -> new ContractException(ErrorCode.ACCESS_DENIED));
            var data = JSON.createObjectNode();
            if (details != null) {
                var value = JSON.readTree(details);
                if (value instanceof tools.jackson.databind.node.ObjectNode object) {
                    data = object;
                } else {
                    data.set("details", value);
                }
            }
            data.put("systemContext", systemContext);
            details = JSON.writeValueAsString(data);
        }
        Instant now = serverTime.now();

        repository.insert(new AuditLogEntry(
                actorId,
                action,
                entityType,
                event.entityId(),
                fromStatus,
                toStatus,
                reason,
                now,
                details,
                now));
    }

    private static String normalizeRequired(String value, int maxLength) {
        String trimmed = value.trim();
        if (trimmed.isEmpty() || trimmed.length() > maxLength) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        return trimmed;
    }

    private static @Nullable String normalizeOptional(@Nullable String value, int maxLength) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.length() > maxLength) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        return trimmed;
    }

    private static @Nullable String normalizeText(@Nullable String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
