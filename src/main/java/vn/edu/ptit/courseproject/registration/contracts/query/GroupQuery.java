package vn.edu.ptit.courseproject.registration.contracts.query;

import java.util.List;
import org.jspecify.annotations.NullMarked;
import vn.edu.ptit.courseproject.registration.contracts.dto.GroupSummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.StudentSummary;

/** Lấy ngữ cảnh từ máy chủ và lọc theo quyền trước khi trả dữ liệu. */
@NullMarked
public interface GroupQuery {

    /** Chỉ trả trong phạm vi lớp hoặc hồ sơ. */
    GroupSummary getGroup(Long groupId);

    /** Dùng danh sách khóa để xác định ma trận điểm. Nhóm chưa khóa trả INVALID_STATE. */
    List<StudentSummary> getLockedMembers(Long projectId);

    /** Kiểm tra thành viên chính thức, mọi thành viên đủ điều kiện đều có thể nộp. */
    boolean isOfficialMember(Long projectId, Long studentId);
}
