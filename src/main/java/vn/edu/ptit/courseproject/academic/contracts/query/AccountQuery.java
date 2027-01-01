package vn.edu.ptit.courseproject.academic.contracts.query;

import java.util.List;
import java.util.Set;
import org.jspecify.annotations.NullMarked;
import vn.edu.ptit.courseproject.academic.contracts.dto.AccountSummary;

/** Lấy ngữ cảnh từ máy chủ và lọc theo quyền trước khi trả dữ liệu. */
@NullMarked
public interface AccountQuery {
    java.util.Map<Long, String> getStudentCodes(Set<Long> userIds);

    java.util.Map<String, Long> resolveStudentCodes(Set<String> codes);


    /** Chỉ thông tin người liên quan trong phạm vi thao tác. Loại thông tin xác thực khỏi DTO. */
    AccountSummary getAccount(Long userId);

    /** Lấy theo tập đã giới hạn phạm vi, phục vụ danh sách và đối chiếu. */
    List<AccountSummary> getAccounts(Set<Long> userIds);

    /** Xác minh tài khoản còn hiệu lực cho nghiệp vụ đang xử lý. */
    boolean isAccountEnabled(Long userId);
}
