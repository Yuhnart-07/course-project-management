package vn.edu.ptit.courseproject.assessment.integration;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import vn.edu.ptit.courseproject.CourseProjectApplication;

/** Exercise the same competing writes with the Academic class lock and audit provider. */
@SpringBootTest(classes = CourseProjectApplication.class,
        properties = {"DEMO_SEED=false", "academic.registration-opener.enabled=false"})
@ActiveProfiles(profiles = "test", inheritProfiles = false)
class ThreeModuleConcurrencyTest extends M1M2ConcurrencyIntegrationTest {}
