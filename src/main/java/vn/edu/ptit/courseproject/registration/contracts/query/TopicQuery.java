package vn.edu.ptit.courseproject.registration.contracts.query;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import vn.edu.ptit.courseproject.registration.contracts.dto.Availability;
import vn.edu.ptit.courseproject.registration.contracts.dto.TopicSummary;
import vn.edu.ptit.courseproject.shared.pagination.PageRequest;
import vn.edu.ptit.courseproject.shared.pagination.PageResult;
import vn.edu.ptit.courseproject.shared.pagination.ReportFilter;

/** Lấy ngữ cảnh từ máy chủ và lọc theo quyền trước khi trả dữ liệu. */
@NullMarked
public interface TopicQuery {

    /** Giới hạn đề xuất riêng theo người xem và lớp. */
    PageResult<TopicSummary> searchTopics(Long classId, ReportFilter filter, PageRequest page);

    /** Đọc theo nhóm được phép xem. Kiểm tra lại khi gửi và khi duyệt. */
    Availability getTopicAvailability(Long classId, Long topicId, @Nullable Long groupId);
}
