package vn.edu.ptit.courseproject.registration.contracts.command;

import org.jspecify.annotations.NullMarked;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectRef;
import vn.edu.ptit.courseproject.registration.contracts.dto.SheetRef;
import vn.edu.ptit.courseproject.registration.contracts.dto.Transition;

/** Tham gia giao dịch của service chủ trì. Kiểm tra lại quyền và trạng thái sau khi khóa. */
@NullMarked
public interface ProjectCommand {

    /** IN_PROGRESS → FINAL_SUBMITTED khi nộp cuối kỳ hợp lệ lần đầu. Nộp tiếp giữ FINAL_SUBMITTED. */
    Transition recordFinalSubmission(ProjectRef projectRef, Long submissionId);

    /** FINAL_SUBMITTED → GRADING sau đóng và khóa đúng bản. Mở lại dùng bảng hiện có. */
    Transition beginGrading(ProjectRef projectRef, Long assignmentId, Long finalSubmissionId, Long sheetId);

    /** GRADING → GRADED cùng bản chốt bất biến đã đủ điểm và rà soát. */
    Transition recordGradeFinalization(
            ProjectRef projectRef,
            Long assignmentId,
            SheetRef sheetRef,
            Long finalizationId);

    /** GRADED → GRADING, đúng lần chốt và có lý do. Giữ phân công. */
    Transition recordGradeReturn(
            ProjectRef projectRef,
            SheetRef sheetRef,
            Long finalizationId,
            String reason);

    /** GRADED → COMPLETED cùng công bố toàn bảng, kết thúc đúng phân công và giải phóng tải. */
    Transition completeAfterPublication(
            ProjectRef projectRef,
            SheetRef sheetRef,
            Long finalizationId,
            Long assignmentId);
}
