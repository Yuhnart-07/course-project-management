package vn.edu.ptit.courseproject.academic.courseclass.application.dto;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record OpenRegistrationResult(
        boolean opened,
        @Nullable Instant actualOpenAt,
        List<String> blockers,
        List<String> warnings) {

    public OpenRegistrationResult {
        blockers = List.copyOf(Objects.requireNonNull(blockers, "blockers"));
        warnings = List.copyOf(Objects.requireNonNull(warnings, "warnings"));
    }
}
