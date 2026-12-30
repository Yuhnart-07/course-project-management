package vn.edu.ptit.courseproject.assessment.grading.application.dto;

import java.time.Instant;

/** Kết quả chốt hoặc chốt lại bảng điểm (UC-041). */
public record FinalizationReceipt(
        Long finalizationId,
        Long sheetId,
        Long projectId,
        Integer sequenceNo,
        Integer sheetVersion,
        Integer projectVersion,
        Instant finalizedAt,
        boolean replayed) {
}
