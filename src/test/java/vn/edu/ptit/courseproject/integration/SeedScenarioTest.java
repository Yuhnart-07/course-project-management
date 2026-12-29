package vn.edu.ptit.courseproject.integration;

import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.flywaydb.core.Flyway;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import vn.edu.ptit.courseproject.support.seed.*;
import vn.edu.ptit.courseproject.support.containers.PostgresTestContainer;
import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
class SeedScenarioTest {
    @Container static final PostgreSQLContainer postgres = PostgresTestContainer.create();
    static final TimeZone zone = TimeZone.getDefault();
    static JdbcTemplate db;
    static SeedImporter loader;
    @TempDir static Path root;
    

    @BeforeAll static void setup() throws Exception {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
        var source = new DriverManagerDataSource(postgres.getJdbcUrl(),postgres.getUsername(),postgres.getPassword());
        Flyway.configure().dataSource(source).load().migrate();
        db = new JdbcTemplate(source);
        loader = new SeedImporter(source,new BCryptPasswordEncoder(4));
        loader.load(new SeedSettings(root,Instant.parse("2026-12-29T03:00:00Z"),UUID.randomUUID().toString()));
    }

    @AfterAll static void restore() { TimeZone.setDefault(zone); }


    private void fixture(String name, Runnable assertions) throws Exception {
        var query = new org.springframework.core.io.ClassPathResource("seed/variants/"+name+".sql")
                .getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        var tx = new org.springframework.transaction.support.TransactionTemplate(
                new org.springframework.jdbc.datasource.DataSourceTransactionManager(db.getDataSource()));
        tx.executeWithoutResult(status -> {
            db.execute(query);
            assertions.run();
            status.setRollbackOnly();
        });
        assertEquals(25,db.queryForObject("select count(*) from projects",Integer.class));
    }

    void expect(String sql) { assertTrue(db.queryForObject(sql,Boolean.class),sql); }

    @Test void exceptionScopesAreIndependent() throws Exception {
        fixture("exceptions",()->{
            expect("select count(distinct exception_type)=6 from business_exceptions");
            expect("select count(*)=1 from business_exceptions where student_id is not null and exception_type='ACADEMIC_ROSTER_CHANGE'");
            expect("select count(*)=2 from business_exceptions where exception_type in ('LATE_ASSIGNMENT_SUBMISSION','RESUBMISSION_OPPORTUNITY') and project_id is not null and resolved_at is null");
        });
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings={"AT18.10","AT18.11","AT18.12","AT18.13","AT22.11","AT22.12"})
    void opening(String id) throws Exception {
        fixture("opening",()->{
            expect("select actual is null and locked is null and pending=1 and capacity<ceil(students/3.0) from opening");
            switch(id) {
                case "AT18.10" -> expect("select capacity=10 from opening");
                case "AT18.11","AT18.12" -> {
                    db.update("update opening set capacity=20");
                    String now=id.equals("AT18.11")?"2026-12-10 18:00+07":"2026-12-11 08:00+07";
                    expect("select capacity>=ceil(students/3.0) and timestamptz '"+now+"'"+
                            (id.equals("AT18.11")?"=":">")+"deadline from opening");
                }
                case "AT18.13" -> expect("select deadline>timestamptz '2026-12-09 18:00+07' from opening");
                case "AT22.11" -> expect("select count(*)=32 from class_students join opening on id=class_id where non_participation_at is null");
                case "AT22.12" -> expect("select count(*)=0 from student_groups g join opening o on g.class_id=o.id");
            }
        });
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings={"AT19.8","AT19.9","AT19.10","AT19.11","AT19.12","AT18.14"})
    void roster(String id) throws Exception {
        fixture("roster",()->{
            expect("select count(*)=6 and count(*) filter(where leader)=1 from roster_case");
            switch(id) {
                case "AT19.8" -> expect("select member and not leader from roster_case where slot=2");
                case "AT19.9" -> {
                    db.update("update roster_case set leader=slot=2");
                    expect("select member and leader from roster_case where slot=2");
                }
                case "AT19.10" -> {
                    db.update("update roster_case set member=leader");
                    expect("select count(*)=1 from roster_case where member");
                }
                case "AT19.11" -> expect("select count(*) filter(where member and not leader)=2 and count(*) filter(where not member)=3 from roster_case");
                case "AT19.12" -> {
                    db.update("update roster_case set invited=true,member=false where slot=3");
                    expect("select invited and not member from roster_case where slot=3");
                }
                case "AT18.14" -> expect("select count(*) between 2 and 3 from roster_case where member");
            }
        });
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings={"AT06.10","AT07.14","AT22.13","AT07.15","AT22.14","AT07.16"})
    void opportunity(String id) throws Exception {
        fixture("late",()->{
            String a=" from late_case where name='Nhóm 1'";
            expect("select assigned>closes"+a);
            if (id.equals("AT22.13")) {
                expect("select status='IN_PROGRESS' and due<assigned"+a);
                return;
            }
            if (id.equals("AT07.14")) {
                db.update("update late_case set closes=assigned+interval '2 days' where name='Nhóm 1'");
                expect("select closes>assigned and due<assigned"+a);
            }
            db.update("update late_case set due='2026-12-26 18:00+07',closes='2026-12-28 18:00+07' where name='Nhóm 1'");
            expect("select assigned<due and due<closes"+a);
            switch (id) {
                case "AT07.15" -> expect("select due=timestamptz '2026-12-26 18:00+07' and due+interval '1 minute'<=closes"+a);
                case "AT22.14" -> expect("select closes=timestamptz '2026-12-28 18:00+07' and not exists(select from submissions s join milestones m on m.id=s.milestone_id where s.project_id=late_case.id and type='FINAL')"+a);
                case "AT07.16" -> expect("select count(*)=2 and bool_or(status='GRADING') from late_case where assigned>closes");
                case "AT06.10" -> expect("select due-assigned>interval '14 days'"+a);
            }
        });
    }
}
