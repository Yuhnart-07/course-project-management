package vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.jspecify.annotations.NullMarked;
import org.springframework.context.annotation.Conditional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.ptit.courseproject.academic.audit.domain.AuditLogEntry;
import vn.edu.ptit.courseproject.academic.audit.domain.AuditLogRepository;

@NullMarked
@Repository
@Conditional(AcademicDatabaseCondition.class)
public class JdbcAuditLogRepository implements AuditLogRepository {
    private static final String INSERT_SQL = """
            INSERT INTO audit_logs (
                actor_id,
                action,
                entity_type,
                entity_id,
                from_status,
                to_status,
                reason,
                occurred_at,
                details,
                created_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, CAST(? AS jsonb), ?)
            """;

    private final JdbcTemplate jdbc;

    public JdbcAuditLogRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void insert(AuditLogEntry entry) {
        OffsetDateTime occurredAt = OffsetDateTime.ofInstant(entry.occurredAt(), ZoneOffset.UTC);
        OffsetDateTime createdAt = OffsetDateTime.ofInstant(entry.createdAt(), ZoneOffset.UTC);
        jdbc.update(
                INSERT_SQL,
                entry.actorId(),
                entry.action(),
                entry.entityType(),
                entry.entityId(),
                entry.fromStatus(),
                entry.toStatus(),
                entry.reason(),
                occurredAt,
                entry.details(),
                createdAt);
    }
}
