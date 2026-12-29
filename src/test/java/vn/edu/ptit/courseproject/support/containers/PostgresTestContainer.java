package vn.edu.ptit.courseproject.support.containers;

import org.testcontainers.postgresql.PostgreSQLContainer;

public final class PostgresTestContainer {

    private PostgresTestContainer() {
    }

    public static PostgreSQLContainer create() {
        return new PostgreSQLContainer("postgres:18.7")
                .withDatabaseName("course_project_management_test")
                .withEnv("POSTGRES_HOST_AUTH_METHOD", "scram-sha-256");
    }
}
