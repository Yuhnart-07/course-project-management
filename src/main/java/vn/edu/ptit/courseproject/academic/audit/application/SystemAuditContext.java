package vn.edu.ptit.courseproject.academic.audit.application;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;
import org.jspecify.annotations.NullMarked;

/**
 * Ngữ cảnh định danh cho sự kiện hệ thống hợp lệ (ví dụ tác vụ tự động mở đăng ký theo lịch)
 * để {@link DatabaseAuditLogWriter} chỉ cho phép {@code actor_id = null} khi có ngữ cảnh hệ thống rõ ràng (M-03).
 */
@NullMarked
public final class SystemAuditContext {
    private static final ThreadLocal<String> SYSTEM_CONTEXT = new ThreadLocal<>();

    private static final ThreadLocal<Long> OPENING_CLASS = new ThreadLocal<>();

    public static boolean opening(Long classId) {
        return classId != null && classId.equals(OPENING_CLASS.get())
                && current().filter("SYSTEM_REGISTRATION_OPENING"::equals).isPresent()
                && org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive()
                && !org.springframework.transaction.support.TransactionSynchronizationManager.isCurrentTransactionReadOnly();
    }

    public static <T> T openingTask(Long classId, Supplier<T> action) {
        Long previous = OPENING_CLASS.get();
        OPENING_CLASS.set(Objects.requireNonNull(classId));
        try {
            return callAsSystem("SYSTEM_REGISTRATION_OPENING", action);
        } finally {
            if (previous == null) OPENING_CLASS.remove();
            else OPENING_CLASS.set(previous);
        }
    }

    private SystemAuditContext() {
    }

    public static Optional<String> current() {
        return Optional.ofNullable(SYSTEM_CONTEXT.get());
    }

    public static void runAsSystem(String contextId, Runnable action) {
        callAsSystem(contextId, () -> {
            action.run();
            return null;
        });
    }

    public static <T> T callAsSystem(String contextId, Supplier<T> action) {
        Objects.requireNonNull(contextId, "contextId");
        Objects.requireNonNull(action, "action");
        if (contextId.isBlank()) {
            throw new IllegalArgumentException("contextId must not be blank");
        }
        String previous = SYSTEM_CONTEXT.get();
        SYSTEM_CONTEXT.set(contextId);
        try {
            return action.get();
        } finally {
            if (previous == null) {
                SYSTEM_CONTEXT.remove();
            } else {
                SYSTEM_CONTEXT.set(previous);
            }
        }
    }
}
