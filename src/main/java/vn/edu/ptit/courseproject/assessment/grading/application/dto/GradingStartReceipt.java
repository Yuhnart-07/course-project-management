package vn.edu.ptit.courseproject.assessment.grading.application.dto;

import java.time.Instant;

/** Kết quả bắt đầu chấm hoặc mở lại bảng điểm Nháp (UC-039). */
public record GradingStartReceipt(
        Long sheetId,
        Long projectId,
        Long finalSubmissionId,
        Long assignmentId,
        Integer sheetVersion,
        Integer projectVersion,
        Instant gradingStartedAt,
        Instant finalEffectiveClosesAt,
        boolean reopened,
        boolean replayed) {
}
