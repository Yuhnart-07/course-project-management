package vn.edu.ptit.courseproject.academic.account.domain;

import java.security.SecureRandom;
import org.jspecify.annotations.NullMarked;

/** Sinh mật khẩu tạm ngẫu nhiên đạt chuẩn 10–15 ký tự, có chữ hoa, chữ thường, chữ số và ký tự đặc biệt (12 ký tự ASCII). */
@NullMarked
public final class TemporaryPasswordGenerator {
    private static final String UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String LOWER = "abcdefghijkmnopqrstuvwxyz";
    private static final String DIGITS = "23456789";
    private static final String SYMBOLS = "@#$%!&*";
    private static final String ALL = UPPER + LOWER + DIGITS + SYMBOLS;
    private static final int LENGTH = 12;
    private static final SecureRandom RANDOM = new SecureRandom();

    private TemporaryPasswordGenerator() {
    }

    public static String generate() {
        char[] chars = new char[LENGTH];
        chars[0] = randomChar(UPPER);
        chars[1] = randomChar(LOWER);
        chars[2] = randomChar(DIGITS);
        chars[3] = randomChar(SYMBOLS);
        for (int i = 4; i < LENGTH; i++) {
            chars[i] = randomChar(ALL);
        }
        for (int i = LENGTH - 1; i > 0; i--) {
            int j = RANDOM.nextInt(i + 1);
            char tmp = chars[i];
            chars[i] = chars[j];
            chars[j] = tmp;
        }
        return new String(chars);
    }

    private static char randomChar(String alphabet) {
        return alphabet.charAt(RANDOM.nextInt(alphabet.length()));
    }
}
