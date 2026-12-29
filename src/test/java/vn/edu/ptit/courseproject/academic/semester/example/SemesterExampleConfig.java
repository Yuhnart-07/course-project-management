package vn.edu.ptit.courseproject.academic.semester.example;

import java.time.*;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.*;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.jdbc.core.JdbcTemplate;

import vn.edu.ptit.courseproject.academic.semester.example.application.SemesterExampleService;
import vn.edu.ptit.courseproject.academic.semester.example.domain.SemesterExampleEntity;
import vn.edu.ptit.courseproject.academic.semester.example.infrastructure.SemesterExampleRepository;
import vn.edu.ptit.courseproject.academic.semester.example.presentation.SemesterExampleController;
import vn.edu.ptit.courseproject.academic.contracts.command.AuditLogWriter;
import vn.edu.ptit.courseproject.academic.contracts.dto.AuditEvent;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

@TestConfiguration(proxyBeanMethods=false)
@EntityScan(basePackageClasses=SemesterExampleEntity.class)
@EnableJpaRepositories(basePackageClasses=SemesterExampleRepository.class)
public class SemesterExampleConfig {
    @Bean
    SemesterExampleController semesterExampleController(SemesterExampleService service) {
        return new SemesterExampleController(service);
    }

    @Bean
    SemesterExampleService semesterExampleService(SemesterExampleRepository repo, JdbcTemplate db,
                                                   CurrentUser user, ExampleAudit audit) {
        return new SemesterExampleService(repo,db,user,audit.time,audit);
    }

    @Bean
    ExampleAudit exampleAudit(JdbcTemplate db,CurrentUser user) { return new ExampleAudit(db,user); }

    public static final class ExampleAudit implements AuditLogWriter {
        private final JdbcTemplate db;
        private final CurrentUser user;
        private final ServerTime time=new ServerTime(Clock.fixed(Instant.parse("2026-12-29T03:00:00Z"),ZoneOffset.UTC));
        public boolean fail;

        ExampleAudit(JdbcTemplate db,CurrentUser user) {
            this.db=db;
            this.user=user;
        }

        @Override public void record(AuditEvent event) {
            db.update("""
                    insert into audit_logs(actor_id,action,entity_type,entity_id,occurred_at,created_at,details)
                    values (?,?,?,?,?,?,?::jsonb)
                    """,user.requireUserId(),event.action(),event.entityType(),event.entityId(),
                    OffsetDateTime.ofInstant(time.now(),ZoneOffset.UTC),OffsetDateTime.ofInstant(time.now(),ZoneOffset.UTC),
                    event.details());
            if (fail) throw new IllegalStateException("Example audit failure");
        }
    }
}
