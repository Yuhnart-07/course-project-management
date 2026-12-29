package vn.edu.ptit.courseproject.registration.contracts.query;

import java.util.List;
import org.jspecify.annotations.NullMarked;
import vn.edu.ptit.courseproject.registration.contracts.dto.ExceptionSummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.Scope;

/** Lấy ngữ cảnh từ máy chủ và lọc theo quyền trước khi trả dữ liệu. */
@NullMarked
public interface BusinessExceptionQuery {

    /** Đối chiếu toàn lớp, kể cả trường hợp chưa có hồ sơ. */
    List<ExceptionSummary> getOpenExceptions(Long classId);

    /** Lấy ngoại lệ áp dụng cho hồ sơ, Sinh viên và ngoại lệ cấp lớp thực sự liên quan. */
    List<ExceptionSummary> getRelevantExceptions(Scope scope);
}
