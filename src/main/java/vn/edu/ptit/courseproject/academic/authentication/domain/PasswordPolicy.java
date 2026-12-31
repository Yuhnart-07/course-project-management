package vn.edu.ptit.courseproject.academic.authentication.domain;

import java.nio.charset.StandardCharsets;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

/** Quy tắc mật khẩu mới đã thống nhất với Leader: 10–15 ký tự, phải có ít nhất 1 chữ số (và <= 72 byte UTF-8 cho BCrypt). */
@NullMarked
public final class PasswordPolicy {
    public static final int MIN_LENGTH = 10;
    public static final int MAX_LENGTH = 15;
    public static final int MAX_UTF8_BYTES = 72;

    private PasswordPolicy() {
    }

    public static int utf8ByteLength(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length;
    }

    public static boolean isValidLength(@Nullable String password) {
        if (password == null || password.isEmpty() || password.trim().isEmpty()) {
            return false;
        }
        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            if (c < 0x20 || c == 0x7F) {
                return false;
            }
        }
        int codePoints = password.codePointCount(0, password.length());
        if (codePoints < MIN_LENGTH || codePoints > MAX_LENGTH) {
            return false;
        }
        if (utf8ByteLength(password) > MAX_UTF8_BYTES) {
            return false;
        }
        return hasDigit(password);
    }

    public static boolean hasDigit(String password) {
        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            if (c >= '0' && c <= '9') {
                return true;
            }
        }
        return false;
    }
}
