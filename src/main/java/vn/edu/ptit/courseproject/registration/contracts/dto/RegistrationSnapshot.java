package vn.edu.ptit.courseproject.registration.contracts.dto;

import java.util.Objects;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record RegistrationSnapshot(
        String title,
        String description,
        String objectives,
        String scope) {

    public RegistrationSnapshot {
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(objectives, "objectives");
        Objects.requireNonNull(scope, "scope");
    }
}
