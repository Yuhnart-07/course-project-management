package vn.edu.ptit.courseproject.registration.contracts.command;

import java.time.Instant;
import org.jspecify.annotations.NullMarked;
import vn.edu.ptit.courseproject.registration.contracts.dto.Evidence;
import vn.edu.ptit.courseproject.registration.contracts.dto.ExceptionSummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.Resolution;
import vn.edu.ptit.courseproject.registration.contracts.dto.Scope;

/** Tham gia giao dịch của service chủ trì. Kiểm tra lại quyền và trạng thái sau khi khóa. */
@NullMarked
public interface BusinessExceptionCommand {

    /** Nhi gọi khi hệ thống đến lịch nhưng chặn mở. Cả hai khóa đối tượng rỗng. */
    ExceptionSummary recordRegistrationOpeningBlock(Long classId, Evidence evidence);

    /** Nhi gọi cùng thao tác thực sự mở thành công. Đổi lịch chưa đủ. */
    Resolution resolveRegistrationOpeningBlock(Long classId, Instant actualOpenAt, Evidence evidence);

    /** Nhi ghi căn cứ cần điều chỉnh vượt kế hoạch, gồm mốc và phạm vi tác động. */
    ExceptionSummary recordPlanAdjustment(Scope scope, Evidence evidence);

    /** Nhi ghi quyết định Phòng Giáo vụ và lịch trước, sau. Giữ ngoại lệ cơ hội gửi hoặc nộp còn tồn tại. */
    Resolution resolvePlanAdjustment(Scope scope, Long exceptionId, Evidence evidence);

    /** Vinh hoặc Huy ghi riêng khi phân công muộn chưa xác minh đủ cơ hội đúng hạn. */
    ExceptionSummary recordSubmissionOpportunityIssue(Long projectId, Long assignmentId, Evidence evidence);

    /** Huy hoặc Vinh cung cấp căn cứ của Giảng viên phụ trách về lịch đủ thời gian hoặc lịch mới đã hiệu lực. Chỉ gia hạn trễ chưa đủ. */
    Resolution resolveSubmissionOpportunityIssue(Long projectId, Long exceptionId, Evidence evidence);
}
