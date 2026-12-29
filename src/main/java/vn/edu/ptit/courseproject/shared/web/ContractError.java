package vn.edu.ptit.courseproject.shared.web;

import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;

/** Phản hồi an toàn cho View Model, chỉ dùng thông báo đã định nghĩa. */
public record ContractError(ErrorCode code, String message) {
    public static ContractError from(ContractException error) {
        String message = switch (error.code()) {
            case RESOURCE_NOT_FOUND -> "Không tìm thấy dữ liệu.";
            case ACCESS_DENIED -> "Bạn không có quyền thực hiện thao tác này.";
            case VALIDATION_FAILED -> "Vui lòng kiểm tra lại dữ liệu đã nhập.";
            case INVALID_STATE -> "Trạng thái hiện tại chưa cho phép thao tác này.";
            case VERSION_CONFLICT -> "Dữ liệu đã thay đổi. Hãy tải lại trang và kiểm tra trước khi xác nhận.";
            case DEADLINE_VIOLATION -> "Thời điểm thực hiện nằm ngoài khoảng cho phép.";
            case CAPACITY_EXCEEDED -> "Thao tác vượt quá định mức cho phép.";
            case DUPLICATE_REQUEST_CONFLICT -> "Mã yêu cầu đã được dùng cho nội dung khác.";
            case FILE_STORAGE_FAILED -> "Không thể lưu tệp.";
        };
        return new ContractError(error.code(), message);
    }
}
