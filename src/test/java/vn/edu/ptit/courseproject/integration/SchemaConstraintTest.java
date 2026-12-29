package vn.edu.ptit.courseproject.integration;

import java.sql.SQLException;
import java.util.TimeZone;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.postgresql.util.PSQLException;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import vn.edu.ptit.courseproject.shared.time.ServerTime;
import vn.edu.ptit.courseproject.support.containers.PostgresTestContainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Testcontainers
class SchemaConstraintTest {
    @Container
    static final PostgreSQLContainer postgres = PostgresTestContainer.create();
    private static final TimeZone ORIGINAL = TimeZone.getDefault();
    private static DriverManagerDataSource source;
    private static JdbcTemplate jdbc;

    @BeforeAll
    static void migrate() {
        TimeZone.setDefault(TimeZone.getTimeZone(ServerTime.DISPLAY_ZONE));
        source = new DriverManagerDataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        jdbc = new JdbcTemplate(source);
        var result = Flyway.configure().dataSource(source).load().migrate();
        assertThat(result.migrationsExecuted).isEqualTo(16);
    }

    @AfterAll
    static void restoreZone() {
        TimeZone.setDefault(ORIGINAL);
    }

    @BeforeEach
    void resetContainerData() {
        jdbc.execute("truncate users, courses, semesters cascade");
        new ResourceDatabasePopulator(new ClassPathResource("schema/constraints.sql")).execute(source);
    }

    private void rejected(String state, String sql) throws SQLException {
        try (var connection = source.getConnection(); var statement = connection.createStatement()) {
            var error = assertThrows(SQLException.class, () -> statement.execute(sql));
            assertThat(error.getSQLState()).as(sql).isEqualTo(state);
        }
    }

    @Test
    void rejectsCrossClassAndUnrelatedDecision() throws SQLException {
        rejected("23503", "insert into group_members values (20,1,2,2,now(),null,now(),now())");
        rejected("23503", "insert into group_members values (20,2,1,2,now(),null,now(),now())");
        rejected("23503", "update review_decisions set previous_decision_id=2 where id=1");
        rejected("23514", "update review_decisions set previous_decision_id=id where id=1");
        rejected("23001", "delete from semesters where id=1");
        rejected("23505", "update course_classes set code='C2' where id=1");
        rejected("23502", "update users set email=null where id=1");
        rejected("22001", "update semesters set code=repeat('x',31)");
        rejected("23514", "update semesters set starts_on=ends_on");
        rejected("23514", "update course_classes set status='ACTIVE'");
        rejected("23514", "update review_decisions set decision='REJECTED'");
    }

    @Test
    void submissionIncludesClosingInstantButGradingMustWait() throws SQLException {
        assertThat(jdbc.update("update submissions set submitted_at=effective_closes_at")).isEqualTo(2);
        rejected("23514", "update submissions set submitted_at=effective_closes_at+interval '1 microsecond'");
        rejected("23514", "update submissions set submitted_at=effective_due_at");
        jdbc.update("update submissions set submitted_at=effective_due_at,is_late=false");
        rejected("23514", "update submissions set size_bytes=20971521");
        rejected("23514", "update submissions set size_bytes=0");
        rejected("23514", "update submissions set media_type='text/plain'");
        rejected("23514", "update grade_sheets set grading_started_at=final_effective_closes_at");
    }

    @Test
    void confinesFinalizationsAndPreservesReturnedSnapshot() throws SQLException {
        rejected("23503", "update grade_sheets set final_submission_id=2 where id=1");
        rejected("23503", "update grade_sheets set grading_assignment_id=2 where id=1");
        String finalizeSheet = "update grade_sheets set status='FINALIZED', finalized_at=now(), current_finalization_id=";
        rejected("23503", finalizeSheet + "2 where id=1");
        jdbc.update(finalizeSheet + "1 where id=1");
        rejected("23514", "update grade_sheets set status='PUBLISHED', published_by=3, published_at=now(), "
                + "published_finalization_id=2 where id=1");
        jdbc.update("insert into rubric_criteria values (1,1,'PRODUCT','Product',50,now(),now())");
        jdbc.update("insert into grade_finalization_items values (1,1,1,8.50,50,3,now())");
        rejected("23514", "update grade_finalization_items set score=10.01");
        rejected("23514", "insert into grade_returns values (1,3,now(),'   ',now())");
        new org.springframework.transaction.support.TransactionTemplate(
                new org.springframework.jdbc.datasource.DataSourceTransactionManager(source)).executeWithoutResult(tx -> {
            jdbc.update("insert into grade_returns values (1,3,now(),'Review',now())");
            jdbc.update("update grade_sheets set status='DRAFT',current_finalization_id=null,finalized_at=null where id=1");
        });
        assertThat(jdbc.queryForObject("select score from grade_finalization_items join grade_returns using(finalization_id)",
                java.math.BigDecimal.class)).isEqualByComparingTo("8.50");
        rejected("23001", "delete from grade_finalizations where id=1");
    }

    @Test
    void differentClassesCanHaveTheSameOpenException() throws Exception {
        String insert = "insert into business_exceptions(class_id,exception_type,reason,recorded_at,created_at,updated_at)"
                + " values (?,'REGISTRATION_NOT_OPENED','Test',now(),now(),now())";
        jdbc.update(insert, 1);
        jdbc.update(insert, 2);
        rejected("23505", insert.replace("?", "1"));
        assertThat(jdbc.queryForList("select class_id from business_exceptions order by class_id", Long.class))
                .containsExactly(1L, 2L);
    }

    @Test
    void rollingBackARejectedPublicationRestoresTheDraft() throws SQLException {
        try (var connection = source.getConnection(); var statement = connection.createStatement()) {
            connection.setAutoCommit(false);
            statement.executeUpdate("update grade_sheets set status='FINALIZED', finalized_at=now(), "
                    + "current_finalization_id=1 where id=1");
            var error = assertThrows(SQLException.class, () -> statement.executeUpdate(
                    "update grade_sheets set status='PUBLISHED', published_by=3, published_at=now(), "
                    + "published_finalization_id=2 where id=1"));
            assertThat(error.getSQLState()).isEqualTo("23514");
            connection.rollback();
        }
        assertThat(jdbc.queryForObject("select count(*) from grade_sheets where id=1 and status='DRAFT' "
                + "and current_finalization_id is null and published_at is null", Integer.class)).isOne();
    }

    record Slot(String table, String insert, String release, String predicate) {
        String constraint() {
            return "uq_" + table + "_active";
        }
    }

    static Stream<Slot> slots() {
        return Stream.of(
            new Slot("coordinator_assignments",
                "insert into coordinator_assignments values (?,1,3,4,now(),null,now(),now())",
                "ended_at=now()", "ended_at is null"),
            new Slot("group_members",
                "insert into group_members values (?,1,1,1,now(),null,now(),now())",
                "ended_at=now()", "ended_at is null"),
            new Slot("group_invitations",
                "insert into group_invitations values (?,1,2,1,'PENDING',null,now(),now())",
                "status='EXPIRED'", "status='PENDING'"),
            new Slot("supervisor_assignments",
                "insert into supervisor_assignments values (?,1,3,4,now(),null,null,now(),now())",
                "ended_at=now()", "ended_at is null"),
            new Slot("milestones",
                "insert into milestones values (?,1,'Final','FINAL',now(),now(),now(),now(),now())",
                "type='PROGRESS'", "type='FINAL'"),
            new Slot("business_exceptions",
                "insert into business_exceptions(id,class_id,exception_type,reason,recorded_at,created_at,updated_at) "
                + "values (?,1,'REGISTRATION_NOT_OPENED','Test',now(),now(),now())",
                "resolved_at=now(),resolution_note='Done'", "resolved_at is null"));
    }

    @ParameterizedTest
    @MethodSource("slots")
    void uniqueOnlyWhileActive(Slot slot) throws Exception {
        jdbc.update(slot.insert(), 10);
        rejected("23505", slot.insert().replace("?", "11"));
        jdbc.update("update " + slot.table() + " set " + slot.release() + " where id=10");
        jdbc.update(slot.insert(), 11);
        jdbc.update("update " + slot.table() + " set " + slot.release() + " where id=11");
        assertThat(jdbc.update(slot.insert(), 12)).isOne();
    }

    @ParameterizedTest
    @MethodSource("slots")
    void concurrentCommitKeepsFirstWriter(Slot slot) throws Exception {
        compete(slot, true);
    }

    @ParameterizedTest
    @MethodSource("slots")
    void concurrentRollbackLetsWaitingWriterProceed(Slot slot) throws Exception {
        compete(slot, false);
    }

    private void compete(Slot slot, boolean commit) throws Exception {
        var executor = Executors.newSingleThreadExecutor();
        try (var first = source.getConnection(); var second = source.getConnection()) {
            first.setAutoCommit(false);
            int pid = second.unwrap(org.postgresql.PGConnection.class).getBackendPID();
            try (var writer = first.prepareStatement(slot.insert()); var waiting = second.prepareStatement(slot.insert())) {
                writer.setInt(1, 10);
                writer.executeUpdate();
                waiting.setInt(1, 11);
                waiting.setQueryTimeout(12);
                var result = executor.submit(() -> {
                    try {
                        waiting.executeUpdate();
                        return null;
                    } catch (PSQLException conflict) {
                        return conflict;
                    }
                });
                // Observe a real lock wait before choosing which transaction completes.
                long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(6);
                try (var query = first.prepareStatement("select pg_backend_pid() = any(pg_blocking_pids(?))")) {
                    query.setInt(1, pid);
                    while (true) {
                        try (var rows = query.executeQuery()) {
                            rows.next();
                            if (rows.getBoolean(1)) break;
                        }
                        assertThat(result.isDone()).as("second writer must wait").isFalse();
                        assertThat(System.nanoTime()).isLessThan(deadline);
                        Thread.sleep(20);
                    }
                } finally {
                    if (commit) first.commit();
                    else first.rollback();
                }
                var error = result.get(5, TimeUnit.SECONDS);
                if (commit) {
                    org.junit.jupiter.api.Assertions.assertNotNull(error);
                    assertThat(error.getSQLState()).isEqualTo("23505");
                    assertThat(error.getServerErrorMessage().getConstraint()).isEqualTo(slot.constraint());
                } else {
                    org.junit.jupiter.api.Assertions.assertNull(error);
                }
            }
        } finally {
            executor.shutdownNow();
        }
        assertThat(jdbc.queryForList("select id from " + slot.table() + " where " + slot.predicate(), Long.class))
                .containsExactly(commit ? 10L : 11L);
    }
}
