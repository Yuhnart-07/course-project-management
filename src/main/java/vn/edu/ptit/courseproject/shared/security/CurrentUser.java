package vn.edu.ptit.courseproject.shared.security;

import java.util.Optional;

import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;

/** Adapter xác thực lấy định danh từ phiên máy chủ. Service kiểm tra quyền trên từng đối tượng. */
@FunctionalInterface
public interface CurrentUser {
    Optional<Long> userId();

    default Long requireUserId() {
        return userId().orElseThrow(() -> new ContractException(ErrorCode.ACCESS_DENIED));
    }
}
