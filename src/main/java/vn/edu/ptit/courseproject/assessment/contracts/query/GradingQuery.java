package vn.edu.ptit.courseproject.assessment.contracts.query;

import org.jspecify.annotations.NullMarked;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradingContext;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradingStatus;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradingSummary;
import vn.edu.ptit.courseproject.shared.pagination.ReportFilter;

/** Lấy ngữ cảnh từ máy chủ và lọc theo quyền trước khi trả dữ liệu. */
@NullMarked
public interface GradingQuery {

    /** Chỉ thông tin trạng thái được phép xem, kể cả khi chưa có bảng điểm. */
    GradingStatus getGradingStatus(Long projectId);

    /** Tổng hợp theo phạm vi, phân biệt chưa chấm và đã chốt. */
    GradingSummary getClassGradingSummary(Long classId, ReportFilter filter);

    /** Vinh dùng để thay GVHD. Loại điểm nháp chi tiết khỏi kết quả. */
    GradingContext getGradingAssignmentContext(Long projectId);
}
