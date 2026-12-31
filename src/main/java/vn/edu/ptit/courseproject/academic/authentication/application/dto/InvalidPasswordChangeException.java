package vn.edu.ptit.courseproject.academic.authentication.application.dto;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class InvalidPasswordChangeException extends RuntimeException {
    private final Map<String, String> fieldErrors;

    public InvalidPasswordChangeException(Map<String, String> fieldErrors) {
        super("Password change validation failed");
        this.fieldErrors = Collections.unmodifiableMap(new LinkedHashMap<>(fieldErrors));
    }

    public Map<String, String> fieldErrors() {
        return fieldErrors;
    }
}
