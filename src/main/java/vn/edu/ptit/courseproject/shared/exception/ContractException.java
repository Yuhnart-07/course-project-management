package vn.edu.ptit.courseproject.shared.exception;

import java.util.Objects;

/** Lỗi hủy giao dịch. Kết quả bị chặn cần lưu lịch sử được trả qua DTO nghiệp vụ. */
public final class ContractException extends RuntimeException {
    private final ErrorCode code;

    public ContractException(ErrorCode code) {
        super(Objects.requireNonNull(code).name());
        this.code = code;
    }

    public ErrorCode code() {
        return code;
    }
}
