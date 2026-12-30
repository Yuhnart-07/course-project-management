package vn.edu.ptit.courseproject.assessment.grading.application.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/** Lịch sử một lần chốt bất biến kèm thông tin trả lại (nếu có) và bảng đối chiếu điểm. */
public record FinalizationHistoryView(
        Long finalizationId,
        Integer sequenceNo,
        Long finalizedById,
        String finalizedByName,
        Long assignmentId,
        Instant finalizedAt,
        boolean current,
        boolean published,
        @Nullable ReturnInfo returnInfo,
        List<StudentFinalizedRow> rows,
        List<ScoreDiffItem> diffsFromPrevious) {

    public record ReturnInfo(
            Long returnedById,
            String returnedByName,
            Instant returnedAt,
            String reason) {
    }

    public record StudentFinalizedRow(
            Long studentId,
            String studentCode,
            String fullName,
            Map<Long, BigDecimal> scoresByCriterionId,
            Map<Long, String> enteredByNames,
            BigDecimal weightedTotal) {
    }
}
