package vn.edu.ptit.courseproject.shared.pagination;

import org.jspecify.annotations.Nullable;

/** BM12. classId truyền riêng. Bên cung cấp kiểm tra trạng thái và phạm vi theo vai trò. */
public record ReportFilter(@Nullable String status, @Nullable Long milestoneId, @Nullable Long assignmentId) {
}
