package vn.edu.ptit.courseproject.integration;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.TimeZone;

import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import vn.edu.ptit.courseproject.CourseProjectApplication;
import vn.edu.ptit.courseproject.support.containers.PostgresTestContainer;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
class SchemaMigrationTest {

    @Container
    static final PostgreSQLContainer postgres = PostgresTestContainer.create();

    private final TimeZone originalZone = TimeZone.getDefault();

    @AfterEach
    void restoreTimeZone() {
        TimeZone.setDefault(originalZone);
    }

    private ConfigurableApplicationContext startApplication() {
        return CourseProjectApplication.application()
                .web(WebApplicationType.NONE)
                .run("--spring.profiles.active=test",
                        "--spring.datasource.url=" + postgres.getJdbcUrl(),
                        "--spring.datasource.username=" + postgres.getUsername(),
                        "--spring.datasource.password=" + postgres.getPassword(),
                        "--spring.flyway.url=" + postgres.getJdbcUrl(),
                        "--spring.flyway.user=" + postgres.getUsername(),
                        "--spring.flyway.password=" + postgres.getPassword());
    }


    @Test
    void matchesDictionaryAndRestartsWithoutReapplyingScripts() throws Exception {
        var resources = Path.of("src/test/resources/schema");
        String catalog = Files.readString(resources.resolve("catalog.sql"));
        String history = "select installed_rank, version, script, checksum, installed_on, success "
                + "from flyway_schema_history order by installed_rank";
        List<java.util.Map<String, Object>> applied;
        List<String> expected;
        try (var context = startApplication()) {
            var jdbc = context.getBean(JdbcTemplate.class);
            assertThat(jdbc.queryForList("select script from flyway_schema_history order by installed_rank", String.class))
                    .containsExactlyElementsOf(Files.readAllLines(resources.resolve("scripts.txt")));
            applied = jdbc.queryForList(history);
            assertThat(applied).hasSize(16).allSatisfy(row -> {
                assertThat(row.get("checksum")).isNotNull();
                assertThat(row.get("success")).isEqualTo(true);
            });
            new ResourceDatabasePopulator(new ClassPathResource("schema/expected.sql")).execute(jdbc.getDataSource());
            expected = jdbc.queryForList(catalog.replace("'public'", "'expected'"), String.class);
            assertThat(expected).hasSize(298 + 33 + 22 + 71 + 78 + 6 + 14);
            assertThat(jdbc.queryForList(catalog, String.class)).containsExactlyElementsOf(expected);
            Files.write(Path.of("target/schema04-catalog.txt"), expected);
            jdbc.update("insert into semesters(code,name,starts_on,ends_on,created_at,updated_at) "
                    + "values ('TEST04','Test',current_date,current_date+1,now(),now())");
        }
        try (var context = startApplication()) {
            var jdbc = context.getBean(JdbcTemplate.class);
            var flyway = context.getBean(Flyway.class);
            flyway.validate();
            assertThat(flyway.info().pending()).isEmpty();
            assertThat(jdbc.queryForList(history)).isEqualTo(applied);
            assertThat(jdbc.queryForList(catalog, String.class)).containsExactlyElementsOf(expected);
            assertThat(jdbc.queryForObject("select code from semesters", String.class)).isEqualTo("TEST04");
        }
    }
}
