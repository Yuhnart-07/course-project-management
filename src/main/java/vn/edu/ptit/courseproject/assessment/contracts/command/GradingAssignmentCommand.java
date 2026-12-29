package vn.edu.ptit.courseproject.assessment.contracts.command;

import org.jspecify.annotations.NullMarked;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradingContext;

/** Tham gia giao dịch của service chủ trì. Kiểm tra lại quyền và trạng thái sau khi khóa. */
@NullMarked
public interface GradingAssignmentCommand {

    /** Chỉ khi thay đặc biệt trong GRADING. Khớp phân công cũ và bảng Nháp. Giữ bài khóa, điểm và người nhập. Đổi phân công, tăng phiên bản và bật reviewRequired trong giao dịch thay. */
    GradingContext transferGradingResponsibility(
            Long projectId,
            Long previousAssignmentId,
            Long newAssignmentId,
            Integer expectedGradeSheetVersion,
            String reason);
}
