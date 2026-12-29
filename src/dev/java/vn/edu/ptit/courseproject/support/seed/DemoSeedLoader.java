package vn.edu.ptit.courseproject.support.seed;

import java.nio.file.Path;
import java.time.Instant;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.springframework.boot.*;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Profile("(dev | docker) & !test & !prod")
public class DemoSeedLoader implements ApplicationRunner {
    private final Environment env;
    private final DataSource source;
    private final PasswordEncoder encoder;
    private final Flyway flyway;

    public DemoSeedLoader(Environment env, DataSource source, PasswordEncoder encoder, Flyway flyway) {
        this.env = env;
        this.source = source;
        this.encoder = encoder;
        this.flyway = flyway;
    }

    @Override public void run(ApplicationArguments args) throws Exception {
        if (!env.getProperty("DEMO_SEED", Boolean.class, false)) return;
        if (env.getActiveProfiles().length != 1 ||
                getClass().getResource("/seed-"+env.getActiveProfiles()[0]+".mode")==null)
            throw new IllegalStateException("Ambiguous seed mode");
        flyway.validate();
        if (flyway.info().pending().length != 0) throw new IllegalStateException("Pending migrations");
        var settings = new SeedSettings(Path.of(env.getRequiredProperty("SUBMISSION_STORAGE_ROOT")),
                Instant.parse(env.getRequiredProperty("SEED_REFERENCE_TIME")), env.getRequiredProperty("SEED_ACCOUNT_PASSWORD"));
        new SeedImporter(source, encoder).load(settings);
    }
}
