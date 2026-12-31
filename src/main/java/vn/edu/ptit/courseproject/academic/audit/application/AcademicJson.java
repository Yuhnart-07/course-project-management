package vn.edu.ptit.courseproject.academic.audit.application;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

/** Tiện ích escape chuỗi JSON chuẩn RFC 8259 (kể cả ký tự điều khiển < 0x20) cho cột audit_logs.details (jsonb). */
@NullMarked
public final class AcademicJson {
    private AcademicJson() {
    }

    public static String escape(@Nullable String value) {
        if (value == null) {
            return "";
        }
        var sb = new StringBuilder(value.length() + 8);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }

    public static String quote(@Nullable String value) {
        return value == null ? "null" : "\"" + escape(value) + "\"";
    }
}
