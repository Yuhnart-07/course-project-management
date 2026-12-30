package vn.edu.ptit.courseproject.assessment.feedback.infrastructure.persistence;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

/**
 * Truy cập bảng {@code feedbacks} và phần {@code FEEDBACK} trong {@code request_deduplications} (V011).
 */
public class FeedbackRepository {

    public static final String OPERATION = "FEEDBACK";

    public record LockedSubmission(Long submissionId, Long milestoneId) {
    }

    public record FeedbackRow(Long id, Long submissionId, Long lecturerId, String content, Instant createdAt) {
    }

    public record RecordedFeedback(String hash, Long feedbackId, Long submissionId, Long projectId,
                                   Long milestoneId, Long lecturerId, Instant createdAt) {
    }

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;

    public FeedbackRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.namedJdbc = new NamedParameterJdbcTemplate(jdbc);
    }

    public void lockRequest(long actorId, String idempotencyKey) {
        jdbc.query("select pg_advisory_xact_lock(hashtextextended(?, 0))", rs -> { },
                "feedback:" + actorId + ":" + OPERATION + ":" + idempotencyKey);
    }

    public Optional<LockedSubmission> lockSubmission(Long classId, Long projectId, Long submissionId) {
        return jdbc.query("""
                select s.id, s.milestone_id
                from submissions s
                join milestones m on m.id = s.milestone_id
                where m.class_id = ? and s.project_id = ? and s.id = ?
                for update
                """,
                (rs, row) -> new LockedSubmission(rs.getLong("id"), rs.getLong("milestone_id")),
                classId, projectId, submissionId).stream().findFirst();
    }

    public Optional<RecordedFeedback> findRecordedRequest(long actorId, String idempotencyKey) {
        return jdbc.query("""
                select d.request_hash, f.id as feedback_id, f.submission_id,
                       s.project_id, s.milestone_id, f.lecturer_id, f.created_at
                from request_deduplications d
                left join feedbacks f on f.id = d.resource_id
                left join submissions s on s.id = f.submission_id
                where d.actor_id = ? and d.operation = ? and d.idempotency_key = ?
                """,
                (rs, row) -> new RecordedFeedback(
                        rs.getString("request_hash"),
                        rs.getObject("feedback_id", Long.class),
                        rs.getObject("submission_id", Long.class),
                        rs.getObject("project_id", Long.class),
                        rs.getObject("milestone_id", Long.class),
                        rs.getObject("lecturer_id", Long.class),
                        rs.getTimestamp("created_at") == null ? null : rs.getTimestamp("created_at").toInstant()),
                actorId, OPERATION, idempotencyKey).stream().findFirst();
    }

    public Long insertFeedback(Long submissionId, Long lecturerId, String content, Instant createdAt) {
        return jdbc.queryForObject("""
                insert into feedbacks(submission_id, lecturer_id, content, created_at)
                values (?, ?, ?, ?)
                returning id
                """, Long.class, submissionId, lecturerId, content, Timestamp.from(createdAt));
    }

    public boolean recordDeduplication(long actorId, String idempotencyKey, String requestHash,
                                       Long feedbackId, Instant createdAt) {
        return jdbc.update("""
                insert into request_deduplications(actor_id, operation, idempotency_key, request_hash, resource_id, created_at)
                values (?, ?, ?, ?, ?, ?)
                on conflict (actor_id, operation, idempotency_key) do nothing
                """, actorId, OPERATION, idempotencyKey, requestHash, feedbackId, Timestamp.from(createdAt)) == 1;
    }

    public List<FeedbackRow> findBySubmissionId(Long submissionId) {
        return jdbc.query("""
                select id, submission_id, lecturer_id, content, created_at
                from feedbacks
                where submission_id = ?
                order by created_at asc, id asc
                """,
                (rs, row) -> new FeedbackRow(
                        rs.getLong("id"),
                        rs.getLong("submission_id"),
                        rs.getLong("lecturer_id"),
                        rs.getString("content"),
                        rs.getTimestamp("created_at").toInstant()),
                submissionId);
    }

    public Map<Long, Long> countBySubmissionIds(Collection<Long> submissionIds) {
        if (submissionIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, Long> counts = new HashMap<>();
        namedJdbc.query("""
                select submission_id, count(*) as total
                from feedbacks
                where submission_id in (:ids)
                group by submission_id
                """, Map.of("ids", submissionIds), rs -> {
            counts.put(rs.getLong("submission_id"), rs.getLong("total"));
        });
        return counts;
    }

    public Map<Long, Long> countByMilestoneIdsForProject(Long projectId, Collection<Long> milestoneIds) {
        if (milestoneIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, Long> counts = new HashMap<>();
        namedJdbc.query("""
                select s.milestone_id, count(f.id) as total
                from submissions s
                join feedbacks f on f.submission_id = s.id
                where s.project_id = :projectId and s.milestone_id in (:milestoneIds)
                group by s.milestone_id
                """, Map.of("projectId", projectId, "milestoneIds", milestoneIds), rs -> {
            counts.put(rs.getLong("milestone_id"), rs.getLong("total"));
        });
        return counts;
    }
}
