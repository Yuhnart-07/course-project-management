package vn.edu.ptit.courseproject.assessment.feedback.domain;

import java.time.Instant;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.assessment.contracts.dto.EffectiveSchedule;
import vn.edu.ptit.courseproject.assessment.milestone.domain.MilestoneSchedulePolicy;
import vn.edu.ptit.courseproject.assessment.milestone.domain.MilestoneSchedulePolicy.SubmissionTiming;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;

/**
 * Quy tắc nghiệp vụ thuần cho phản hồi phiên bản bài nộp (BM10 · UC-035 · §3.10, §3.14, §3.18).
 */
public final class FeedbackPolicy {

    public static final int MAX_CONTENT_LENGTH = 2000;
    public static final int MAX_REQUEST_KEY_LENGTH = 100;

    private FeedbackPolicy() {
    }

    public static String normalizeAndValidateContent(String raw) {
        if (raw == null) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        String normalized = raw.replace("\r\n", "\n").replace('\r', '\n');
        if (normalized.indexOf('\0') >= 0 || normalized.isBlank()
                || normalized.codePointCount(0, normalized.length()) > MAX_CONTENT_LENGTH) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        return normalized;
    }

    public static String validateRequestKey(String key) {
        if (key == null || key.isEmpty() || key.length() > MAX_REQUEST_KEY_LENGTH || !key.equals(key.trim())) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        for (int i = 0; i < key.length(); i++) {
            char ch = key.charAt(i);
            if (ch <= 0x1F || ch == 0x7F) {
                throw new ContractException(ErrorCode.VALIDATION_FAILED);
            }
        }
        return key;
    }

    public static Long validateAssignmentId(Long assignmentId) {
        if (assignmentId == null || assignmentId <= 0) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        return assignmentId;
    }

    public static boolean mayWriteInProjectStatus(ProjectStatus status) {
        return status == ProjectStatus.IN_PROGRESS || status == ProjectStatus.FINAL_SUBMITTED;
    }

    public static void requireWritableWindow(ClassStatus classStatus,
                                             ProjectStatus projectStatus,
                                             EffectiveSchedule schedule,
                                             Instant now) {
        if (classStatus != ClassStatus.ACTIVE
                || !mayWriteInProjectStatus(projectStatus)
                || schedule.gradingLocked()) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        SubmissionTiming timing = MilestoneSchedulePolicy.classifySubmissionTime(now, schedule);
        if (timing != SubmissionTiming.ON_TIME && timing != SubmissionTiming.LATE) {
            throw new ContractException(ErrorCode.DEADLINE_VIOLATION);
        }
    }

    public static String readOnlyReason(ClassStatus classStatus,
                                        ProjectStatus projectStatus,
                                        EffectiveSchedule schedule,
                                        Instant now,
                                        boolean historicalReadOnly) {
        if (historicalReadOnly
                || projectStatus == ProjectStatus.COMPLETED
                || projectStatus == ProjectStatus.NOT_COMPLETED) {
            return "Hồ sơ đã kết thúc — chế độ chỉ đọc theo quyền Giảng viên hướng dẫn cuối cùng.";
        }
        if (classStatus != ClassStatus.ACTIVE) {
            return classStatus == ClassStatus.CLOSED
                    ? "Lớp học phần đã kết thúc — chỉ tra cứu lịch sử, không thể thêm phản hồi mới."
                    : "Lớp học phần chưa hoạt động — không thể thêm phản hồi mới.";
        }
        if (schedule.gradingLocked() || projectStatus == ProjectStatus.GRADING
                || projectStatus == ProjectStatus.GRADED) {
            return "Đồ án đã khóa chấm điểm — không thể thêm phản hồi mới.";
        }
        if (!mayWriteInProjectStatus(projectStatus)) {
            return "Trạng thái hồ sơ hiện tại không cho phép ghi phản hồi mới.";
        }
        SubmissionTiming timing = MilestoneSchedulePolicy.classifySubmissionTime(now, schedule);
        return switch (timing) {
            case BEFORE_OPEN -> "Mốc nộp chưa đến thời điểm mở nhận bài — chưa thể thêm phản hồi.";
            case CLOSED -> "Mốc nộp đã qua thời điểm đóng nhận bài — không thể thêm phản hồi mới.";
            case ON_TIME, LATE -> null;
        };
    }
}
