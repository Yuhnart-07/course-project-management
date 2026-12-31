package vn.edu.ptit.courseproject.academic.rubric.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import vn.edu.ptit.courseproject.academic.contracts.dto.Criterion;
import vn.edu.ptit.courseproject.academic.contracts.dto.CriterionCode;

@NullMarked
public record RubricCriterionRecord(
        Long id,
        Long classId,
        CriterionCode code,
        String name,
        BigDecimal weightPercent,
        Instant createdAt,
        Instant updatedAt) {

    public RubricCriterionRecord {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(classId, "classId");
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(weightPercent, "weightPercent");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public Criterion toContract() {
        return new Criterion(id, code, name, weightPercent);
    }
}
