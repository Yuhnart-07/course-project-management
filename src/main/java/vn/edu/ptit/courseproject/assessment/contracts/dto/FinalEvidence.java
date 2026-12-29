package vn.edu.ptit.courseproject.assessment.contracts.dto;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record FinalEvidence(
        @Nullable Long finalSubmissionId,
        Instant effectiveClose,
        boolean gradingLocked,
        List<String> opportunityEvidence) {

    public FinalEvidence {
        Objects.requireNonNull(effectiveClose, "effectiveClose");
        opportunityEvidence = List.copyOf(opportunityEvidence);
    }
}
