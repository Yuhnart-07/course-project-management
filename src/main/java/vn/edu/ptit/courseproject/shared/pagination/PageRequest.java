package vn.edu.ptit.courseproject.shared.pagination;

import java.util.Set;

import org.jspecify.annotations.Nullable;

import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.validation.AllowedFields;

/** Chỉ số trang bắt đầu từ 0. Bên cung cấp chọn tập trường sắp xếp theo quyền. */
public record PageRequest(int page, int size, @Nullable String sortBy, boolean descending) {
    public PageRequest {
        if (page < 0 || size <= 0) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
    }

    public void validateSort(Set<String> allowed) {
        if (sortBy != null) {
            AllowedFields.requireAllowed(sortBy, allowed);
        }
    }
}
