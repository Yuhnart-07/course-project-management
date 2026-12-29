package vn.edu.ptit.courseproject.registration.contracts.dto;

import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record Resolution(
        Long exceptionId,
        Instant resolvedAt,
        String resolutionNote) {

    public Resolution {
        Objects.requireNonNull(exceptionId, "exceptionId");
        Objects.requireNonNull(resolvedAt, "resolvedAt");
        Objects.requireNonNull(resolutionNote, "resolutionNote");
    }
}
