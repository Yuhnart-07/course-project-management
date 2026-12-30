package vn.edu.ptit.courseproject.assessment.grading.application.dto;

import java.time.Instant;

/** Kết quả lưu nháp bảng điểm (UC-040). */
public record DraftSaveReceipt(
        Long sheetId,
        Long projectId,
        Integer newVersion,
        int savedCount,
        int deletedCount,
        int confirmedReviewCount,
        Instant savedAt) {
}
