package vn.edu.ptit.courseproject.academic.rubric;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.TimeZone;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import vn.edu.ptit.courseproject.academic.authentication.domain.AcademicPrincipal;
import vn.edu.ptit.courseproject.academic.contracts.dto.Rubric;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.contracts.query.RubricQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.EnrollmentQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.support.containers.PostgresTestContainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = vn.edu.ptit.courseproject.academic.AcademicTestContext.class,
        properties = {"DEMO_SEED=false", "academic.registration-opener.enabled=false"})
@AutoConfigureMockMvc(print = org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint.NONE)
@ActiveProfiles({"test", "academic-isolated"})
@Testcontainers
class RubricIntegrationTest {
    @Container
    static final PostgreSQLContainer POSTGRES = PostgresTestContainer.create();

    private static final TimeZone ORIGINAL_ZONE = TimeZone.getDefault();

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BCryptPasswordEncoder passwordEncoder;

    @Autowired
    RubricQuery rubricQuery;

    @MockitoBean
    EnrollmentQuery enrollmentQuery;

    Long coordinatorId;
    Long studentInClassId;
    Long studentOutsideId;
    Long classId;

    @BeforeAll
    static void useCanonicalZone() {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
    }

    @AfterAll
    static void restoreZone() {
        TimeZone.setDefault(ORIGINAL_ZONE);
    }

    @DynamicPropertySource
    static void connection(DynamicPropertyRegistry properties) {
        properties.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        properties.add("spring.datasource.username", POSTGRES::getUsername);
        properties.add("spring.datasource.password", POSTGRES::getPassword);
        properties.add("spring.datasource.hikari.connection-init-sql", () -> "SET TIME ZONE 'Asia/Ho_Chi_Minh'");
        properties.add("spring.flyway.url", POSTGRES::getJdbcUrl);
        properties.add("spring.flyway.user", POSTGRES::getUsername);
        properties.add("spring.flyway.password", POSTGRES::getPassword);
    }

    @BeforeEach
    void setup() {
        SecurityContextHolder.clearContext();
        jdbc.execute("""
                TRUNCATE TABLE audit_logs, rubric_criteria, coordinator_assignments, class_lecturers,
                course_classes, courses, semesters, student_profiles, accounts, users RESTART IDENTITY CASCADE
                """);
        OffsetDateTime now = OffsetDateTime.of(2026, 12, 29, 3, 0, 0, 0, ZoneOffset.UTC);
        String hash = passwordEncoder.encode("PassWord#2026");
        Long adminId = insertUser("admin01", "admin01@example.invalid", "Phòng Giáo vụ", UserType.ADMIN, hash);
        coordinatorId = insertUser("gv01", "gv01@example.invalid", "GV Phụ Trách", UserType.LECTURER, hash);
        studentInClassId = insertUser("sv01", "sv01@example.invalid", "SV Trong Lớp", UserType.STUDENT, hash);
        studentOutsideId = insertUser("sv02", "sv02@example.invalid", "SV Ngoài Lớp", UserType.STUDENT, hash);

        Long semId = jdbc.queryForObject(
                "INSERT INTO semesters(code, name, starts_on, ends_on, created_at, updated_at) VALUES ('HK1', 'HK1', DATE '2026-09-01', DATE '2026-12-31', ?, ?) RETURNING id",
                Long.class, now, now);
        Long courseId = jdbc.queryForObject(
                "INSERT INTO courses(code, name, active, created_at, updated_at) VALUES ('INT1416', 'PTTK', true, ?, ?) RETURNING id",
                Long.class, now, now);
        classId = jdbc.queryForObject(
                "INSERT INTO course_classes(course_id, semester_id, code, min_members, max_members, status, resend_duration, created_at, updated_at) VALUES (?, ?, 'L01', 2, 3, 'PREPARING', interval '48 hours', ?, ?) RETURNING id",
                Long.class, courseId, semId, now, now);
        jdbc.update("INSERT INTO class_lecturers(class_id, lecturer_id, is_active, max_supervised_groups, created_at, updated_at) VALUES (?, ?, true, 10, ?, ?)",
                classId, coordinatorId, now, now);
        jdbc.update("INSERT INTO coordinator_assignments(class_id, lecturer_id, assigned_by, started_at, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?)",
                classId, coordinatorId, adminId, now, now, now);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void uc037Uc070At10_1At13_4At18_2At18_9ConfiguresViewsAndLocksRubric() throws Exception {
        MockHttpSession coordSession = sessionFor(coordinatorId, "gv01", UserType.LECTURER);
        MockHttpSession inClassStudent = sessionFor(studentInClassId, "sv01", UserType.STUDENT);
        MockHttpSession outClassStudent = sessionFor(studentOutsideId, "sv02", UserType.STUDENT);

        when(enrollmentQuery.isInScope(classId, studentInClassId)).thenReturn(true);
        when(enrollmentQuery.isInScope(classId, studentOutsideId)).thenReturn(false);

        // AT10.1: Reject zero weight or sum != 100
        mvc.perform(post("/classes/" + classId + "/rubric").session(coordSession).with(csrf())
                        .param("progressWeight", "0")
                        .param("productWeight", "50")
                        .param("reportWeight", "50"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/classes/" + classId + "/rubric").session(coordSession).with(csrf())
                        .param("progressWeight", "20")
                        .param("productWeight", "50")
                        .param("reportWeight", "20"))
                .andExpect(status().isBadRequest());

        // UC-037: Coordinator configures valid 20/50/30 rubric
        mvc.perform(post("/classes/" + classId + "/rubric").session(coordSession).with(csrf())
                        .param("progressWeight", "20")
                        .param("productWeight", "50")
                        .param("reportWeight", "30"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/classes/" + classId + "/rubric"));

        // AT13.4: Student outside class cannot view; student in class cannot modify
        mvc.perform(get("/classes/" + classId + "/rubric").session(outClassStudent))
                .andExpect(status().isForbidden());
        mvc.perform(post("/classes/" + classId + "/rubric").session(inClassStudent).with(csrf())
                        .param("progressWeight", "30")
                        .param("productWeight", "40")
                        .param("reportWeight", "30"))
                .andExpect(status().isForbidden());

        // AT18.9: Student in class views unlocked rubric before having a group
        mvc.perform(get("/classes/" + classId + "/rubric").session(inClassStudent))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Tiến độ")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("50%")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Đang cấu hình")));

        // RubricQuery: getLockedRubric rejects before lock
        setAuth(coordinatorId, "gv01", UserType.LECTURER);
        assertThat(rubricQuery.getRubric(classId).criteria()).hasSize(3);
        assertThatThrownBy(() -> rubricQuery.getLockedRubric(classId))
                .isInstanceOf(ContractException.class)
                .extracting("code").isEqualTo(ErrorCode.INVALID_STATE);

        // Lock class via registration_actual_open_at + rubric_locked_at
        OffsetDateTime lockTs = OffsetDateTime.of(2026, 12, 30, 1, 0, 0, 0, ZoneOffset.UTC);
        jdbc.update("UPDATE course_classes SET registration_actual_open_at = ?, rubric_locked_at = ? WHERE id = ?",
                lockTs, lockTs, classId);

        // AT18.2: Coordinator cannot edit locked rubric
        mvc.perform(post("/classes/" + classId + "/rubric").session(coordSession).with(csrf())
                        .param("progressWeight", "30")
                        .param("productWeight", "40")
                        .param("reportWeight", "30"))
                .andExpect(status().isConflict());

        // AT18.9: Student sees locked status, and getLockedRubric returns valid Rubric
        mvc.perform(get("/classes/" + classId + "/rubric").session(inClassStudent))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Đã khóa")));

        setAuth(coordinatorId, "gv01", UserType.LECTURER);
        Rubric locked = rubricQuery.getLockedRubric(classId);
        assertThat(locked.lockedAt()).isNotNull();
        assertThat(locked.criteria()).extracting("weightPercent")
                .containsExactly(new BigDecimal("20"), new BigDecimal("50"), new BigDecimal("30"));
    }

    @Test
    void inactiveLecturerCannotReadClassRubric() throws Exception {
        jdbc.update("UPDATE coordinator_assignments SET ended_at = started_at WHERE class_id = ?", classId);
        jdbc.update("UPDATE class_lecturers SET is_active = false WHERE class_id = ?", classId);
        mvc.perform(get("/classes/" + classId + "/rubric").session(sessionFor(coordinatorId, "gv01", UserType.LECTURER)))
                .andExpect(status().isForbidden());
        setAuth(coordinatorId, "gv01", UserType.LECTURER);
        assertThatThrownBy(() -> rubricQuery.getRubric(classId)).isInstanceOf(ContractException.class)
                .extracting("code").isEqualTo(ErrorCode.ACCESS_DENIED);
        assertThatThrownBy(() -> rubricQuery.getLockedRubric(classId)).isInstanceOf(ContractException.class)
                .extracting("code").isEqualTo(ErrorCode.ACCESS_DENIED);
    }

    @Test
    void coordinatorLosingRoleWhileWaitingForClassLockCannotWrite(
            @Autowired org.springframework.transaction.PlatformTransactionManager tx) throws Exception {
        var executor = java.util.concurrent.Executors.newSingleThreadExecutor();
        try {
            var result = new org.springframework.transaction.support.TransactionTemplate(tx).execute(status -> {
                jdbc.queryForObject("SELECT id FROM course_classes WHERE id = ? FOR UPDATE", Long.class, classId);
                jdbc.update("UPDATE coordinator_assignments SET ended_at = started_at WHERE class_id = ?", classId);
                var pending = executor.submit(() -> mvc.perform(post("/classes/" + classId + "/rubric")
                                .session(sessionFor(coordinatorId, "gv01", UserType.LECTURER)).with(csrf())
                                .param("progressWeight", "20").param("productWeight", "50").param("reportWeight", "30"))
                        .andReturn().getResponse().getStatus());
                long deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(10);
                while (!Boolean.TRUE.equals(jdbc.queryForObject("""
                        SELECT EXISTS (SELECT 1 FROM pg_locks
                          WHERE NOT granted AND pg_backend_pid() = ANY(pg_blocking_pids(pid)))
                        """, Boolean.class))) {
                    if (pending.isDone() || System.nanoTime() > deadline) {
                        throw new AssertionError("Yêu cầu không chờ khóa lớp");
                    }
                    java.util.concurrent.locks.LockSupport.parkNanos(20_000_000L);
                }
                return pending;
            });
            assertThat(result.get(10, java.util.concurrent.TimeUnit.SECONDS)).isEqualTo(403);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM rubric_criteria WHERE class_id = ?",
                    Integer.class, classId)).isZero();
        } finally {
            executor.shutdownNow();
        }
    }

    private Long insertUser(String username, String email, String fullName, UserType userType, String hash) {
        OffsetDateTime now = OffsetDateTime.of(2026, 12, 29, 3, 0, 0, 0, ZoneOffset.UTC);
        Long id = jdbc.queryForObject(
                "INSERT INTO users(email, full_name, user_type, created_at, updated_at) VALUES (?, ?, ?, ?, ?) RETURNING id",
                Long.class, email, fullName, userType.name(), now, now);
        jdbc.update(
                "INSERT INTO accounts(user_id, username, password_hash, must_change_password, credentials_version, enabled, created_at, updated_at) VALUES (?, ?, ?, false, 1, true, ?, ?)",
                id, username, hash, now, now);
        return id;
    }

    private static void setAuth(Long userId, String username, UserType userType) {
        SecurityContextHolder.setContext(new SecurityContextImpl(
                UsernamePasswordAuthenticationToken.authenticated(
                        new AcademicPrincipal(userId, username, userType, 1, false),
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + userType.name())))));
    }

    private static MockHttpSession sessionFor(Long userId, String username, UserType userType) {
        var principal = new AcademicPrincipal(userId, username, userType, 1, false);
        var auth = UsernamePasswordAuthenticationToken.authenticated(
                principal, null, List.of(new SimpleGrantedAuthority("ROLE_" + userType.name())));
        var session = new MockHttpSession();
        session.setAttribute("SPRING_SECURITY_CONTEXT", new SecurityContextImpl(auth));
        return session;
    }
}
