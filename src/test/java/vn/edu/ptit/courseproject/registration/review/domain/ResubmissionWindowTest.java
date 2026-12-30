package vn.edu.ptit.courseproject.registration.review.domain;

import java.time.*;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class ResubmissionWindowTest {
    private final Instant decision=Instant.parse("2026-12-10T08:00:00+07:00");
    private final Duration required=Duration.ofHours(48);
    private final Instant due=decision.plus(required);

    @Test void at04_7_and_8_notificationOneMinuteLateRequiresException() {
        var window=new ResubmissionWindow(decision.minusSeconds(10),due,required);
        assertThat(window.ordinary(decision,decision)).contains(due);
        assertThat(window.ordinary(decision,decision.plusSeconds(60))).isEmpty();
    }

    @Test void at04_2_and_9_initialDeadlineCanGiveFiftyHours() {
        var window=new ResubmissionWindow(due.plusSeconds(7200),due.plusSeconds(9000),required);
        assertThat(window.ordinary(decision,decision)).contains(due.plusSeconds(7200));
    }

    @Test void at04_4_6_10_lateRetryDoesNotReuseOldDecision() {
        var window=new ResubmissionWindow(decision,due,required);
        assertThat(window.ordinary(decision.plusSeconds(1),decision.plusSeconds(1))).isEmpty();
        assertThat(window.ordinary(decision,due)).isEmpty();
        assertThat(window.ordinary(decision,due.plusSeconds(1))).isEmpty();
    }
}
