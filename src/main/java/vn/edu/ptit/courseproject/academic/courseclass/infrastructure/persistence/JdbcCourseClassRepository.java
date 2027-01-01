package vn.edu.ptit.courseproject.academic.courseclass.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassDetail;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassRepository;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassSummary;

@NullMarked
@Repository
@Conditional(AcademicDatabaseCondition.class)
public class JdbcCourseClassRepository implements CourseClassRepository {
    private static final String BASE_SELECT = """
            SELECT cc.id,
                   cc.code,
                   cc.course_id,
                   c.code AS course_code,
                   c.name AS course_name,
                   cc.semester_id,
                   s.code AS semester_code,
                   s.name AS semester_name,
                   cc.status,
                   cc.min_members,
                   cc.max_members,
                   ca.lecturer_id AS coordinator_id,
                   u.full_name AS coordinator_name,
                   cc.created_at,
                   cc.updated_at
            FROM course_classes cc
            JOIN courses c ON c.id = cc.course_id
            JOIN semesters s ON s.id = cc.semester_id
            LEFT JOIN coordinator_assignments ca ON ca.class_id = cc.id AND ca.ended_at IS NULL
            LEFT JOIN users u ON u.id = ca.lecturer_id
            """;

    private static final String DETAIL_SELECT = """
            SELECT cc.id,
                   cc.code,
                   cc.course_id,
                   c.code AS course_code,
                   c.name AS course_name,
                   cc.semester_id,
                   s.code AS semester_code,
                   s.name AS semester_name,
                   cc.status,
                   cc.min_members,
                   cc.max_members,
                   cc.registration_opens_at,
                   cc.registration_due_at,
                   cc.resubmission_due_at,
                   cc.review_due_at,
                   cc.active_at,
                   cc.registration_actual_open_at,
                   cc.rubric_locked_at,
                   cc.closed_at,
                   cc.plan_starts_at,
                   cc.plan_ends_at,
                   EXTRACT(EPOCH FROM cc.resend_duration)::bigint AS resend_seconds,
                   ca.lecturer_id AS coordinator_id,
                   u.full_name AS coordinator_name,
                   c.active AS course_active,
                   COALESCE(coord_acc.enabled, false) AS coordinator_enabled,
                   COALESCE(coord_cl.is_active, false) AS coordinator_class_active,
                   cc.created_at,
                   cc.updated_at
            FROM course_classes cc
            JOIN courses c ON c.id = cc.course_id
            JOIN semesters s ON s.id = cc.semester_id
            LEFT JOIN coordinator_assignments ca ON ca.class_id = cc.id AND ca.ended_at IS NULL
            LEFT JOIN users u ON u.id = ca.lecturer_id
            LEFT JOIN accounts coord_acc ON coord_acc.user_id = ca.lecturer_id
            LEFT JOIN class_lecturers coord_cl ON coord_cl.class_id = cc.id AND coord_cl.lecturer_id = ca.lecturer_id
            """;

    private final JdbcTemplate jdbc;

    public JdbcCourseClassRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<CourseClassSummary> findPage(@Nullable Long semesterId, int limit, int offset) {
        var sql = new StringBuilder(BASE_SELECT);
        var params = new ArrayList<Object>();
        if (semesterId != null) {
            sql.append(" WHERE cc.semester_id = ?");
            params.add(semesterId);
        }
        sql.append(" ORDER BY cc.id DESC LIMIT ? OFFSET ?");
        params.add(limit);
        params.add(offset);
        return jdbc.query(sql.toString(), JdbcCourseClassRepository::mapRow, params.toArray());
    }

    @Override
    public List<CourseClassSummary> findSummariesByIds(List<Long> ids) {
        if (ids.isEmpty()) return List.of();
        return jdbc.query(BASE_SELECT + " WHERE cc.id = ANY (?) ORDER BY cc.id DESC",
                ps -> ps.setArray(1, ps.getConnection().createArrayOf("int8", ids.toArray())),
                JdbcCourseClassRepository::mapRow);
    }

    @Override
    public List<CourseClassSummary> findAllSummaries() {
        return jdbc.query(BASE_SELECT + " ORDER BY cc.id DESC", JdbcCourseClassRepository::mapRow);
    }

    @Override
    public List<CourseClassSummary> findAllActiveOrPreparing() {
        return jdbc.query(
                BASE_SELECT + " WHERE cc.status IN ('PREPARING', 'ACTIVE') ORDER BY cc.id DESC",
                JdbcCourseClassRepository::mapRow);
    }

    @Override
    public List<CourseClassSummary> findByLecturerId(Long lecturerId) {
        return jdbc.query(
                BASE_SELECT
                        + " JOIN class_lecturers cl ON cl.class_id = cc.id"
                        + " WHERE cl.lecturer_id = ? AND cl.is_active = true"
                        + " ORDER BY cc.id DESC",
                JdbcCourseClassRepository::mapRow,
                lecturerId);
    }

    @Override
    public List<CourseClassSummary> findByLecturerIdIncludingHistorical(Long lecturerId) {
        return jdbc.query(
                BASE_SELECT
                        + " JOIN class_lecturers cl ON cl.class_id = cc.id"
                        + " WHERE cl.lecturer_id = ?"
                        + " ORDER BY cc.id DESC",
                JdbcCourseClassRepository::mapRow,
                lecturerId);
    }

    @Override
    public List<CourseClassSummary> findByCoordinatorId(Long coordinatorId) {
        return jdbc.query(
                BASE_SELECT + """
                        JOIN class_lecturers cl ON cl.class_id = cc.id AND cl.lecturer_id = ca.lecturer_id
                        WHERE ca.lecturer_id = ? AND cl.is_active ORDER BY cc.id DESC
                        """,
                JdbcCourseClassRepository::mapRow,
                coordinatorId);
    }

    @Override
    public List<Long> findActiveUnopenedClassesDueForOpening(Instant now) {
        OffsetDateTime ts = toOffset(now);
        return jdbc.query(
                """
                SELECT cc.id
                FROM course_classes cc
                WHERE cc.status = 'ACTIVE'
                  AND cc.registration_actual_open_at IS NULL
                  AND cc.registration_opens_at IS NOT NULL
                  AND cc.registration_due_at IS NOT NULL
                  AND cc.registration_opens_at <= ?
                  AND cc.registration_due_at >= ?
                ORDER BY cc.id ASC
                """,
                (rs, rowNum) -> rs.getLong("id"),
                ts,
                ts);
    }

    @Override
    public long count(@Nullable Long semesterId) {
        Long total;
        if (semesterId != null) {
            total = jdbc.queryForObject("SELECT COUNT(*) FROM course_classes WHERE semester_id = ?",
                    Long.class, semesterId);
        } else {
            total = jdbc.queryForObject("SELECT COUNT(*) FROM course_classes", Long.class);
        }
        return total == null ? 0L : total;
    }

    @Override
    public Optional<CourseClassSummary> findById(Long id) {
        return jdbc.query(BASE_SELECT + " WHERE cc.id = ?", JdbcCourseClassRepository::mapRow, id)
                .stream().findFirst();
    }

    @Override
    public Optional<CourseClassSummary> findByIdForUpdate(Long id) {
        return jdbc.query(BASE_SELECT + " WHERE cc.id = ? FOR UPDATE OF cc",
                        JdbcCourseClassRepository::mapRow, id)
                .stream().findFirst();
    }

    @Override
    public Optional<CourseClassDetail> findDetailById(Long id) {
        return jdbc.query(DETAIL_SELECT + " WHERE cc.id = ?", JdbcCourseClassRepository::mapDetailRow, id)
                .stream().findFirst();
    }

    @Override
    public Optional<CourseClassDetail> findDetailByIdForUpdate(Long id) {
        return jdbc.query(DETAIL_SELECT + " WHERE cc.id = ? FOR UPDATE OF cc",
                        JdbcCourseClassRepository::mapDetailRow, id)
                .stream().findFirst();
    }

    @Override
    public boolean existsByCode(String code, @Nullable Long excludeId) {
        Integer count;
        if (excludeId == null) {
            count = jdbc.queryForObject("SELECT COUNT(*) FROM course_classes WHERE LOWER(code) = LOWER(?)",
                    Integer.class, code);
        } else {
            count = jdbc.queryForObject("SELECT COUNT(*) FROM course_classes WHERE LOWER(code) = LOWER(?) AND id <> ?",
                    Integer.class, code, excludeId);
        }
        return count != null && count > 0;
    }

    @Override
    public Long insert(String code, Long courseId, Long semesterId, Instant planStart, Instant planEnd, Instant now) {
        OffsetDateTime ts = OffsetDateTime.ofInstant(now, ZoneOffset.UTC);
        Long id = jdbc.queryForObject(
                """
                INSERT INTO course_classes(
                    course_id, semester_id, code, min_members, max_members,
                    status, resend_duration, plan_starts_at, plan_ends_at, created_at, updated_at
                ) VALUES (?, ?, ?, 2, 3, 'PREPARING', interval '48 hours', ?, ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                courseId,
                semesterId,
                code,
                planStart.atOffset(ZoneOffset.UTC),
                planEnd.atOffset(ZoneOffset.UTC),
                ts,
                ts);
        if (id == null) {
            throw new IllegalStateException("Failed to insert course class");
        }
        return id;
    }

    @Override
    public void update(Long id, String code, Long courseId, Long semesterId, Instant now) {
        OffsetDateTime ts = OffsetDateTime.ofInstant(now, ZoneOffset.UTC);
        jdbc.update(
                """
                UPDATE course_classes
                SET code = ?, course_id = ?, semester_id = ?, updated_at = ?
                WHERE id = ?
                """,
                code,
                courseId,
                semesterId,
                ts,
                id);
    }

    @Override
    public void updatePolicy(
            Long id,
            int minMembers,
            int maxMembers,
            @Nullable Instant registrationOpensAt,
            @Nullable Instant registrationDueAt,
            @Nullable Instant resubmissionDueAt,
            @Nullable Instant reviewDueAt,
            @Nullable Instant planStartsAt,
            @Nullable Instant planEndsAt,
            Duration resendDuration,
            Instant now) {
        OffsetDateTime ts = OffsetDateTime.ofInstant(now, ZoneOffset.UTC);
        jdbc.update(
                """
                UPDATE course_classes
                SET min_members = ?,
                    max_members = ?,
                    registration_opens_at = ?,
                    registration_due_at = ?,
                    resubmission_due_at = ?,
                    review_due_at = ?,
                    plan_starts_at = ?,
                    plan_ends_at = ?,
                    resend_duration = make_interval(secs => ?),
                    updated_at = ?
                WHERE id = ?
                """,
                minMembers,
                maxMembers,
                toOffset(registrationOpensAt),
                toOffset(registrationDueAt),
                toOffset(resubmissionDueAt),
                toOffset(reviewDueAt),
                toOffset(planStartsAt),
                toOffset(planEndsAt),
                resendDuration.getSeconds(),
                ts,
                id);
    }

    @Override
    public void markActive(Long id, Instant activeAt, Instant now) {
        jdbc.update(
                """
                UPDATE course_classes
                SET status = 'ACTIVE', active_at = ?, updated_at = ?
                WHERE id = ?
                """,
                toOffset(activeAt),
                toOffset(now),
                id);
    }

    @Override
    public void markRegistrationOpened(Long id, Instant actualOpenAt, Instant now) {
        OffsetDateTime openTs = toOffset(actualOpenAt);
        jdbc.update(
                """
                UPDATE course_classes
                SET registration_actual_open_at = ?,
                    rubric_locked_at = ?,
                    updated_at = ?
                WHERE id = ?
                """,
                openTs,
                openTs,
                toOffset(now),
                id);
    }

    @Override
    public void markClosed(Long id, Instant closedAt, Instant now) {
        jdbc.update(
                """
                UPDATE course_classes
                SET status = 'CLOSED', closed_at = ?, updated_at = ?
                WHERE id = ?
                """,
                toOffset(closedAt),
                toOffset(now),
                id);
    }

    private static @Nullable OffsetDateTime toOffset(@Nullable Instant instant) {
        return instant == null ? null : OffsetDateTime.ofInstant(instant, ZoneOffset.UTC);
    }

    private static @Nullable Instant toInstant(@Nullable OffsetDateTime ts) {
        return ts == null ? null : ts.toInstant();
    }

    private static CourseClassSummary mapRow(ResultSet rs, int rowNum) throws SQLException {
        long coordinatorRaw = rs.getLong("coordinator_id");
        Long coordinatorId = rs.wasNull() ? null : coordinatorRaw;
        return new CourseClassSummary(
                rs.getLong("id"),
                rs.getString("code"),
                rs.getLong("course_id"),
                rs.getString("course_code"),
                rs.getString("course_name"),
                rs.getLong("semester_id"),
                rs.getString("semester_code"),
                rs.getString("semester_name"),
                ClassStatus.valueOf(rs.getString("status")),
                rs.getInt("min_members"),
                rs.getInt("max_members"),
                coordinatorId,
                rs.getString("coordinator_name"),
                rs.getObject("created_at", OffsetDateTime.class).toInstant(),
                rs.getObject("updated_at", OffsetDateTime.class).toInstant());
    }

    private static CourseClassDetail mapDetailRow(ResultSet rs, int rowNum) throws SQLException {
        long coordinatorRaw = rs.getLong("coordinator_id");
        Long coordinatorId = rs.wasNull() ? null : coordinatorRaw;
        return new CourseClassDetail(
                rs.getLong("id"),
                rs.getString("code"),
                rs.getLong("course_id"),
                rs.getString("course_code"),
                rs.getString("course_name"),
                rs.getLong("semester_id"),
                rs.getString("semester_code"),
                rs.getString("semester_name"),
                ClassStatus.valueOf(rs.getString("status")),
                rs.getInt("min_members"),
                rs.getInt("max_members"),
                toInstant(rs.getObject("registration_opens_at", OffsetDateTime.class)),
                toInstant(rs.getObject("registration_due_at", OffsetDateTime.class)),
                toInstant(rs.getObject("resubmission_due_at", OffsetDateTime.class)),
                toInstant(rs.getObject("review_due_at", OffsetDateTime.class)),
                toInstant(rs.getObject("active_at", OffsetDateTime.class)),
                toInstant(rs.getObject("registration_actual_open_at", OffsetDateTime.class)),
                toInstant(rs.getObject("rubric_locked_at", OffsetDateTime.class)),
                toInstant(rs.getObject("closed_at", OffsetDateTime.class)),
                toInstant(rs.getObject("plan_starts_at", OffsetDateTime.class)),
                toInstant(rs.getObject("plan_ends_at", OffsetDateTime.class)),
                Duration.ofSeconds(rs.getLong("resend_seconds")),
                coordinatorId,
                rs.getString("coordinator_name"),
                rs.getBoolean("course_active"),
                rs.getBoolean("coordinator_enabled"),
                rs.getBoolean("coordinator_class_active"),
                rs.getObject("created_at", OffsetDateTime.class).toInstant(),
                rs.getObject("updated_at", OffsetDateTime.class).toInstant());
    }
}
