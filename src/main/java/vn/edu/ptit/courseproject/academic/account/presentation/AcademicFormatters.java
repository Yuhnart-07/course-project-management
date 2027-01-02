package vn.edu.ptit.courseproject.academic.account.presentation;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import vn.edu.ptit.courseproject.academic.contracts.dto.CriterionCode;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus;
import vn.edu.ptit.courseproject.registration.contracts.dto.Decision;
import vn.edu.ptit.courseproject.registration.contracts.dto.ExceptionType;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;

/** Chuẩn hóa hiển thị giờ Việt Nam (BR19) và nhãn tiếng Việt cho các enum trên giao diện (H-09). */
@NullMarked
public final class AcademicFormatters {
    public static final AcademicFormatters INSTANCE = new AcademicFormatters();
    public static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter VN_DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private AcademicFormatters() {
    }

    public String dateTime(@Nullable Instant instant) {
        return formatVnDateTime(instant);
    }

    public String criterion(CriterionCode code) {
        return criterionLabel(code);
    }

    public String projectStatus(ProjectStatus status) {
        return projectStatusLabel(status);
    }

    public String decision(Decision decision) {
        return decisionLabel(decision);
    }

    public String exceptionType(ExceptionType type) {
        return exceptionTypeLabel(type);
    }

    public String aggregateLabel(String key) {
        return switch (key) {
            case "averageTotal" -> "Điểm trung bình";
            case "medianTotal" -> "Điểm trung vị";
            case "minTotal" -> "Điểm thấp nhất";
            case "maxTotal" -> "Điểm cao nhất";
            case "averageProgress" -> "Điểm tiến độ trung bình";
            case "averageProduct" -> "Điểm sản phẩm trung bình";
            case "averageReport" -> "Điểm báo cáo trung bình";
            default -> "Thống kê khác";
        };
    }

    public String gradeSheetStatus(GradeSheetStatus status) {
        return gradeSheetStatusLabel(status);
    }

    public static String formatVnDateTime(@Nullable Instant instant) {
        return instant == null ? "—" : VN_DATE_TIME.format(instant.atZone(VN_ZONE));
    }

    public static String criterionLabel(CriterionCode code) {
        return switch (code) {
            case PROGRESS -> "Tiến độ";
            case PRODUCT -> "Sản phẩm";
            case REPORT -> "Báo cáo";
        };
    }

    public static String projectStatusLabel(ProjectStatus status) {
        return switch (status) {
            case DRAFT -> "Nháp";
            case SUBMITTED -> "Đã gửi đăng ký";
            case REVISION_REQUIRED -> "Yêu cầu sửa";
            case REJECTED -> "Từ chối";
            case APPROVED -> "Đã duyệt";
            case IN_PROGRESS -> "Đang thực hiện";
            case FINAL_SUBMITTED -> "Đã nộp cuối kỳ";
            case GRADING -> "Đang chấm điểm";
            case GRADED -> "Đã chốt điểm";
            case COMPLETED -> "Hoàn thành";
            case NOT_COMPLETED -> "Không hoàn thành";
        };
    }

    public static String decisionLabel(Decision decision) {
        return switch (decision) {
            case APPROVED -> "Duyệt";
            case REVISION_REQUIRED -> "Yêu cầu sửa";
            case REJECTED -> "Từ chối";
        };
    }

    public static String exceptionTypeLabel(ExceptionType type) {
        return switch (type) {
            case RESUBMISSION_OPPORTUNITY -> "Cơ hội gửi lại hồ sơ";
            case ACADEMIC_ROSTER_CHANGE -> "Thay đổi danh sách học vụ bắt buộc";
            case SUPERVISOR_CAPACITY -> "Thiếu nguồn lực hướng dẫn";
            case PLAN_ADJUSTMENT -> "Điều chỉnh kế hoạch lớp";
            case REGISTRATION_NOT_OPENED -> "Chưa mở được đăng ký";
            case LATE_ASSIGNMENT_SUBMISSION -> "Thời gian nộp sau phân công muộn";
        };
    }

    public static String gradeSheetStatusLabel(GradeSheetStatus status) {
        return switch (status) {
            case DRAFT -> "Nháp";
            case FINALIZED -> "Đã chốt";
            case PUBLISHED -> "Đã công bố";
        };
    }
}
