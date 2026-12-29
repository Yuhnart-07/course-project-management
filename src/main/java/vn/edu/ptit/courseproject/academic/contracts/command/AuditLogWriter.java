package vn.edu.ptit.courseproject.academic.contracts.command;

import org.jspecify.annotations.NullMarked;
import vn.edu.ptit.courseproject.academic.contracts.dto.AuditEvent;

/** Tham gia giao dịch của service chủ trì. Kiểm tra lại quyền và trạng thái sau khi khóa. */
@NullMarked
public interface AuditLogWriter {

    /** event gồm action, entityType, entityId, fromStatus?, toStatus?, reason?, details?. Lấy actor và occurredAt tại máy chủ. Sự kiện hệ thống hợp lệ ghi định danh ngữ cảnh. Ghi cùng giao dịch, lỗi ghi hủy cả thao tác. */
    void record(AuditEvent event);
}
