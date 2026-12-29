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
class SeedDataTest {
    @Container static final PostgreSQLContainer postgres = PostgresTestContainer.create();
    static final TimeZone zone = TimeZone.getDefault();
    static JdbcTemplate db;
    static SeedImporter loader;
    @TempDir Path root;
    SeedSettings settings;

    @BeforeAll static void setup() {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
        var source = new DriverManagerDataSource(postgres.getJdbcUrl(),postgres.getUsername(),postgres.getPassword());
        Flyway.configure().dataSource(source).load().migrate();
        db = new JdbcTemplate(source);
        loader = new SeedImporter(source,new BCryptPasswordEncoder(4));
    }

    @AfterAll static void restore() { TimeZone.setDefault(zone); }

    @BeforeEach void reset() {
        db.execute("truncate users,courses,semesters,audit_logs cascade");
        settings = new SeedSettings(root,Instant.parse("2026-12-29T03:00:00Z"), UUID.randomUUID().toString());
    }

    int count(String table) { return db.queryForObject("select count(*) from "+table,Integer.class); }

    @Test void loadsAllModulesAtReferenceTime() throws Exception {
        loader.load(settings);
        assertEquals(102,count("accounts"));
        assertEquals(110,count("class_students"));
        assertEquals(25,count("projects"));
        assertEquals(40,count("topics"));
        assertEquals(10,count("grade_sheets"));
        assertEquals(26,count("submissions"));
        assertEquals(List.of(0,0,5,6,8,6),db.queryForList("select count(g.id) from course_classes c left join student_groups g on c.id=g.class_id group by c.code order by c.code",Integer.class));
        loader.load(settings);
    }
    @Test void applicationRunnerUsesIsolatedDatabase() throws Exception {
        String profile=getClass().getResource("/seed-docker.mode")!=null?"docker":"dev";
        boolean enabled=getClass().getResource("/seed-"+profile+".mode")!=null;
        try(var context=vn.edu.ptit.courseproject.CourseProjectApplication.application()
                .web(org.springframework.boot.WebApplicationType.NONE)
                .run("--spring.profiles.active="+profile,
                    "--spring.datasource.url="+postgres.getJdbcUrl(),"--spring.datasource.username="+postgres.getUsername(),
                    "--spring.datasource.password="+postgres.getPassword(),"--spring.flyway.url="+postgres.getJdbcUrl(),
                    "--spring.flyway.user="+postgres.getUsername(),"--spring.flyway.password="+postgres.getPassword(),
                    "--DEMO_SEED="+enabled,"--SUBMISSION_STORAGE_ROOT="+root,
                    "--SEED_REFERENCE_TIME="+settings.time(),"--SEED_ACCOUNT_PASSWORD="+settings.password())) {
            assertEquals(enabled?102:0,count("accounts"));
            if(enabled) loader.load(settings);
        }
    }


    @Test void checksRules() throws Exception {
        loader.load(settings);
        for (String area : List.of("academic","registration","assessment","history")) {
            String query = new String(getClass().getResourceAsStream("/seed/"+area+".sql").readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);
            assertEquals(0,count("("+query+") errors"),area);
        }
        assertEquals(90,count("student_profiles"));
        assertEquals(11,db.queryForObject("select count(distinct status) from projects",Integer.class));
        assertEquals(1,count("coordinator_assignments where ended_at is not null"));
        assertEquals(1,count("audit_logs where action='TRANSFER'"));
        assertEquals(2,count("grade_returns"));
        assertEquals(6,count("grade_sheets where status='PUBLISHED'"));
        assertEquals(1,count("milestone_extensions where kind='LATE_WINDOW'"));
        assertEquals(0,count("business_exceptions where exception_type='SUPERVISOR_CAPACITY' and project_id is null"));
        assertEquals(0,count("grade_finalization_items i join rubric_criteria r on i.criterion_id=r.id where i.score not between 0 and 10 or i.weight_percent<>r.weight_percent"));
        assertEquals(new java.math.BigDecimal("8.60"),db.queryForObject("""
                select round(sum(score*i.weight_percent)/100,2) from grade_finalization_items i
                join rubric_criteria r on r.id=i.criterion_id join course_classes c on c.id=r.class_id
                where c.code='L05' group by finalization_id,student_id limit 1
                """,java.math.BigDecimal.class));
        var store = new vn.edu.ptit.courseproject.assessment.submission.infrastructure.storage.LocalSubmissionStorage(root);
        for (var f: SeedPlan.load().files()) {
            try (var in=store.open(f.key())) {
                assertEquals(f.sha(), HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(in.readAllBytes())));
            }
        }
        assertTrue(db.queryForObject("insert into users(email,full_name,user_type,created_at,updated_at) values ('extra@example.invalid','Other','STUDENT',now(),now()) returning id",Long.class)>0);
        assertThrows(IllegalStateException.class,()->loader.load(settings));
        assertEquals(103,count("users"));
    }

    @Test void rejectsDriftAndWrongStore() throws Exception {
        loader.load(settings);
        assertThrows(IllegalStateException.class,()->loader.load(new SeedSettings(root,settings.time().plusSeconds(1),settings.password())));
        assertThrows(IllegalStateException.class,()->loader.load(new SeedSettings(root.resolve("other"),settings.time(),settings.password())));
        assertThrows(IllegalStateException.class,()->loader.load(new SeedSettings(root,settings.time(),"other-password")));
        Path file = root.resolve("submissions").resolve(SeedPlan.load().files().get(0).key());
        Files.writeString(file,"wrong");
        assertThrows(IllegalStateException.class,()->loader.load(settings));
        assertEquals("wrong",Files.readString(file));
        Files.delete(file);
        assertThrows(IllegalStateException.class,()->loader.load(settings));
        db.update("update users set full_name='changed' where user_type='ADMIN'");
        assertThrows(IllegalStateException.class,()->loader.load(settings));
        assertEquals(2,count("users where full_name='changed'"));
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings={"projects","submissions","business_exceptions","audit_logs"})
    void injectedFailure(String table) throws Exception {
        db.execute("alter table "+table+" add constraint seed_failure check(false)");
        try {
            assertThrows(org.springframework.dao.DataAccessException.class,()->loader.load(settings));
            assertEquals(0,count("users"));
            assertEquals(0,count("submissions"));
            for(String dir: List.of("temporary","submissions")) try(var paths=Files.list(root.resolve(dir))) {
                assertEquals(0,paths.count());
            }
        } finally { db.execute("alter table "+table+" drop constraint seed_failure"); }
    }

    @Test void concurrentImport() throws Exception {
        var pool=java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            java.util.concurrent.Callable<Integer> run=()->{loader.load(settings);return count("users");};
            var a=pool.submit(run);
            var b=pool.submit(run);
            assertEquals(102,a.get());
            assertEquals(102,b.get());
        } finally {pool.shutdownNow();}
    }

    @Test void interruptedAfterCommit() throws Exception {
        loader.load(settings);
        var marker=root.resolve("seed.receipt");
        Files.move(marker,root.resolve("temporary/seed.pending"));
        loader.load(settings);
        assertTrue(Files.exists(marker));
        assertEquals(26,count("submissions"));
    }

    @Test void wrongDatabaseCannotCleanUpAnAbortedBatch() throws Exception {
        loader.load(settings);
        String[] fields=Files.readString(root.resolve("seed.receipt")).split(" ");
        Files.delete(root.resolve("seed.receipt"));
        db.execute("truncate users,courses,semesters,audit_logs cascade");
        try(var connection=db.getDataSource().getConnection();var statement=connection.createStatement()) {
            connection.setAutoCommit(false);
            try(var rows=statement.executeQuery("select pg_current_xact_id()::text")) {
                rows.next();
                fields[3]=rows.getString(1);
            }
            connection.rollback();
        }
        fields[4]="foreign";
        for(var f:SeedPlan.load().files())
            Files.createLink(root.resolve("temporary/"+f.key()+".seed"),root.resolve("submissions/"+f.key()));
        Files.writeString(root.resolve("temporary/seed.pending"),String.join(" ",fields));
        assertThrows(IllegalStateException.class,()->loader.load(settings));
        assertEquals(0,count("accounts"));
        assertTrue(Files.exists(root.resolve("temporary/seed.pending")));
    }

    @Test void unresolvedTransactionKeepsFiles() throws Exception {
        loader.load(settings);
        Path record=root.resolve("seed.receipt");
        String[] fields=Files.readString(record).split(" ");
        try(var connection=db.getDataSource().getConnection();var statement=connection.createStatement()) {
            connection.setAutoCommit(false);
            try(var rows=statement.executeQuery("select pg_current_xact_id()::text")) {
                rows.next();
                fields[3]=rows.getString(1);
            }
            Files.writeString(root.resolve("temporary/seed.pending"),String.join(" ",fields));
            assertThrows(IllegalStateException.class,()->loader.load(settings));
            connection.rollback();
            assertTrue(Files.exists(root.resolve("submissions").resolve(SeedPlan.load().files().get(0).key())));
        }
    }
}
