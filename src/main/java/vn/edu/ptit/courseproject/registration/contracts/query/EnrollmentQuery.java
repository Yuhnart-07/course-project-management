package vn.edu.ptit.courseproject.registration.contracts.query;

import org.jspecify.annotations.NullMarked;
import vn.edu.ptit.courseproject.registration.contracts.dto.EnrollmentSummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.StudentSummary;
import vn.edu.ptit.courseproject.shared.pagination.PageRequest;
import vn.edu.ptit.courseproject.shared.pagination.PageResult;
import vn.edu.ptit.courseproject.shared.pagination.ReportFilter;

/** Lấy ngữ cảnh từ máy chủ và lọc theo quyền trước khi trả dữ liệu. */
@NullMarked
public interface EnrollmentQuery {

    java.util.List<Long> getMyClassIds();

    java.util.Optional<vn.edu.ptit.courseproject.registration.contracts.dto.StudentProject> getMyProject(Long classId);

    /** Truy vấn danh sách theo quyền, giới hạn trường hiển thị. */
    PageResult<StudentSummary> getClassStudents(Long classId, ReportFilter filter, PageRequest page);

    /** Đếm Sinh viên theo tập, tính cả người ở nhóm nháp trong số còn cần bố trí. Khi mở kiểm tra cả lớp. */
    EnrollmentSummary getEnrollmentSummary(Long classId);

    /** Xác minh tư cách học vụ hiện hành, đọc riêng lịch sử khi cần. */
    boolean isInScope(Long classId, Long studentId);
}
