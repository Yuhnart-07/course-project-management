package vn.edu.ptit.courseproject.registration.contracts.dto;

import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record ExceptionSummary(
        Long exceptionId,
        Scope scope,
        ExceptionType exceptionType,
        String reason,
        Instant recordedAt) {

    public ExceptionSummary {
        Objects.requireNonNull(exceptionId, "exceptionId");
        Objects.requireNonNull(scope, "scope");
        Objects.requireNonNull(exceptionType, "exceptionType");
        Objects.requireNonNull(reason, "reason");
        Objects.requireNonNull(recordedAt, "recordedAt");
    }
}
