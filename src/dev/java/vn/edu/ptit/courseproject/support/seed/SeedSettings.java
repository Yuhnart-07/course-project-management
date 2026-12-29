package vn.edu.ptit.courseproject.support.seed;

import java.nio.file.Path;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.nio.charset.StandardCharsets;

public record SeedSettings(Path root, Instant time, String password) {
    public SeedSettings {
        int bytes = password.getBytes(StandardCharsets.UTF_8).length;
        if (bytes < 10 || bytes > 72 || password.isBlank() || !root.isAbsolute()
                || root.normalize().startsWith(Path.of("").toAbsolutePath()) || root.normalize().getParent()==null)
            throw new IllegalArgumentException("Invalid seed settings");
        time = time.truncatedTo(ChronoUnit.MICROS);
    }

    @Override public String toString() { return "Seed settings"; }
}
