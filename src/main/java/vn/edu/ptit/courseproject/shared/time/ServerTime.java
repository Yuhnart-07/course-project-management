package vn.edu.ptit.courseproject.shared.time;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import org.springframework.stereotype.Component;

@Component
public record ServerTime(Clock clock) {
    public static final ZoneId DISPLAY_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    public Instant now() {
        return clock.instant();
    }

    public ZonedDateTime display(Instant instant) {
        return instant.atZone(DISPLAY_ZONE);
    }
}
