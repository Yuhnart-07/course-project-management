package vn.edu.ptit.courseproject.academic.lecturer.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.NullMarked;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.ptit.courseproject.academic.lecturer.domain.ClassLecturerRecord;
import vn.edu.ptit.courseproject.academic.lecturer.domain.CoordinatorAssignmentRecord;
import vn.edu.ptit.courseproject.academic.lecturer.domain.LecturerAllocationRepository;
import vn.edu.ptit.courseproject.academic.lecturer.domain.LecturerOption;

@NullMarked
@Repository
@Conditional(AcademicDatabaseCondition.class)
public class JdbcLecturerAllocationRepository implements LecturerAllocationRepository {
    private static final String BASE_LECTURER_SELECT = """
            SELECT cl.class_id,
                   cl.lecturer_id,
                   a.username,
                   u.full_name,
                   u.email,
                   a.enabled AS account_enabled,
                   cl.is_active,
                   cl.max_supervised_groups,
                   (ca.id IS NOT NULL) AS current_coordinator
            FROM class_lecturers cl
            JOIN users u ON u.id = cl.lecturer_id
            JOIN accounts a ON a.user_id = u.id
            LEFT JOIN coordinator_assignments ca
                   ON ca.class_id = cl.class_id
                  AND ca.lecturer_id = cl.lecturer_id
                  AND ca.ended_at IS NULL
            """;

    private static final String BASE_COORDINATOR_SELECT = """
            SELECT ca.id,
                   ca.class_id,
                   ca.lecturer_id,
                   lu.full_name AS lecturer_name,
                   ca.assigned_by,
                   au.full_name AS assigned_by_name,
                   ca.started_at,
                   ca.ended_at
            FROM coordinator_assignments ca
            JOIN users lu ON lu.id = ca.lecturer_id
            JOIN users au ON au.id = ca.assigned_by
            """;

    private final JdbcTemplate jdbc;

    public JdbcLecturerAllocationRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<ClassLecturerRecord> findByClassId(Long classId) {
        return jdbc.query(
                BASE_LECTURER_SELECT + " WHERE cl.class_id = ? ORDER BY cl.is_active DESC, u.full_name ASC",
                JdbcLecturerAllocationRepository::mapLecturer,
                classId);
    }

    @Override
    public Optional<ClassLecturerRecord> findByClassIdAndLecturerId(Long classId, Long lecturerId) {
        return jdbc.query(
                BASE_LECTURER_SELECT + " WHERE cl.class_id = ? AND cl.lecturer_id = ?",
                JdbcLecturerAllocationRepository::mapLecturer,
                classId,
                lecturerId).stream().findFirst();
    }

    @Override
    public Optional<ClassLecturerRecord> findCurrentCoordinator(Long classId) {
        return jdbc.query(
                BASE_LECTURER_SELECT + " WHERE cl.class_id = ? AND ca.id IS NOT NULL",
                JdbcLecturerAllocationRepository::mapLecturer,
                classId).stream().findFirst();
    }

    @Override
    public Optional<CoordinatorAssignmentRecord> findCurrentCoordinatorAssignment(Long classId) {
        return jdbc.query(
                BASE_COORDINATOR_SELECT + " WHERE ca.class_id = ? AND ca.ended_at IS NULL",
                JdbcLecturerAllocationRepository::mapCoordinator,
                classId).stream().findFirst();
    }

    @Override
    public List<CoordinatorAssignmentRecord> findCoordinatorHistory(Long classId) {
        return jdbc.query(
                BASE_COORDINATOR_SELECT + " WHERE ca.class_id = ? ORDER BY ca.started_at DESC, ca.id DESC",
                JdbcLecturerAllocationRepository::mapCoordinator,
                classId);
    }

    @Override
    public List<LecturerOption> findEnabledLecturersNotActiveInClass(Long classId) {
        return jdbc.query(
                """
                SELECT u.id, a.username, u.full_name, u.email
                FROM users u
                JOIN accounts a ON a.user_id = u.id
                WHERE u.user_type = 'LECTURER'
                  AND a.enabled = true
                  AND NOT EXISTS (
                      SELECT 1
                      FROM class_lecturers cl
                      WHERE cl.class_id = ?
                        AND cl.lecturer_id = u.id
                        AND cl.is_active = true
                  )
                ORDER BY u.full_name ASC
                """,
                (rs, rowNum) -> new LecturerOption(
                        rs.getLong("id"),
                        rs.getString("username"),
                        rs.getString("full_name"),
                        rs.getString("email")),
                classId);
    }

    @Override
    public boolean coordinatesAnyClass(Long lecturerId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                """
                SELECT EXISTS (
                    SELECT 1 FROM coordinator_assignments ca
                    JOIN class_lecturers cl ON cl.class_id = ca.class_id AND cl.lecturer_id = ca.lecturer_id
                    JOIN accounts a ON a.user_id = ca.lecturer_id
                    WHERE ca.lecturer_id = ? AND ca.ended_at IS NULL AND cl.is_active
                      AND a.enabled AND NOT a.must_change_password)
                """,
                Boolean.class, lecturerId));
    }

    @Override
    public boolean isCurrentCoordinator(Long classId, Long lecturerId) {
        Integer count = jdbc.queryForObject(
                """
                SELECT COUNT(*)
                FROM coordinator_assignments ca
                JOIN class_lecturers cl ON cl.class_id = ca.class_id AND cl.lecturer_id = ca.lecturer_id
                JOIN accounts a ON a.user_id = ca.lecturer_id
                WHERE ca.class_id = ?
                  AND ca.lecturer_id = ?
                  AND ca.ended_at IS NULL
                  AND cl.is_active = true
                  AND a.enabled = true
                  AND a.must_change_password = false
                """,
                Integer.class,
                classId,
                lecturerId);
        return count != null && count > 0;
    }

    @Override
    public void upsertClassLecturer(Long classId, Long lecturerId, boolean active, Instant now) {
        OffsetDateTime ts = OffsetDateTime.ofInstant(now, ZoneOffset.UTC);
        jdbc.update(
                """
                INSERT INTO class_lecturers(class_id, lecturer_id, max_supervised_groups, is_active, created_at, updated_at)
                VALUES (?, ?, 10, ?, ?, ?)
                ON CONFLICT (class_id, lecturer_id)
                DO UPDATE SET is_active = EXCLUDED.is_active, updated_at = EXCLUDED.updated_at
                """,
                classId,
                lecturerId,
                active,
                ts,
                ts);
    }

    @Override
    public void setClassLecturerActive(Long classId, Long lecturerId, boolean active, Instant now) {
        OffsetDateTime ts = OffsetDateTime.ofInstant(now, ZoneOffset.UTC);
        jdbc.update(
                "UPDATE class_lecturers SET is_active = ?, updated_at = ? WHERE class_id = ? AND lecturer_id = ?",
                active,
                ts,
                classId,
                lecturerId);
    }

    @Override
    public void endCoordinatorAssignment(Long assignmentId, Instant endedAt) {
        OffsetDateTime ts = OffsetDateTime.ofInstant(endedAt, ZoneOffset.UTC);
        jdbc.update(
                "UPDATE coordinator_assignments SET ended_at = ?, updated_at = ? WHERE id = ?",
                ts,
                ts,
                assignmentId);
    }

    @Override
    public Long insertCoordinatorAssignment(Long classId, Long lecturerId, Long assignedBy, Instant startedAt) {
        OffsetDateTime ts = OffsetDateTime.ofInstant(startedAt, ZoneOffset.UTC);
        Long id = jdbc.queryForObject(
                """
                INSERT INTO coordinator_assignments(class_id, lecturer_id, assigned_by, started_at, ended_at, created_at, updated_at)
                VALUES (?, ?, ?, ?, NULL, ?, ?)
                RETURNING id
                """,
                Long.class,
                classId,
                lecturerId,
                assignedBy,
                ts,
                ts,
                ts);
        if (id == null) {
            throw new IllegalStateException("Failed to insert coordinator assignment");
        }
        return id;
    }

    private static ClassLecturerRecord mapLecturer(ResultSet rs, int rowNum) throws SQLException {
        return new ClassLecturerRecord(
                rs.getLong("class_id"),
                rs.getLong("lecturer_id"),
                rs.getString("username"),
                rs.getString("full_name"),
                rs.getString("email"),
                rs.getBoolean("account_enabled"),
                rs.getBoolean("is_active"),
                rs.getInt("max_supervised_groups"),
                rs.getBoolean("current_coordinator"));
    }

    private static CoordinatorAssignmentRecord mapCoordinator(ResultSet rs, int rowNum) throws SQLException {
        OffsetDateTime ended = rs.getObject("ended_at", OffsetDateTime.class);
        return new CoordinatorAssignmentRecord(
                rs.getLong("id"),
                rs.getLong("class_id"),
                rs.getLong("lecturer_id"),
                rs.getString("lecturer_name"),
                rs.getLong("assigned_by"),
                rs.getString("assigned_by_name"),
                rs.getObject("started_at", OffsetDateTime.class).toInstant(),
                ended == null ? null : ended.toInstant());
    }
}
