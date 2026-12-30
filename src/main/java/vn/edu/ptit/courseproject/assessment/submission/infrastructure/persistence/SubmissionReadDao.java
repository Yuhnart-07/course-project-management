package vn.edu.ptit.courseproject.assessment.submission.infrastructure.persistence;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import vn.edu.ptit.courseproject.assessment.submission.application.dto.SubmissionReceipt;

public class SubmissionReadDao {
    private final NamedParameterJdbcTemplate jdbc;

    public SubmissionReadDao(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record Version(SubmissionReceipt receipt, Long authorId, String description, String repositoryUrl,
            String filename, String key, String mediaType, long size, String checksum,
            Instant opensAt, Instant dueAt, Instant closesAt) {}

    public List<Version> history(Long classId, Long projectId) {
        return find("""
                select s.* from submissions s join milestones m on m.id=s.milestone_id
                where m.class_id=:classId and s.project_id=:projectId
                order by m.opens_at,m.id,s.version_no desc
                """, Map.of("classId", classId, "projectId", projectId));
    }

    public Optional<Version> version(Long classId, Long projectId, Long submissionId) {
        return find("""
                select s.* from submissions s join milestones m on m.id=s.milestone_id
                where m.class_id=:classId and s.project_id=:projectId and s.id=:submissionId
                """, Map.of("classId", classId, "projectId", projectId, "submissionId", submissionId))
                .stream().findFirst();
    }

    public List<Version> latest(Collection<Long> projects, Collection<Long> milestones) {
        if (projects.isEmpty() || milestones.isEmpty()) {
            return List.of();
        }
        return find("""
                select distinct on (project_id,milestone_id) *
                from submissions where project_id in (:projects) and milestone_id in (:milestones)
                order by project_id,milestone_id,version_no desc
                """, Map.of("projects", projects, "milestones", milestones));
    }

    private List<Version> find(String sql, Map<String, ?> parameters) {
        return jdbc.query(sql, parameters, (rs, row) -> new Version(SubmissionRepository.receipt(rs),
                rs.getLong("submitted_by"), rs.getString("description"), rs.getString("repository_url"),
                rs.getString("original_filename"), rs.getString("storage_key"), rs.getString("media_type"),
                rs.getLong("size_bytes"), rs.getString("checksum_sha256"),
                rs.getTimestamp("effective_opens_at").toInstant(), rs.getTimestamp("effective_due_at").toInstant(),
                rs.getTimestamp("effective_closes_at").toInstant()));
    }
}
