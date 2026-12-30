package vn.edu.ptit.courseproject.assessment.publication.application.dto;

import java.time.Instant;

/** Biên nhận trả lại bảng điểm trước công bố (UC-056). */
public record ReturnReceipt(
        Long projectId,
        Long sheetId,
        Long finalizationId,
        int sequenceNo,
        int newSheetVersion,
        int newProjectVersion,
        String reason,
        Instant returnedAt,
        boolean replayed) {
}
