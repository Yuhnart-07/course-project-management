package vn.edu.ptit.courseproject.academic.rubric.infrastructure.persistence;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.jspecify.annotations.NullMarked;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.ptit.courseproject.academic.contracts.dto.CriterionCode;
import vn.edu.ptit.courseproject.academic.rubric.domain.RubricCriterionRecord;
import vn.edu.ptit.courseproject.academic.rubric.domain.RubricRepository;

@NullMarked
@Repository
@Conditional(AcademicDatabaseCondition.class)
public class JdbcRubricRepository implements RubricRepository {
    private final JdbcTemplate jdbc;

    public JdbcRubricRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<RubricCriterionRecord> findByClassId(Long classId) {
        return jdbc.query(
                """
                SELECT id, class_id, code, name, weight_percent, created_at, updated_at
                FROM rubric_criteria
                WHERE class_id = ?
                ORDER BY CASE code
                    WHEN 'PROGRESS' THEN 1
                    WHEN 'PRODUCT' THEN 2
                    WHEN 'REPORT' THEN 3
                    ELSE 4
                END
                """,
                JdbcRubricRepository::mapRow,
                classId);
    }

    @Override
    public void upsertCriterion(Long classId, CriterionCode code, String name, BigDecimal weightPercent, Instant now) {
        OffsetDateTime ts = OffsetDateTime.ofInstant(now, ZoneOffset.UTC);
        jdbc.update(
                """
                INSERT INTO rubric_criteria(class_id, code, name, weight_percent, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?)
                ON CONFLICT (class_id, code)
                DO UPDATE SET name = EXCLUDED.name,
                              weight_percent = EXCLUDED.weight_percent,
                              updated_at = EXCLUDED.updated_at
                """,
                classId,
                code.name(),
                name,
                weightPercent,
                ts,
                ts);
    }

    private static RubricCriterionRecord mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new RubricCriterionRecord(
                rs.getLong("id"),
                rs.getLong("class_id"),
                CriterionCode.valueOf(rs.getString("code")),
                rs.getString("name"),
                rs.getBigDecimal("weight_percent"),
                rs.getObject("created_at", OffsetDateTime.class).toInstant(),
                rs.getObject("updated_at", OffsetDateTime.class).toInstant());
    }
}
