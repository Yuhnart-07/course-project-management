package vn.edu.ptit.courseproject.academic.rubric.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.NullMarked;
import vn.edu.ptit.courseproject.academic.contracts.dto.CriterionCode;

@NullMarked
public interface RubricRepository {
    List<RubricCriterionRecord> findByClassId(Long classId);

    void upsertCriterion(Long classId, CriterionCode code, String name, BigDecimal weightPercent, Instant now);
}
