package vn.edu.ptit.courseproject.academic.contracts.query;

import org.jspecify.annotations.NullMarked;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassInfo;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassPlan;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassState;
import vn.edu.ptit.courseproject.academic.contracts.dto.RegistrationPolicy;

/** Lấy ngữ cảnh từ máy chủ và lọc theo quyền trước khi trả dữ liệu. */
@NullMarked
public interface ClassQuery {
    java.util.List<Long> listAdminClassIds();

    /** Đọc lớp theo tư cách và phạm vi. */
    ClassInfo getClassInfo(Long classId);

    /** Phân biệt lịch dự kiến với mở thực tế. Tra cả hạn riêng bên Registration. */
    RegistrationPolicy getRegistrationPolicy(Long classId);

    /** Kiểm tra lịch điều chỉnh và điều kiện vượt kế hoạch. */
    ClassPlan getClassPlan(Long classId);

    /** Đọc lại dưới khóa trước thao tác ghi. Sau kết thúc chỉ tra cứu theo quyền. */
    ClassState getClassState(Long classId);

    boolean isRegistrationOpeningTask(Long classId);
}
