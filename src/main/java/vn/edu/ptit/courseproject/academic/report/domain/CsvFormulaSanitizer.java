package vn.edu.ptit.courseproject.academic.report.domain;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

/** Xử lý an toàn ô CSV chống CSV Formula Injection (AT15, FR12, BR17). */
@NullMarked
public final class CsvFormulaSanitizer {
    private CsvFormulaSanitizer() {
    }

    public static String sanitizeCell(@Nullable String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        String value = raw;
        if (startsWithFormulaTrigger(value)) {
            value = "'" + value;
        }
        if (value.indexOf(',') >= 0
                || value.indexOf('"') >= 0
                || value.indexOf('\n') >= 0
                || value.indexOf('\r') >= 0) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private static boolean startsWithFormulaTrigger(String value) {
        char first = value.charAt(0);
        if (first == '=' || first == '+' || first == '-' || first == '@'
                || first == '\t' || first == '\r' || first == '\n') {
            return true;
        }
        int idx = 0;
        while (idx < value.length() && Character.isWhitespace(value.charAt(idx))) {
            idx++;
        }
        if (idx < value.length()) {
            char c = value.charAt(idx);
            return c == '=' || c == '+' || c == '-' || c == '@';
        }
        return false;
    }
}
