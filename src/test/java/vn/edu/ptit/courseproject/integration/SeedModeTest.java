package vn.edu.ptit.courseproject.integration;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SeedModeTest {
    @Test void disabledDoesNotRequireSettings() throws Exception {
        var env = new org.springframework.mock.env.MockEnvironment();
        var runner = new vn.edu.ptit.courseproject.support.seed.DemoSeedLoader(env,null,null,null);
        runner.run(null);
        env.setActiveProfiles("prod");
        env.setProperty("DEMO_SEED","true");
        assertThrows(IllegalStateException.class,()->runner.run(null));
        env.setActiveProfiles("dev","docker");
        assertThrows(IllegalStateException.class,()->runner.run(null));
    }
    @Test void resources() {
        assertNotNull(getClass().getResource("/db/seed/manifest.json"));
    }
}
