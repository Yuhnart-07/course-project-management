package vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence;

import java.lang.reflect.Method;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.hibernate.exception.ConstraintViolationException;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.DataIntegrityViolationException;

/** Trích tên constraint PostgreSQL từ ngoại lệ JDBC/PSQLException khi tranh chấp ghi đồng thời (H-01). */
@NullMarked
public final class PostgresConstraintErrors {
    private static final Pattern CONSTRAINT_PATTERN = Pattern.compile("constraint\\s+\"([^\"]+)\"");

    private PostgresConstraintErrors() {
    }

    public static @Nullable String constraintName(DataIntegrityViolationException failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException hce && hce.getConstraintName() != null) {
                return hce.getConstraintName();
            }
            String psqlConstraint = extractFromPsqlException(cause);
            if (psqlConstraint != null) {
                return psqlConstraint;
            }
            String msg = cause.getMessage();
            if (msg != null) {
                Matcher matcher = CONSTRAINT_PATTERN.matcher(msg);
                if (matcher.find()) {
                    return matcher.group(1);
                }
            }
        }
        return null;
    }

    private static @Nullable String extractFromPsqlException(Throwable cause) {
        if (!"org.postgresql.util.PSQLException".equals(cause.getClass().getName())) {
            return null;
        }
        try {
            Method getServerErrorMessage = cause.getClass().getMethod("getServerErrorMessage");
            Object serverError = getServerErrorMessage.invoke(cause);
            if (serverError == null) {
                return null;
            }
            Method getConstraint = serverError.getClass().getMethod("getConstraint");
            Object constraint = getConstraint.invoke(serverError);
            return constraint instanceof String s && !s.isBlank() ? s : null;
        } catch (ReflectiveOperationException ignored) {
            return null;
        }
    }
}
