package vn.edu.ptit.courseproject.assessment.grading.application.dto;

import org.jspecify.annotations.Nullable;

/** Dữ liệu đầu vào cho một ô điểm (Sinh viên × Tiêu chí) trong biểu mẫu BM11.2. */
public record GradeEntryInput(
        Long studentId,
        Long criterionId,
        @Nullable String scoreText,
        @Nullable String comment,
        boolean confirmedReview) {
}
