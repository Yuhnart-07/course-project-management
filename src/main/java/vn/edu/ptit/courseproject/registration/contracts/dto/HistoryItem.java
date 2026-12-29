package vn.edu.ptit.courseproject.registration.contracts.dto;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record HistoryItem(
        Integer revisionNo,
        RegistrationSnapshot snapshot,
        Instant submittedAt,
        List<ReviewDecision> decisions,
        @Nullable Instant effectiveDueAt) {

    public HistoryItem {
        Objects.requireNonNull(revisionNo, "revisionNo");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(submittedAt, "submittedAt");
        decisions = List.copyOf(decisions);
    }
}
