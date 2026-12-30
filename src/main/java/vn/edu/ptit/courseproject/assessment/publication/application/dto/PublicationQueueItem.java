package vn.edu.ptit.courseproject.assessment.publication.application.dto;

import java.time.Instant;
import org.jspecify.annotations.Nullable;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;

/** Một dòng trong hàng chờ kiểm tra & lịch sử công bố/trả lại toàn hệ thống (GET /publications). */
public record PublicationQueueItem(
        Long projectId,
        Long classId,
        String classCode,
        String groupName,
        ProjectStatus projectStatus,
        Long sheetId,
        GradeSheetStatus sheetStatus,
        @Nullable Long latestFinalizationId,
        @Nullable Integer latestSequenceNo,
        @Nullable Instant finalizedAt,
        @Nullable String finalizedByName,
        @Nullable Instant returnedAt,
        @Nullable String returnedByName,
        @Nullable Instant publishedAt,
        @Nullable String publishedByName,
        boolean hasReturnHistory,
        boolean pendingAction) {
}
