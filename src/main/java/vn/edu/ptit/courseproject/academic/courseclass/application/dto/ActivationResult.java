package vn.edu.ptit.courseproject.academic.courseclass.application.dto;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;

@NullMarked
public record ActivationResult(
        ClassStatus status,
        Instant activeAt,
        List<String> warnings) {

    public ActivationResult {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(activeAt, "activeAt");
        warnings = List.copyOf(Objects.requireNonNull(warnings, "warnings"));
    }
}
