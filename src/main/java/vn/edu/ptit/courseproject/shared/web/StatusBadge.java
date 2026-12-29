package vn.edu.ptit.courseproject.shared.web;

/** Ánh xạ hiển thị sau khi máy chủ đã lọc dữ liệu theo quyền. */
public record StatusBadge(String label, String tone) {
    public static StatusBadge project(String code) {
        return switch (code) {
            case "DRAFT" -> new StatusBadge("Nháp", "neutral");
            case "SUBMITTED" -> new StatusBadge("Đã gửi đăng ký", "information");
            case "REVISION_REQUIRED" -> new StatusBadge("Yêu cầu sửa", "warning");
            case "REJECTED" -> new StatusBadge("Từ chối", "danger");
            case "APPROVED" -> new StatusBadge("Đã duyệt", "success");
            case "IN_PROGRESS" -> new StatusBadge("Đang thực hiện", "processing");
            case "FINAL_SUBMITTED" -> new StatusBadge("Đã nộp cuối kỳ", "information");
            case "GRADING" -> new StatusBadge("Đang chấm điểm", "processing");
            case "GRADED" -> new StatusBadge("Đã chốt điểm", "information");
            case "COMPLETED" -> new StatusBadge("Hoàn thành", "success");
            case "NOT_COMPLETED" -> new StatusBadge("Không hoàn thành", "danger");
            default -> throw new IllegalArgumentException("Trạng thái không được hỗ trợ");
        };
    }

    public static StatusBadge sheet(String code) {
        return switch (code) {
            case "DRAFT" -> new StatusBadge("Nháp", "neutral");
            case "FINALIZED" -> new StatusBadge("Đã chốt", "information");
            case "PUBLISHED" -> new StatusBadge("Đã công bố", "success");
            default -> throw new IllegalArgumentException("Trạng thái không được hỗ trợ");
        };
    }
}
