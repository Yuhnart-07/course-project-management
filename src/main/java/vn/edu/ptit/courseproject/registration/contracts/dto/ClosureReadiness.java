package vn.edu.ptit.courseproject.registration.contracts.dto;

import java.time.Instant;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record ClosureReadiness(
        Set<Long> pendingProjectIds,
        Set<Long> unresolvedStudentIds,
        Set<Long> duplicateStudentIds,
        Set<Long> activeAssignmentIds,
        Set<Long> exceptionIds,
        Instant effectiveRegistrationEnd) {

    public ClosureReadiness {
        pendingProjectIds = Set.copyOf(pendingProjectIds);
        unresolvedStudentIds = Set.copyOf(unresolvedStudentIds);
        duplicateStudentIds = Set.copyOf(duplicateStudentIds);
        activeAssignmentIds = Set.copyOf(activeAssignmentIds);
        exceptionIds = Set.copyOf(exceptionIds);
        Objects.requireNonNull(effectiveRegistrationEnd, "effectiveRegistrationEnd");
    }
}
