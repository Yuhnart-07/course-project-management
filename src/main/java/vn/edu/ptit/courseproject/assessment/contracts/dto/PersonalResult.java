package vn.edu.ptit.courseproject.assessment.contracts.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import vn.edu.ptit.courseproject.academic.contracts.dto.CriterionCode;

@NullMarked
public record PersonalResult(
        Long projectId,
        Long finalizationId,
        Map<CriterionCode, BigDecimal> scores,
        Map<CriterionCode, BigDecimal> weights,
        BigDecimal total,
        Instant publishedAt) {

    public PersonalResult {
        Objects.requireNonNull(projectId, "projectId");
        Objects.requireNonNull(finalizationId, "finalizationId");
        scores = Map.copyOf(scores);
        weights = Map.copyOf(weights);
        Objects.requireNonNull(total, "total");
        Objects.requireNonNull(publishedAt, "publishedAt");
    }
}
