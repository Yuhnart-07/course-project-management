package vn.edu.ptit.courseproject.integration;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.*;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.transaction.support.*;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;

import vn.edu.ptit.courseproject.assessment.submission.infrastructure.storage.*;
import vn.edu.ptit.courseproject.shared.exception.*;
import vn.edu.ptit.courseproject.shared.time.ServerTime;
import vn.edu.ptit.courseproject.support.SubmissionFiles;
import vn.edu.ptit.courseproject.support.containers.PostgresTestContainer;

import static org.assertj.core.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Testcontainers
class StorageTransactionTest {
    @Container static final PostgreSQLContainer postgres = PostgresTestContainer.create();
    static final TimeZone ORIGINAL = TimeZone.getDefault();
    static DriverManagerDataSource source;
    static JdbcTemplate jdbc;
    @TempDir Path root;
    LocalSubmissionStorage store;
    TransactionTemplate tx;

    @BeforeAll
    static void migrate() {
        TimeZone.setDefault(TimeZone.getTimeZone(ServerTime.DISPLAY_ZONE));
        source = new DriverManagerDataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        jdbc = new JdbcTemplate(source);
        assertThat(Flyway.configure().dataSource(source).load().migrate().migrationsExecuted).isEqualTo(16);
    }

    @AfterAll
    static void restore() {
        TimeZone.setDefault(ORIGINAL);
    }

    @BeforeEach
    void prepare() {
        jdbc.execute("truncate users, courses, semesters cascade");
        new ResourceDatabasePopulator(new ClassPathResource("schema/constraints.sql")).execute(source);
        store = new LocalSubmissionStorage(root);
        tx = new TransactionTemplate(new DataSourceTransactionManager(source));
    }

    SubmissionPublication publication() {
        return new SubmissionPublication(new LocalSubmissionStorage(root), jdbc, tx.getTransactionManager());
    }

    enum Failure { NONE, SQL, LOST_COMMIT, LOST_ROLLBACK, STOP, IN_PROGRESS }
    final List<TransactionSynchronization> delayed = new ArrayList<>();
    volatile boolean allowed = true;
    volatile String lastKey;

    void checkAccess() {
        if (!allowed) throw new ContractException(ErrorCode.ACCESS_DENIED);
    }

    // Isolated service probe. All business fields except the file are constant for these requests.
    String submit(int marker, int expected, Failure failure) throws Exception {
        checkAccess();
        byte[] bytes = SubmissionFiles.zip(500, marker);
        String hash = HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(bytes));
        var request = new SubmissionPublication.Request(1, "SUBMIT", "retry-key", hash);
        String previous = replay(hash);
        if (previous != null) return previous;
        try (var staged = store.stage(new ByteArrayInputStream(bytes), "a.zip")) {
            assertThat(staged.metadata().checksumSha256()).isEqualTo(hash);
            var publisher = new SubmissionPublication(store, jdbc, tx.getTransactionManager());
            return tx.execute(status -> {
                jdbc.queryForObject("select id from projects where id=1 for update", Long.class);
                checkAccess();
                String duplicate = replay(hash);
                if (duplicate != null) return duplicate;
                int version = jdbc.queryForObject("select max(version_no) from submissions where project_id=1", Integer.class);
                if (version != expected) throw new ContractException(ErrorCode.VERSION_CONFLICT);
                var file = publisher.promote(staged, request);
                lastKey = file.storageKey();
                if (failure == Failure.IN_PROGRESS) {
                    assertThat(publication().recover(lastKey)).isEqualTo(SubmissionPublication.Result.PENDING);
                    assertThat(root.resolve("submissions").resolve(lastKey)).exists();
                }
                if (failure == Failure.STOP || failure == Failure.LOST_COMMIT || failure == Failure.LOST_ROLLBACK) {
                    delayed.addAll(TransactionSynchronizationManager.getSynchronizations());
                    TransactionSynchronizationManager.clearSynchronization();
                    TransactionSynchronizationManager.initSynchronization();
                }
                if (failure == Failure.STOP) {
                    status.setRollbackOnly();
                    return null;
                }
                jdbc.update("""
                        insert into submissions
                        select 3,project_id,milestone_id,version_no+1,submitted_by,submitted_at,is_late,description,
                               repository_url,?,?,?,?,?,effective_opens_at,effective_due_at,effective_closes_at,now()
                        from submissions where id=1
                        """, file.originalFilename(), file.storageKey(), file.mediaType(), file.sizeBytes(), file.checksumSha256());
                jdbc.update("""
                        insert into request_deduplications(actor_id,operation,idempotency_key,request_hash,resource_id,created_at)
                        values (1,'SUBMIT','retry-key',?,3,now())
                        """, hash);
                if (failure == Failure.SQL) jdbc.execute("select 1/0");
                if (failure == Failure.LOST_ROLLBACK) status.setRollbackOnly();
                return failure == Failure.LOST_ROLLBACK || failure == Failure.LOST_COMMIT ? null : file.storageKey();
            });
        }
    }

    String replay(String hash) {
        var results = jdbc.queryForList("""
                select request_hash,storage_key from request_deduplications d join submissions s on s.id=d.resource_id
                where actor_id=1 and operation='SUBMIT' and idempotency_key='retry-key'
                """);
        if (results.isEmpty()) return null;
        if (!hash.equals(results.get(0).get("request_hash"))) {
            throw new ContractException(ErrorCode.DUPLICATE_REQUEST_CONFLICT);
        }
        return (String) results.get(0).get("storage_key");
    }

    void assertState(int added) throws Exception {
        assertThat(jdbc.queryForObject("select count(*) from submissions", Integer.class)).isEqualTo(2 + added);
        assertThat(jdbc.queryForObject("select count(*) from request_deduplications", Integer.class)).isEqualTo(added);
        assertThat(jdbc.queryForObject("select storage_key from submissions where id=1", String.class)).isEqualTo("key-1");
        assertThat(root.resolve("temporary")).isEmptyDirectory();
        try (var files = Files.list(root.resolve("submissions"))) {
            assertThat(files.count()).isEqualTo(added);
        }
        if (added == 1) {
            try (var stream = store.open(lastKey)) {
                assertThat(stream.readAllBytes()).isEqualTo(SubmissionFiles.zip(500, 1));
            }
        }
    }

    @Test
    void rollbackAfterPublication() throws Exception {
        assertThrows(org.springframework.dao.DataAccessException.class, () -> submit(1,1,Failure.SQL));
        assertState(0);
    }

    @Test
    void staleReplayChecksPermissionAndActualBytesFirst() throws Exception {
        assertThat(assertThrows(ContractException.class, () -> submit(1,0,Failure.NONE)).code())
                .isEqualTo(ErrorCode.VERSION_CONFLICT);
        String key = submit(1,1,Failure.NONE);
        assertThat(submit(1,1,Failure.NONE)).isEqualTo(key);
        assertThat(assertThrows(ContractException.class, () -> submit(2,1,Failure.NONE)).code())
                .isEqualTo(ErrorCode.DUPLICATE_REQUEST_CONFLICT);
        allowed = false;
        assertThat(assertThrows(ContractException.class, () -> submit(1,1,Failure.NONE)).code())
                .isEqualTo(ErrorCode.ACCESS_DENIED);
        assertState(1);
    }

    @Test
    void simultaneousRetryPublishesOnce() throws Exception {
        var pool = Executors.newFixedThreadPool(2);
        var start = new CyclicBarrier(2);
        try {
            Callable<String> attempt = () -> {
                start.await(10, TimeUnit.SECONDS);
                return submit(1,1,Failure.NONE);
            };
            var first = pool.submit(attempt);
            var second = pool.submit(attempt);
            assertThat(first.get(20,TimeUnit.SECONDS)).isEqualTo(second.get(20,TimeUnit.SECONDS));
            assertState(1);
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void restartWithoutCallbackAndUnavailableDatabase() throws Exception {
        assertThat(submit(1,1,Failure.STOP)).isNull();
        var disconnected = new DriverManagerDataSource("jdbc:postgresql://127.0.0.1:1/unused");
        var unavailable = new SubmissionPublication(store, new JdbcTemplate(disconnected),
                new DataSourceTransactionManager(disconnected));
        assertThat(unavailable.recover(lastKey)).isEqualTo(SubmissionPublication.Result.PENDING);
        assertThat(root.resolve("submissions").resolve(lastKey)).exists();
        assertThat(publication().recover(lastKey)).isEqualTo(SubmissionPublication.Result.REMOVED);
        assertState(0);
    }

    @Test
    void noDeletionWhileWriterActive() throws Exception {
        submit(1,1,Failure.IN_PROGRESS);
        assertState(1);
    }

    @Test
    void unknownCommitWithReference() throws Exception {
        assertThat(submit(1,1,Failure.LOST_COMMIT)).isNull();
        assertThat(delayed).isNotEmpty();
        delayed.forEach(callback -> callback.afterCompletion(TransactionSynchronization.STATUS_UNKNOWN));
        assertState(1);
    }

    @Test
    void unknownRollbackWithoutReference() throws Exception {
        assertThat(submit(1,1,Failure.LOST_ROLLBACK)).isNull();
        delayed.forEach(callback -> callback.afterCompletion(TransactionSynchronization.STATUS_UNKNOWN));
        assertState(0);
    }

    @Test
    void neverRemovesADifferentFileEvenIfBytesMatch() throws Exception {
        submit(1,1,Failure.STOP);
        Path destination = root.resolve("submissions").resolve(lastKey);
        Files.delete(destination);
        Files.write(destination, SubmissionFiles.zip(500, 1));
        assertThat(publication().recover(lastKey)).isEqualTo(SubmissionPublication.Result.PENDING);
        assertThat(destination).exists();
    }

    @Test
    void committedAfterRestartChecksTheRequestAndPreservesMismatchedEvidence() throws Exception {
        submit(1,1,Failure.LOST_COMMIT);
        jdbc.update("update request_deduplications set idempotency_key='other'");
        assertThat(publication().recover(lastKey)).isEqualTo(SubmissionPublication.Result.PENDING);
        assertThat(root.resolve("submissions").resolve(lastKey)).exists();
        jdbc.update("update request_deduplications set idempotency_key='retry-key'");
        assertThat(publication().recover(lastKey)).isEqualTo(SubmissionPublication.Result.REFERENCED);
        assertState(1);
    }

    @Test
    void foreignReferenceBlocksCleanup() throws Exception {
        submit(1,1,Failure.STOP);
        jdbc.update("update submissions set storage_key=? where id=2", lastKey);
        assertThat(publication().recover(lastKey)).isEqualTo(SubmissionPublication.Result.PENDING);
        assertThat(root.resolve("submissions").resolve(lastKey)).exists();
    }
}
