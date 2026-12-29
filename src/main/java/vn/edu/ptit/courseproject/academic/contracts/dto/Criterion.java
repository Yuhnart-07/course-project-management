package vn.edu.ptit.courseproject.academic.contracts.dto;

import java.math.BigDecimal;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record Criterion(
        Long criterionId,
        CriterionCode code,
        String name,
        BigDecimal weightPercent) {

    public Criterion {
        Objects.requireNonNull(criterionId, "criterionId");
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(weightPercent, "weightPercent");
    }
}
