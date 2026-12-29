package vn.edu.ptit.courseproject.assessment.contracts.query;

import java.util.List;
import org.jspecify.annotations.NullMarked;
import vn.edu.ptit.courseproject.assessment.contracts.dto.EffectiveSchedule;
import vn.edu.ptit.courseproject.assessment.contracts.dto.Milestone;
import vn.edu.ptit.courseproject.assessment.contracts.dto.Opportunity;
import vn.edu.ptit.courseproject.assessment.contracts.dto.ProposedPlan;
import vn.edu.ptit.courseproject.assessment.contracts.dto.ScheduleCheck;

/** Lấy ngữ cảnh từ máy chủ và lọc theo quyền trước khi trả dữ liệu. */
@NullMarked
public interface MilestoneQuery {

    /** Lịch chung và loại mốc theo phạm vi. */
    List<Milestone> getClassMilestones(Long classId);

    /** Đối chiếu riêng hạn và thời điểm đóng. Giữ căn cứ đã khóa. */
    EffectiveSchedule getEffectiveSchedule(Long projectId, Long milestoneId);

    /** Đối chiếu bốn mốc đăng ký, kế hoạch dự kiến, lịch chung và lịch riêng. Kiểm tra lại khi ghi. */
    ScheduleCheck checkScheduleConsistency(Long classId, ProposedPlan proposedPlan);

    /** Trả căn cứ thời gian cho Giảng viên phụ trách xác minh. Phân công sau đóng bắt buộc bố trí lại lịch hợp lệ. */
    Opportunity getSubmissionOpportunity(Long projectId, Long assignmentId);
}
