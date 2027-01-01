package vn.edu.ptit.courseproject.academic.audit;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.TimeZone;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import vn.edu.ptit.courseproject.academic.audit.application.SystemAuditContext;
import vn.edu.ptit.courseproject.academic.contracts.command.AuditLogWriter;
import vn.edu.ptit.courseproject.academic.contracts.dto.AuditEvent;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.support.containers.PostgresTestContainer;
import vn.edu.ptit.courseproject.support.security.TestSessions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(classes = vn.edu.ptit.courseproject.academic.AcademicTestContext.class,
        properties = {"DEMO_SEED=false", "academic.registration-opener.enabled=false"})
@ActiveProfiles({"test", "academic-isolated"})
@Testcontainers
class AuditLogWriterIntegrationTest {
    @Container
    static final PostgreSQLContainer POSTGRES = PostgresTestContainer.create();

    private static final TimeZone ORIGINAL_ZONE = TimeZone.getDefault();

    @Autowired
    AuditLogWriter auditLogWriter;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    TransactionTemplate transactions;

    Long actorId;

    @BeforeAll
    static void useCanonicalZone() {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
    }

    @AfterAll
    static void restoreZone() {
        TimeZone.setDefault(ORIGINAL_ZONE);
    }

    @DynamicPropertySource
    static void connection(DynamicPropertyRegistry properties) {
        properties.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        properties.add("spring.datasource.username", POSTGRES::getUsername);
        properties.add("spring.datasource.password", POSTGRES::getPassword);
        properties.add("spring.datasource.hikari.connection-init-sql", () -> "SET TIME ZONE 'Asia/Ho_Chi_Minh'");
        properties.add("spring.flyway.url", POSTGRES::getJdbcUrl);
        properties.add("spring.flyway.user", POSTGRES::getUsername);
        properties.add("spring.flyway.password", POSTGRES::getPassword);
    }

    @BeforeEach
    void setup() {
        SecurityContextHolder.clearContext();
        jdbc.execute("TRUNCATE TABLE audit_logs, semesters, student_profiles, accounts, users RESTART IDENTITY CASCADE");
        OffsetDateTime now = OffsetDateTime.of(2026, 12, 29, 3, 0, 0, 0, ZoneOffset.UTC);
        actorId = jdbc.queryForObject(
                """
                INSERT INTO users(email, full_name, user_type, created_at, updated_at)
                VALUES ('audit.admin@example.invalid', 'Quản trị viên', 'ADMIN', ?, ?)
                RETURNING id
                """,
                Long.class,
                now,
                now);
    }

    @AfterEach
    void cleanupContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void recordsActorTimestampAndJsonDetailsFromServerContext() {
        SecurityContextHolder.setContext(TestSessions.forUser(actorId));

        auditLogWriter.record(new AuditEvent(
                "UPDATE_STATUS",
                "COURSE_CLASS",
                42L,
                "PREPARING",
                "ACTIVE",
                "Đủ điều kiện mở lớp",
                "{\"minMembers\":2,\"maxMembers\":3}"));

        Map<String, Object> row = jdbc.queryForMap("SELECT * FROM audit_logs");
        assertThat(row.get("actor_id")).isEqualTo(actorId);
        assertThat(row.get("action")).isEqualTo("UPDATE_STATUS");
        assertThat(row.get("entity_type")).isEqualTo("COURSE_CLASS");
        assertThat(row.get("entity_id")).isEqualTo(42L);
        assertThat(row.get("from_status")).isEqualTo("PREPARING");
        assertThat(row.get("to_status")).isEqualTo("ACTIVE");
        assertThat(row.get("reason")).isEqualTo("Đủ điều kiện mở lớp");
        assertThat(row.get("occurred_at")).isNotNull();
        assertThat(row.get("created_at")).isEqualTo(row.get("occurred_at"));
        assertThat(jdbc.queryForObject("SELECT details->>'minMembers' FROM audit_logs", String.class))
                .isEqualTo("2");
    }

    @Test
    void rejectsNullActorWithoutSystemContextAndAllowsInsideSystemAuditContext() {
        SecurityContextHolder.clearContext();

        assertThatThrownBy(() -> auditLogWriter.record(new AuditEvent(
                "REGISTRATION_OPENED",
                "COURSE_CLASS",
                7L,
                null,
                "ACTIVE",
                null,
                null)))
                .isInstanceOf(ContractException.class)
                .extracting(ex -> ((ContractException) ex).code())
                .isEqualTo(ErrorCode.ACCESS_DENIED);

        SystemAuditContext.runAsSystem("SYSTEM_REGISTRATION_OPENING", () ->
                auditLogWriter.record(new AuditEvent(
                        "REGISTRATION_OPENED",
                        "COURSE_CLASS",
                        7L,
                        null,
                        "ACTIVE",
                        null,
                        null)));

        Map<String, Object> row = jdbc.queryForMap("SELECT actor_id, action, details->>'systemContext' AS ctx FROM audit_logs");
        assertThat(row.get("actor_id")).isNull();
        assertThat(row.get("action")).isEqualTo("REGISTRATION_OPENED");
        assertThat(row.get("ctx")).isEqualTo("SYSTEM_REGISTRATION_OPENING");
    }

    @Test
    void rollsBackBusinessTransactionWhenAuditWriteFails() {
        SecurityContextHolder.setContext(TestSessions.forUser(actorId));
        OffsetDateTime now = OffsetDateTime.of(2026, 12, 29, 3, 0, 0, 0, ZoneOffset.UTC);

        assertThatThrownBy(() -> transactions.executeWithoutResult(status -> {
            jdbc.update(
                    """
                    INSERT INTO semesters(code, name, starts_on, ends_on, created_at, updated_at)
                    VALUES ('HK-RB', 'Học kỳ rollback', DATE '2026-01-01', DATE '2026-06-01', ?, ?)
                    """,
                    now,
                    now);
            // Invalid JSON triggers PostgreSQL jsonb cast failure inside the same transaction
            auditLogWriter.record(new AuditEvent(
                    "CREATE",
                    "SEMESTER",
                    1L,
                    null,
                    null,
                    null,
                    "{invalid-json"));
        })).isInstanceOf(DataAccessException.class);

        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM semesters", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM audit_logs", Integer.class)).isZero();
    }

    @Test
    void rejectsBlankOrOversizedFields() {
        SecurityContextHolder.setContext(TestSessions.forUser(actorId));

        assertThatThrownBy(() -> auditLogWriter.record(new AuditEvent("   ", "ACCOUNT", 1L, null, null, null, null)))
                .isInstanceOf(ContractException.class)
                .extracting(ex -> ((ContractException) ex).code())
                .isEqualTo(ErrorCode.VALIDATION_FAILED);

        assertThatThrownBy(() -> auditLogWriter.record(new AuditEvent("A".repeat(51), "ACCOUNT", 1L, null, null, null, null)))
                .isInstanceOf(ContractException.class)
                .extracting(ex -> ((ContractException) ex).code())
                .isEqualTo(ErrorCode.VALIDATION_FAILED);

        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM audit_logs", Integer.class)).isZero();
    }
}
