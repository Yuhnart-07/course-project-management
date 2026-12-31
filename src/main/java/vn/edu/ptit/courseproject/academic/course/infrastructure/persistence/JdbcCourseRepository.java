package vn.edu.ptit.courseproject.academic.course.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.ptit.courseproject.academic.course.domain.Course;
import vn.edu.ptit.courseproject.academic.course.domain.CourseRepository;

@NullMarked
@Repository
@Conditional(AcademicDatabaseCondition.class)
public class JdbcCourseRepository implements CourseRepository {
    private static final String BASE_SELECT = """
            SELECT id, code, name, active, created_at, updated_at
            FROM courses
            """;

    private final JdbcTemplate jdbc;

    public JdbcCourseRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Course> findPage(int limit, int offset) {
        return jdbc.query(BASE_SELECT + " ORDER BY code ASC LIMIT ? OFFSET ?",
                JdbcCourseRepository::mapRow, limit, offset);
    }

    @Override
    public List<Course> findAllActive() {
        return jdbc.query(BASE_SELECT + " WHERE active = true ORDER BY code ASC", JdbcCourseRepository::mapRow);
    }

    @Override
    public List<Course> findAll() {
        return jdbc.query(BASE_SELECT + " ORDER BY code ASC", JdbcCourseRepository::mapRow);
    }

    @Override
    public long count() {
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM courses", Long.class);
        return total == null ? 0L : total;
    }

    @Override
    public Optional<Course> findById(Long id) {
        return jdbc.query(BASE_SELECT + " WHERE id = ?", JdbcCourseRepository::mapRow, id)
                .stream().findFirst();
    }

    @Override
    public Optional<Course> findByIdForUpdate(Long id) {
        return jdbc.query(BASE_SELECT + " WHERE id = ? FOR UPDATE", JdbcCourseRepository::mapRow, id)
                .stream().findFirst();
    }

    @Override
    public boolean existsByCode(String code, @Nullable Long excludeId) {
        Integer count;
        if (excludeId == null) {
            count = jdbc.queryForObject("SELECT COUNT(*) FROM courses WHERE LOWER(code) = LOWER(?)", Integer.class, code);
        } else {
            count = jdbc.queryForObject("SELECT COUNT(*) FROM courses WHERE LOWER(code) = LOWER(?) AND id <> ?",
                    Integer.class, code, excludeId);
        }
        return count != null && count > 0;
    }

    @Override
    public Long insert(String code, String name, Instant now) {
        OffsetDateTime ts = OffsetDateTime.ofInstant(now, ZoneOffset.UTC);
        Long id = jdbc.queryForObject(
                """
                INSERT INTO courses(code, name, active, created_at, updated_at)
                VALUES (?, ?, true, ?, ?)
                RETURNING id
                """,
                Long.class,
                code,
                name,
                ts,
                ts);
        if (id == null) {
            throw new IllegalStateException("Failed to insert course");
        }
        return id;
    }

    @Override
    public void update(Long id, String code, String name, Instant now) {
        OffsetDateTime ts = OffsetDateTime.ofInstant(now, ZoneOffset.UTC);
        jdbc.update("UPDATE courses SET code = ?, name = ?, updated_at = ? WHERE id = ?", code, name, ts, id);
    }

    @Override
    public void updateActive(Long id, boolean active, Instant now) {
        OffsetDateTime ts = OffsetDateTime.ofInstant(now, ZoneOffset.UTC);
        jdbc.update("UPDATE courses SET active = ?, updated_at = ? WHERE id = ?", active, ts, id);
    }

    private static Course mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new Course(
                rs.getLong("id"),
                rs.getString("code"),
                rs.getString("name"),
                rs.getBoolean("active"),
                rs.getObject("created_at", OffsetDateTime.class).toInstant(),
                rs.getObject("updated_at", OffsetDateTime.class).toInstant());
    }
}
