package vn.edu.ptit.courseproject.assessment.contracts.query;

import org.jspecify.annotations.NullMarked;
import vn.edu.ptit.courseproject.assessment.contracts.dto.ClassSubmissionSummary;
import vn.edu.ptit.courseproject.assessment.contracts.dto.FinalEvidence;
import vn.edu.ptit.courseproject.assessment.contracts.dto.SubmissionSummary;
import vn.edu.ptit.courseproject.shared.pagination.ReportFilter;

/** Lấy ngữ cảnh từ máy chủ và lọc theo quyền trước khi trả dữ liệu. */
@NullMarked
public interface SubmissionQuery {

    /** Tình trạng từng mốc theo quyền, giữ phân loại tại lúc nộp. */
    SubmissionSummary getSubmissionSummary(Long projectId);

    /** Áp dụng phạm vi người xem trước tổng hợp. */
    ClassSubmissionSummary getClassSubmissionSummary(Long classId, ReportFilter filter);

    /** Dùng khi xác nhận thiếu bài. Kiểm tra lại sau khóa, xét cả bài đúng lúc đóng và hạn kéo dài đã có hiệu lực. */
    FinalEvidence getFinalSubmissionEvidence(Long projectId);
}
