package vn.edu.ptit.courseproject.academic.semester.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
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
import vn.edu.ptit.courseproject.academic.semester.domain.Semester;
import vn.edu.ptit.courseproject.academic.semester.domain.SemesterRepository;

@NullMarked
@Repository
@Conditional(AcademicDatabaseCondition.class)
public class JdbcSemesterRepository implements SemesterRepository {
    private static final String BASE_SELECT = """
            SELECT id, code, name, starts_on, ends_on, created_at, updated_at
            FROM semesters
            """;

    private final JdbcTemplate jdbc;

    public JdbcSemesterRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Semester> findPage(int limit, int offset) {
        return jdbc.query(
                BASE_SELECT + " ORDER BY starts_on DESC, id DESC LIMIT ? OFFSET ?",
                JdbcSemesterRepository::mapRow,
                limit,
                offset);
    }

    @Override
    public List<Semester> findAll() {
        return jdbc.query(BASE_SELECT + " ORDER BY starts_on DESC, id DESC", JdbcSemesterRepository::mapRow);
    }

    @Override
    public long count() {
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM semesters", Long.class);
        return total == null ? 0L : total;
    }

    @Override
    public Optional<Semester> findById(Long id) {
        return jdbc.query(BASE_SELECT + " WHERE id = ?", JdbcSemesterRepository::mapRow, id)
                .stream().findFirst();
    }

    @Override
    public Optional<Semester> findByIdForUpdate(Long id) {
        return jdbc.query(BASE_SELECT + " WHERE id = ? FOR UPDATE", JdbcSemesterRepository::mapRow, id)
                .stream().findFirst();
    }

    @Override
    public boolean existsByCode(String code, @Nullable Long excludeId) {
        Integer count;
        if (excludeId == null) {
            count = jdbc.queryForObject("SELECT COUNT(*) FROM semesters WHERE LOWER(code) = LOWER(?)", Integer.class, code);
        } else {
            count = jdbc.queryForObject("SELECT COUNT(*) FROM semesters WHERE LOWER(code) = LOWER(?) AND id <> ?",
                    Integer.class, code, excludeId);
        }
        return count != null && count > 0;
    }

    @Override
    public Long insert(String code, String name, LocalDate startsOn, LocalDate endsOn, Instant now) {
        OffsetDateTime ts = OffsetDateTime.ofInstant(now, ZoneOffset.UTC);
        Long id = jdbc.queryForObject(
                """
                INSERT INTO semesters(code, name, starts_on, ends_on, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                code,
                name,
                startsOn,
                endsOn,
                ts,
                ts);
        if (id == null) {
            throw new IllegalStateException("Failed to insert semester");
        }
        return id;
    }

    @Override
    public void update(Long id, String code, String name, LocalDate startsOn, LocalDate endsOn, Instant now) {
        OffsetDateTime ts = OffsetDateTime.ofInstant(now, ZoneOffset.UTC);
        jdbc.update(
                """
                UPDATE semesters
                SET code = ?, name = ?, starts_on = ?, ends_on = ?, updated_at = ?
                WHERE id = ?
                """,
                code,
                name,
                startsOn,
                endsOn,
                ts,
                id);
    }

    private static Semester mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new Semester(
                rs.getLong("id"),
                rs.getString("code"),
                rs.getString("name"),
                rs.getObject("starts_on", LocalDate.class),
                rs.getObject("ends_on", LocalDate.class),
                rs.getObject("created_at", OffsetDateTime.class).toInstant(),
                rs.getObject("updated_at", OffsetDateTime.class).toInstant());
    }
}
