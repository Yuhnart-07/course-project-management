package vn.edu.ptit.courseproject.integration;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;
import javax.sql.DataSource;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import vn.edu.ptit.courseproject.CourseProjectApplication;
import vn.edu.ptit.courseproject.support.containers.PostgresTestContainer;
import vn.edu.ptit.courseproject.support.seed.SeedImporter;
import vn.edu.ptit.courseproject.support.seed.SeedSettings;

/** Standalone browser fixture. Only the test clock changes, all business operations use the web UI. */
public final class ThreeModuleBrowserScenario {
    private static final Instant START = Instant.parse("2027-01-01T03:00:00Z");
    private static final AtomicReference<Instant> NOW = new AtomicReference<>(START.minusSeconds(3600));

    @TestConfiguration(proxyBeanMethods = false)
    public static class BrowserTime {
        @Bean @Primary
        Clock browserClock() {
            return new Clock() {
                public ZoneId getZone() { return ZoneOffset.UTC; }
                public Clock withZone(ZoneId zone) { return Clock.fixed(instant(), zone); }
                public Instant instant() { return NOW.get(); }
            };
        }
    }

    public static void main(String[] args) throws Exception {
        var dir = Path.of(args[0]).toAbsolutePath();
        var root = Files.createTempDirectory(dir, "storage-");
        try (var pg = PostgresTestContainer.create()) {
            pg.start();
            try (var app = CourseProjectApplication.application().sources(BrowserTime.class).run(
                    "--server.address=127.0.0.1", "--server.port=18127", "--DEMO_SEED=false",
                    "--spring.datasource.url=" + pg.getJdbcUrl(), "--spring.datasource.username=" + pg.getUsername(),
                    "--spring.datasource.password=" + pg.getPassword(), "--submission.storage-root=" + root,
                    "--academic.registration-opener.initial-delay-ms=1000", "--academic.registration-opener.delay-ms=1000")) {
                var source = app.getBean(DataSource.class);
                new SeedImporter(source, new BCryptPasswordEncoder(4)).load(
                        new SeedSettings(root, START, System.getenv("SEED_ACCOUNT_PASSWORD")));
                var db = new JdbcTemplate(source);
                Files.write(dir.resolve("codes"), db.queryForList("""
                        select student_code from student_profiles join accounts using(user_id)
                        where username between 'sv01' and 'sv08' order by username
                        """, String.class));
                for (int i = 0; i < 14400; i++) {
                    var value = Files.readString(dir.resolve("hours")).trim();
                    if ("stop".equals(value)) break;
                    if (value.matches("-?[0-9]+")) {
                        var next = START.plusSeconds(Long.parseLong(value) * 3600);
                        NOW.updateAndGet(t -> t.isBefore(next) ? next : t);
                    }
                    Thread.sleep(250);
                }
            }
        }
    }
}
