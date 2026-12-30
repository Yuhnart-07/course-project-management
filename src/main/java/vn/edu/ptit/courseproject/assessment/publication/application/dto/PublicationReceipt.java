package vn.edu.ptit.courseproject.assessment.publication.application.dto;

import java.time.Instant;

/** Biên nhận công bố toàn bộ bảng điểm đồ án (UC-038). */
public record PublicationReceipt(
        Long projectId,
        Long sheetId,
        Long finalizationId,
        int sequenceNo,
        int newSheetVersion,
        int newProjectVersion,
        Long endedAssignmentId,
        int studentCount,
        Instant publishedAt,
        boolean replayed) {
}
