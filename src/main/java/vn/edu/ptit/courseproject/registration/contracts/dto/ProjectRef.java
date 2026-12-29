package vn.edu.ptit.courseproject.registration.contracts.dto;

import java.util.Objects;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record ProjectRef(
        Long projectId,
        Integer expectedProjectVersion) {

    public ProjectRef {
        Objects.requireNonNull(projectId, "projectId");
        Objects.requireNonNull(expectedProjectVersion, "expectedProjectVersion");
    }
}
