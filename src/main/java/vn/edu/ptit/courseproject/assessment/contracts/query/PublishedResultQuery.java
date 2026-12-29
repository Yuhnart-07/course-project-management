package vn.edu.ptit.courseproject.assessment.contracts.query;

import java.util.Optional;
import org.jspecify.annotations.NullMarked;
import vn.edu.ptit.courseproject.assessment.contracts.dto.PersonalResult;
import vn.edu.ptit.courseproject.assessment.contracts.dto.PublishedRow;
import vn.edu.ptit.courseproject.assessment.contracts.dto.PublishedSummary;
import vn.edu.ptit.courseproject.shared.pagination.PageRequest;
import vn.edu.ptit.courseproject.shared.pagination.PageResult;
import vn.edu.ptit.courseproject.shared.pagination.ReportFilter;

/** Lấy ngữ cảnh từ máy chủ và lọc theo quyền trước khi trả dữ liệu. */
@NullMarked
public interface PublishedResultQuery {

    /** Sinh viên được xác định từ phiên, chỉ kết quả cá nhân đã công bố. */
    Optional<PersonalResult> getPersonalResult(Long projectId);

    /** Phòng Giáo vụ, Giảng viên phụ trách hoặc GVHD theo đúng phạm vi, kể cả quyền lịch sử. */
    PageResult<PublishedRow> searchPublishedResults(Long classId, ReportFilter filter, PageRequest page);

    /** Chỉ Giảng viên phụ trách và GVHD có quyền xuất. Nhi xử lý an toàn ô CSV. Giữ cùng tập lọc khi lấy từng trang. */
    PageResult<PublishedRow> getPublishedResultsForExport(
            Long classId,
            ReportFilter filter,
            PageRequest page);

    /** Chỉ lấy bản chốt đã công bố và chỉ tiêu được phép theo §3.16. */
    PublishedSummary getPublishedResultSummary(Long classId, ReportFilter filter);
}
