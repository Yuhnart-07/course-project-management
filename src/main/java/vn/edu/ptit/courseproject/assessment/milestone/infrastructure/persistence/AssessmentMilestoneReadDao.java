package vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus;
import vn.edu.ptit.courseproject.assessment.milestone.domain.MilestoneSchedulePolicy.GradingLockInfo;

/** Đọc nội bộ hai bảng cùng module assessment (submissions, grade_sheets). */
public class AssessmentMilestoneReadDao {

    public record LatestSubmissionInfo(Long submissionId, Long projectId, Long milestoneId,
                                       int versionNo, Instant submittedAt, boolean late,
                                       Long submittedBy, String originalFilename) {
    }

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;

    public AssessmentMilestoneReadDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.namedJdbc = new NamedParameterJdbcTemplate(jdbc);
    }

    public boolean hasSubmissions(Long milestoneId) {
        Boolean exists = jdbc.queryForObject(
                "select exists(select 1 from submissions where milestone_id = ?)",
                Boolean.class, milestoneId);
        return Boolean.TRUE.equals(exists);
    }

    public Set<Long> milestoneIdsWithSubmissions(Collection<Long> milestoneIds) {
        if (milestoneIds.isEmpty()) {
            return Set.of();
        }
        var params = new MapSqlParameterSource("ids", milestoneIds);
        List<Long> ids = namedJdbc.queryForList(
                "select distinct milestone_id from submissions where milestone_id in (:ids)",
                params, Long.class);
        return new HashSet<>(ids);
    }

    public Optional<GradingLockInfo> findGradingLock(Long projectId) {
        List<GradingLockInfo> rows = jdbc.query("""
                select id, grading_started_at, final_effective_closes_at, status
                from grade_sheets
                where project_id = ?
                """,
                (rs, rowNum) -> new GradingLockInfo(
                        rs.getLong("id"),
                        toInstant(rs.getTimestamp("grading_started_at")),
                        toInstant(rs.getTimestamp("final_effective_closes_at")),
                        GradeSheetStatus.valueOf(rs.getString("status"))),
                projectId);
        return rows.stream().findFirst();
    }

    public Map<Long, GradingLockInfo> findGradingLocks(Collection<Long> projectIds) {
        if (projectIds.isEmpty()) {
            return Collections.emptyMap();
        }
        var params = new MapSqlParameterSource("ids", projectIds);
        Map<Long, GradingLockInfo> result = new HashMap<>();
        namedJdbc.query("""
                select project_id, id, grading_started_at, final_effective_closes_at, status
                from grade_sheets
                where project_id in (:ids)
                """, params, rs -> {
            result.put(rs.getLong("project_id"), new GradingLockInfo(
                    rs.getLong("id"),
                    toInstant(rs.getTimestamp("grading_started_at")),
                    toInstant(rs.getTimestamp("final_effective_closes_at")),
                    GradeSheetStatus.valueOf(rs.getString("status"))));
        });
        return result;
    }

    public Map<Long, LatestSubmissionInfo> findLatestSubmissionsByMilestone(Long milestoneId) {
        Map<Long, LatestSubmissionInfo> result = new HashMap<>();
        jdbc.query("""
                select distinct on (project_id)
                       id, project_id, milestone_id, version_no, submitted_at, is_late, submitted_by, original_filename
                from submissions
                where milestone_id = ?
                order by project_id, version_no desc
                """, rs -> {
            LatestSubmissionInfo info = mapSubmission(rs);
            result.put(info.projectId(), info);
        }, milestoneId);
        return result;
    }

    public Map<Long, LatestSubmissionInfo> findLatestSubmissionsByProject(Long projectId) {
        Map<Long, LatestSubmissionInfo> result = new HashMap<>();
        jdbc.query("""
                select distinct on (milestone_id)
                       id, project_id, milestone_id, version_no, submitted_at, is_late, submitted_by, original_filename
                from submissions
                where project_id = ?
                order by milestone_id, version_no desc
                """, rs -> {
            LatestSubmissionInfo info = mapSubmission(rs);
            result.put(info.milestoneId(), info);
        }, projectId);
        return result;
    }

    public Set<Long> onTimeMilestoneIds(Long projectId) {
        return new HashSet<>(jdbc.queryForList("""
                select distinct milestone_id from submissions where project_id = ? and not is_late
                """, Long.class, projectId));
    }

    private static LatestSubmissionInfo mapSubmission(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new LatestSubmissionInfo(
                rs.getLong("id"),
                rs.getLong("project_id"),
                rs.getLong("milestone_id"),
                rs.getInt("version_no"),
                toInstant(rs.getTimestamp("submitted_at")),
                rs.getBoolean("is_late"),
                rs.getLong("submitted_by"),
                rs.getString("original_filename"));
    }

    private static Instant toInstant(Timestamp ts) {
        return ts.toInstant();
    }
}
