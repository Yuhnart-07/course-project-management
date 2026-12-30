package vn.edu.ptit.courseproject.assessment.grading.application.dto;

import java.math.BigDecimal;
import org.jspecify.annotations.Nullable;
import vn.edu.ptit.courseproject.academic.contracts.dto.CriterionCode;

/** Biến đổi của một ô điểm giữa hai lần chốt liên tiếp (hoặc giữa lần chốt trước với nháp hiện tại). */
public record ScoreDiffItem(
        Long studentId,
        String studentCode,
        String studentName,
        Long criterionId,
        CriterionCode criterionCode,
        String criterionName,
        @Nullable BigDecimal previousScore,
        @Nullable BigDecimal currentScore,
        @Nullable String previousEnteredByName,
        @Nullable String currentEnteredByName) {
}
