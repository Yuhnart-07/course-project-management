package vn.edu.ptit.courseproject.assessment.submission.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.edu.ptit.courseproject.assessment.contracts.dto.EffectiveSchedule;
import vn.edu.ptit.courseproject.assessment.submission.application.dto.SubmissionInput;
import vn.edu.ptit.courseproject.assessment.submission.application.dto.SubmissionReceipt;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.storage.LocalSubmissionStorage.StoredFile;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.storage.SubmissionPublication.Request;

public class SubmissionRepository {
    private final JdbcTemplate jdbc;

    public SubmissionRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record RecordedRequest(String hash, SubmissionReceipt receipt, Long author, String storageKey,
            long size, String checksum, String filename, String description, String url) {}

    public Optional<RecordedRequest> request(long actor, String operation, String key) {
        return jdbc.query("""
                select d.request_hash, s.id, s.project_id, s.milestone_id, s.version_no, s.submitted_at,
                       s.is_late, s.submitted_by, s.storage_key, s.size_bytes, s.checksum_sha256, s.original_filename, s.description, s.repository_url
                from request_deduplications d left join submissions s on s.id=d.resource_id
                where d.actor_id=? and d.operation=? and d.idempotency_key=?
                """, (rs, row) -> new RecordedRequest(rs.getString("request_hash"),
                rs.getObject("id") == null ? null : receipt(rs), rs.getObject("submitted_by", Long.class),
                rs.getString("storage_key"), rs.getLong("size_bytes"), rs.getString("checksum_sha256"), rs.getString("original_filename"), rs.getString("description"), rs.getString("repository_url")),
                actor, operation, key).stream().findFirst();
    }

    static SubmissionReceipt receipt(ResultSet rs) throws SQLException {
        return new SubmissionReceipt(rs.getLong("project_id"), rs.getLong("milestone_id"), rs.getLong("id"),
                rs.getInt("version_no"), rs.getTimestamp("submitted_at").toInstant(), rs.getBoolean("is_late"));
    }

    public int lockLatestVersion(Long projectId, Long milestoneId) {
        return jdbc.query("""
                select version_no from submissions where project_id=? and milestone_id=?
                order by version_no desc limit 1 for update
                """, (rs, row) -> rs.getInt(1), projectId, milestoneId).stream().findFirst().orElse(0);
    }

    public void lockRequest(Request request) {
        // Serialize a key even when the two requests target different classes.
        jdbc.query("select pg_advisory_xact_lock(hashtextextended(?, 0))", rs -> { },
                "submission:" + request.actor() + ":" + request.operation() + ":" + request.idempotencyKey());
    }

    public Optional<Long> insert(SubmissionInput input, int version, EffectiveSchedule schedule,
            StoredFile file, long actor, Instant now, boolean late) {
        return jdbc.query("""
                insert into submissions(project_id,milestone_id,version_no,submitted_by,submitted_at,is_late,
                    description,repository_url,original_filename,storage_key,media_type,size_bytes,checksum_sha256,
                    effective_opens_at,effective_due_at,effective_closes_at,created_at)
                values(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
                on conflict (project_id,milestone_id,version_no) do nothing returning id
                """, (rs, row) -> rs.getLong(1), input.projectId(), input.milestoneId(), version, actor,
                Timestamp.from(now), late, input.description(), input.repositoryUrl(), file.originalFilename(),
                file.storageKey(), file.mediaType(), file.sizeBytes(), file.checksumSha256(),
                Timestamp.from(schedule.opensAt()), Timestamp.from(schedule.dueAt()),
                Timestamp.from(schedule.closesAt()), Timestamp.from(now)).stream().findFirst();
    }

    public boolean record(Request request, Long submissionId, Instant now) {
        return jdbc.update("""
                insert into request_deduplications(actor_id,operation,idempotency_key,request_hash,resource_id,created_at)
                values(?,?,?,?,?,?) on conflict (actor_id,operation,idempotency_key) do nothing
                """, request.actor(), request.operation(), request.idempotencyKey(), request.requestHash(),
                submissionId, Timestamp.from(now)) == 1;
    }
}
