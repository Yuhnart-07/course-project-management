package vn.edu.ptit.courseproject.assessment.contracts.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import vn.edu.ptit.courseproject.academic.contracts.dto.CriterionCode;

/** Dữ liệu của một sinh viên từ lần chốt đã công bố, theo phạm vi người tra cứu. */
@NullMarked
public record PublishedRow(
        Long projectId,
        Long classId,
        Long studentId,
        String studentCode,
        String fullName,
        Map<CriterionCode, BigDecimal> scores,
        Map<CriterionCode, BigDecimal> weights,
        BigDecimal total,
        Long finalizationId,
        Instant publishedAt) {

    public PublishedRow {
        Objects.requireNonNull(projectId, "projectId");
        Objects.requireNonNull(classId, "classId");
        Objects.requireNonNull(studentId, "studentId");
        Objects.requireNonNull(studentCode, "studentCode");
        Objects.requireNonNull(fullName, "fullName");
        scores = Map.copyOf(scores);
        weights = Map.copyOf(weights);
        Objects.requireNonNull(total, "total");
        Objects.requireNonNull(finalizationId, "finalizationId");
        Objects.requireNonNull(publishedAt, "publishedAt");
    }
}
