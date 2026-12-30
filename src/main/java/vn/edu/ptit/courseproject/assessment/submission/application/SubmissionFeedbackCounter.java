package vn.edu.ptit.courseproject.assessment.submission.application;

import java.util.Collection;
import java.util.Map;

/**
 * Cổng đọc một chiều để trang Bài nộp (UI07) hiển thị số lượng phản hồi theo từng phiên bản
 * mà không phụ thuộc ngược vào package {@code assessment.feedback}.
 */
public interface SubmissionFeedbackCounter {
    Map<Long, Long> countBySubmissionIds(Collection<Long> submissionIds);
}
