package vn.edu.ptit.courseproject.registration.review.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/** §3.7. A successful notification, not a student's first read, starts the usable period. */
public record ResubmissionWindow(Instant initialDue,Instant generalDue,Duration required) {
    public Optional<Instant> ordinary(Instant decision,Instant notified) {
        if (initialDue==null || generalDue==null || required.isZero() || required.isNegative()
                || notified.isBefore(decision)) return Optional.empty();
        Instant due=decision.plus(required);
        if (due.isBefore(initialDue)) due=initialDue;
        if (due.isAfter(generalDue)) due=generalDue;
        return due.isBefore(notified.plus(required)) ? Optional.empty() : Optional.of(due);
    }
}
