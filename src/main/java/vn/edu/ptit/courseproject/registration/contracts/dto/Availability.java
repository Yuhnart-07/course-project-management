package vn.edu.ptit.courseproject.registration.contracts.dto;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record Availability(
        boolean available,
        @Nullable String reason) {
}
