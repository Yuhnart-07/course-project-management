package vn.edu.ptit.courseproject.integration;

import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.TimeZone;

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
import static org.junit.jupiter.api.Assertions.assertThrows;

@Testcontainers
class DatabaseStartupTest {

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
    void startsOnEmptyDatabaseAndPreservesDataOnSecondStartup() {
        try (var context = startApplication()) {
            assertThat(context.getBean(org.springframework.security.crypto.password.PasswordEncoder.class))
                    .isInstanceOf(org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder.class);
            var jdbc = context.getBean(JdbcTemplate.class);
            assertThat(jdbc.queryForObject("select current_database()", String.class))
                    .isEqualTo("course_project_management_test");
            assertThat(jdbc.queryForObject("show server_version_num", Integer.class)).isEqualTo(180007);
            assertThat(jdbc.queryForObject("show server_encoding", String.class)).isEqualTo("UTF8");
            assertThat(jdbc.queryForObject("show timezone", String.class)).isEqualTo("Asia/Ho_Chi_Minh");
            assertThat(jdbc.queryForObject("select current_schema()", String.class)).isEqualTo("public");
            assertThat(context.getEnvironment().getProperty("spring.jpa.hibernate.ddl-auto"))
                    .isEqualTo("validate");
            assertThat(context.getBean(Flyway.class).info().pending()).isEmpty();
            jdbc.execute("create table startup_probe (id integer primary key)");
            jdbc.update("insert into startup_probe values (42)");
        }

        try (var context = startApplication()) {
            var jdbc = context.getBean(JdbcTemplate.class);
            assertThat(jdbc.queryForObject("select id from startup_probe", Integer.class)).isEqualTo(42);
            assertThat(context.getBean(Flyway.class).info().pending()).isEmpty();
        }
    }

    @Test
    void rejectsWrongPassword() {
        var error = assertThrows(SQLException.class, () -> {
            try (var connection = DriverManager.getConnection(postgres.getJdbcUrl(),
                    postgres.getUsername(), postgres.getPassword() + "-invalid")) {
                connection.isValid(2);
            }
        });
        assertThat(error.getSQLState()).isEqualTo("28P01");
    }
}
