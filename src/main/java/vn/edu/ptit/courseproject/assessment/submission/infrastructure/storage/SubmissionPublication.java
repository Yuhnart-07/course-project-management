package vn.edu.ptit.courseproject.assessment.submission.infrastructure.storage;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.HexFormat;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.*;
import org.springframework.transaction.support.*;

import vn.edu.ptit.courseproject.assessment.submission.infrastructure.storage.LocalSubmissionStorage.StagedFile;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.storage.LocalSubmissionStorage.StoredFile;

import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static org.springframework.transaction.support.TransactionSynchronizationManager.*;

/** PostgreSQL and a private local volume. Recovery is explicit, never an age-based sweep. */
public final class SubmissionPublication {
    private static final Logger LOG = LoggerFactory.getLogger(SubmissionPublication.class);
    private final LocalSubmissionStorage storage;
    private final JdbcTemplate jdbc;
    private final TransactionTemplate independent;

    public SubmissionPublication(LocalSubmissionStorage storage, JdbcTemplate jdbc, PlatformTransactionManager manager) {
        this.storage = storage;
        this.jdbc = jdbc;
        independent = new TransactionTemplate(manager);
        independent.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        independent.setReadOnly(true);
    }

    public enum Result { REFERENCED, REMOVED, PENDING }

    public record Request(long actor, String operation, String idempotencyKey, String requestHash) {
        String keyDigest() {
            return HexFormat.of().formatHex(LocalSubmissionStorage.sha256()
                    .digest(idempotencyKey.getBytes(StandardCharsets.UTF_8)));
        }

        String scope() {
            return scopeDigest(actor, operation, keyDigest());
        }

        @Override public String toString() { return "Submission request"; }
    }

    private static String scopeDigest(long actor, String operation, String keyDigest) {
        var identity = actor + ":" + operation.length() + ":" + operation + ":" + keyDigest;
        return HexFormat.of().formatHex(LocalSubmissionStorage.sha256().digest(identity.getBytes(StandardCharsets.UTF_8)));
    }

    private record Evidence(String xid, long actor, String operation, String keyDigest,
                            String requestHash, String checksum) {
        void write(Path path) throws IOException {
            try (var out = new DataOutputStream(Files.newOutputStream(path, StandardOpenOption.CREATE_NEW))) {
                out.writeUTF(xid);
                out.writeLong(actor);
                out.writeUTF(operation);
                out.writeUTF(keyDigest);
                out.writeUTF(requestHash);
                out.writeUTF(checksum);
            }
        }

        static Evidence read(Path path) throws IOException {
            try (var in = new DataInputStream(Files.newInputStream(path, NOFOLLOW_LINKS))) {
                return new Evidence(in.readUTF(), in.readLong(), in.readUTF(), in.readUTF(), in.readUTF(), in.readUTF());
            }
        }
    }

    /** Called after the service has locked and rechecked the submission. */
    public StoredFile promote(StagedFile staged, Request request) {
        if (!isActualTransactionActive() || !isSynchronizationActive() || isCurrentTransactionReadOnly()
                || !hasResource(jdbc.getDataSource())) {
            throw new IllegalStateException("A bound write transaction is required");
        }
        StoredFile file = staged.metadata();
        String key = file.storageKey();
        String xid = jdbc.queryForObject("select pg_current_xact_id()::text", String.class);
        var evidence = new Evidence(xid, request.actor(), request.operation(), request.keyDigest(),
                request.requestHash(), file.checksumSha256());
        try {
            if (request.idempotencyKey().startsWith("v2.")) {
                Path draft = storage.path(key, ".evidence");
                evidence.write(draft);
                Files.createLink(draft.resolveSibling(request.scope() + "." + key + ".pending-v2"), draft);
                Files.delete(draft);
            } else {
                evidence.write(storage.path(key, ".pending"));
            }
        } catch (IOException ex) {
            throw LocalSubmissionStorage.failed();
        }
        registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                Result result = recover(key);
                if (result == Result.PENDING || (status == STATUS_COMMITTED && result != Result.REFERENCED)
                        || (status == STATUS_ROLLED_BACK && result != Result.REMOVED)) {
                    LOG.warn("Check submission publication transactionStatus={}", status);
                }
            }
        });
        storage.publish(staged);
        // Keep the second hard link as ownership evidence until the DB outcome is known.
        storage.transferOwnership(staged);
        return file;
    }

    /** Refuse a new write while an earlier attempt with this key has an unverified outcome. */
    public synchronized void requireResolved(Request request) {
        // Called under the request lock. There is usually no pending evidence to examine.
        Path probe = storage.pathForPendingScan();
        boolean scoped = request.idempotencyKey().startsWith("v2.");
        String pattern = scoped ? request.scope() + ".*.pending-v2" : "*.pending";
        try {
            if (scoped && SubmissionPendingEvidence.unique(probe, pattern).isEmpty()) return;
        } catch (IOException failure) {
            throw LocalSubmissionStorage.failed();
        }
        try (var markers = Files.newDirectoryStream(probe, pattern)) {
            for (Path marker : markers) {
                if (Files.notExists(marker, NOFOLLOW_LINKS)) {
                    continue;
                }
                Evidence evidence = Evidence.read(marker);
                if (scoped && !request.scope().equals(scopeDigest(evidence.actor(), evidence.operation(), evidence.keyDigest()))) {
                    throw LocalSubmissionStorage.failed();
                }
                if (evidence.actor() == request.actor() && evidence.operation().equals(request.operation())
                        && evidence.keyDigest().equals(request.keyDigest())) {
                    String name = marker.getFileName().toString();
                    String key = scoped ? name.substring(request.scope().length() + 1, name.length() - ".pending-v2".length())
                            : name.substring(0, name.length() - ".pending".length());
                    Result result = recover(key);
                    if (result != Result.REMOVED) {
                        throw LocalSubmissionStorage.failed();
                    }
                }
            }
        } catch (IOException failure) {
            throw LocalSubmissionStorage.failed();
        }
    }

    /** Safe to invoke with the UUID from a .pending marker after a restart. */
    public synchronized Result recover(String key) {
        try {
            Path marker = storage.path(key, ".pending");
            var candidate = SubmissionPendingEvidence.unique(marker.getParent(), "*." + key + ".pending-v2");
            if (candidate.isPresent()) {
                if (!Files.notExists(marker, NOFOLLOW_LINKS)) return Result.PENDING;
                marker = candidate.get();
            }
            Evidence evidence = Evidence.read(marker);
            if (marker.toString().endsWith(".pending-v2") && !marker.getFileName().toString().equals(
                    scopeDigest(evidence.actor(), evidence.operation(), evidence.keyDigest()) + "." + key + ".pending-v2")) {
                return Result.PENDING;
            }
            Result result = independent.execute(tx -> inspect(key, evidence));
            if (result == null || result == Result.PENDING) return Result.PENDING;
            Path file = storage.path(key, "");
            Path part = storage.path(key, ".part");
            if (!Files.notExists(file, NOFOLLOW_LINKS)) {
                if (!LocalSubmissionStorage.matches(file, evidence.checksum())) {
                    return Result.PENDING;
                }
                if (result == Result.REMOVED) {
                    if (!Files.isRegularFile(part, NOFOLLOW_LINKS) || !Files.isSameFile(part, file)) {
                        return Result.PENDING;
                    }
                    Files.delete(file);
                }
            } else if (result == Result.REFERENCED) {
                return Result.PENDING;
            }
            Files.deleteIfExists(part);
            Files.delete(marker);
            return result;
        } catch (IOException | RuntimeException failure) {
            LOG.warn("Publication recovery deferred type={}", failure.getClass().getSimpleName());
            return Result.PENDING;
        }
    }

    private Result inspect(String key, Evidence evidence) {
        String state = jdbc.queryForObject("select pg_xact_status(?::xid8)", String.class, evidence.xid());
        if (!"committed".equals(state) && !"aborted".equals(state)) return Result.PENDING;
        // Separate statement after the status check, so the snapshot includes a just-finished commit.
        var rows = jdbc.queryForList("""
                select s.checksum_sha256, d.request_hash
                from submissions s
                left join request_deduplications d on d.resource_id = s.id and d.actor_id = s.submitted_by
                  and d.actor_id = ? and d.operation = ?
                  and encode(sha256(convert_to(d.idempotency_key, 'UTF8')), 'hex') = ?
                where s.storage_key = ?
                """, evidence.actor(), evidence.operation(), evidence.keyDigest(), key);
        if (rows.isEmpty() && "aborted".equals(state)) return Result.REMOVED;
        if ("committed".equals(state) && rows.size() == 1
                && evidence.checksum().equals(rows.get(0).get("checksum_sha256"))
                && evidence.requestHash().equals(rows.get(0).get("request_hash"))) {
            return Result.REFERENCED;
        }
        return Result.PENDING;
    }
}
