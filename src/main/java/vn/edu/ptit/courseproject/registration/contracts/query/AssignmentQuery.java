package vn.edu.ptit.courseproject.registration.contracts.query;

import java.util.Optional;
import org.jspecify.annotations.NullMarked;
import vn.edu.ptit.courseproject.registration.contracts.dto.Assignment;
import vn.edu.ptit.courseproject.registration.contracts.dto.CapacitySummary;

/** Lấy ngữ cảnh từ máy chủ và lọc theo quyền trước khi trả dữ liệu. */
@NullMarked
public interface AssignmentQuery {
    java.util.List<vn.edu.ptit.courseproject.registration.contracts.dto.AssignmentOption> getVisibleAssignments(Long classId);


    /** Phân công còn hiệu lực của hồ sơ. */
    Optional<Assignment> getCurrentAssignment(Long projectId);

    /** Chỉ phân công kết thúc cùng hồ sơ, loại GVHD từng bị thay. */
    Optional<Assignment> getFinalAssignment(Long projectId);

    /** Tính tải theo §3.9. Cảnh báo khác với căn cứ chặn. */
    CapacitySummary getCapacitySummary(Long classId);
}
