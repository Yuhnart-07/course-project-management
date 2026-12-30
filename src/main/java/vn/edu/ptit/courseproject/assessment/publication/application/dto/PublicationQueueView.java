package vn.edu.ptit.courseproject.assessment.publication.application.dto;

import java.util.List;
import org.jspecify.annotations.Nullable;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassInfo;

/** Mô hình dữ liệu hàng chờ kiểm tra & lịch sử công bố/trả lại toàn hệ thống (UI10 · GET /publications). */
public record PublicationQueueView(
        String tab,
        @Nullable Long selectedClassId,
        List<ClassInfo> availableClasses,
        long pendingCount,
        long publishedCount,
        long returnedCount,
        List<PublicationQueueItem> items,
        long totalItems,
        int page,
        int size) {
}
