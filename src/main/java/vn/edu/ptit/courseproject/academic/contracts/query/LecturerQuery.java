package vn.edu.ptit.courseproject.academic.contracts.query;

import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.NullMarked;
import vn.edu.ptit.courseproject.academic.contracts.dto.Eligibility;
import vn.edu.ptit.courseproject.academic.contracts.dto.LecturerSummary;

/** Lấy ngữ cảnh từ máy chủ và lọc theo quyền trước khi trả dữ liệu. */
@NullMarked
public interface LecturerQuery {

    /** Theo phân công phụ trách còn hiệu lực. Chưa phân công trả rỗng. */
    Optional<LecturerSummary> getCoordinator(Long classId);

    /** Danh sách theo lớp được phép tra cứu. */
    List<LecturerSummary> getClassLecturers(Long classId);

    /** Academic xác minh tư cách. Registration tính tải thực tế dưới khóa. */
    Eligibility getLecturerEligibility(Long classId, Long lecturerId);

    /** Kiểm tra phân công hiện hành độc lập với quyền GVHD. */
    boolean isCurrentCoordinator(Long classId, Long lecturerId);
}
