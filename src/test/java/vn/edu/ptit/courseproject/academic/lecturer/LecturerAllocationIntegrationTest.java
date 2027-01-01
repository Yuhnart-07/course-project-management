package vn.edu.ptit.courseproject.academic.lecturer;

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
import vn.edu.ptit.courseproject.academic.contracts.dto.Eligibility;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.contracts.query.LecturerQuery;
import vn.edu.ptit.courseproject.registration.contracts.dto.CapacitySummary;
import vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery;
import vn.edu.ptit.courseproject.support.containers.PostgresTestContainer;

import static org.assertj.core.api.Assertions.assertThat;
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
class LecturerAllocationIntegrationTest {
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
    LecturerQuery lecturerQuery;

    @MockitoBean
    AssignmentQuery assignmentQuery;

    Long adminId;
    Long lecturer1Id;
    Long lecturer2Id;
    Long studentId;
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
                TRUNCATE TABLE audit_logs, supervisor_assignments, projects, topics, student_groups,
                class_students, coordinator_assignments, class_lecturers, course_classes, courses,
                semesters, student_profiles, accounts, users RESTART IDENTITY CASCADE
                """);
        OffsetDateTime now = OffsetDateTime.of(2026, 12, 29, 3, 0, 0, 0, ZoneOffset.UTC);
        String hash = passwordEncoder.encode("AdminPass#2026");
        adminId = insertUser("admin01", "admin01@example.invalid", "Phòng Giáo vụ", UserType.ADMIN, hash);
        lecturer1Id = insertUser("gv01", "gv01@example.invalid", "Giảng viên Một", UserType.LECTURER, hash);
        lecturer2Id = insertUser("gv02", "gv02@example.invalid", "Giảng viên Hai", UserType.LECTURER, hash);
        studentId = insertUser("sv01", "sv01@example.invalid", "Sinh viên Một", UserType.STUDENT, hash);
        jdbc.update("INSERT INTO student_profiles(user_id, student_code, created_at, updated_at) VALUES (?, 'N23DCCN001', ?, ?)",
                studentId, now, now);

        Long semesterId = jdbc.queryForObject(
                "INSERT INTO semesters(code, name, starts_on, ends_on, created_at, updated_at) VALUES ('HK1', 'HK1', DATE '2026-09-01', DATE '2026-12-31', ?, ?) RETURNING id",
                Long.class, now, now);
        Long courseId = jdbc.queryForObject(
                "INSERT INTO courses(code, name, active, created_at, updated_at) VALUES ('INT1416', 'PTTK HTTT', true, ?, ?) RETURNING id",
                Long.class, now, now);
        classId = jdbc.queryForObject(
                "INSERT INTO course_classes(course_id, semester_id, code, min_members, max_members, status, resend_duration, created_at, updated_at) VALUES (?, ?, 'L01', 2, 3, 'PREPARING', interval '48 hours', ?, ?) RETURNING id",
                Long.class, courseId, semesterId, now, now);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void uc011At18_1AndAt18_3AssignsAndReplacesCoordinatorWhilePreservingSupervisorAssignments() throws Exception {
        MockHttpSession adminSession = sessionFor(adminId, "admin01", UserType.ADMIN);

        // Allocate both lecturers to class
        mvc.perform(post("/admin/classes/" + classId + "/lecturers").session(adminSession).with(csrf())
                        .param("lecturerId", lecturer1Id.toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/classes/" + classId + "/lecturers"));
        mvc.perform(post("/admin/classes/" + classId + "/lecturers").session(adminSession).with(csrf())
                        .param("lecturerId", lecturer2Id.toString()))
                .andExpect(status().is3xxRedirection());

        // Assign lecturer 1 as coordinator
        mvc.perform(post("/admin/classes/" + classId + "/coordinator").session(adminSession).with(csrf())
                        .param("lecturerId", lecturer1Id.toString()))
                .andExpect(status().is3xxRedirection());

        // AT18.1: Re-assigning the already-active coordinator is rejected (max 1 active coordinator)
        mvc.perform(post("/admin/classes/" + classId + "/coordinator").session(adminSession).with(csrf())
                        .param("lecturerId", lecturer1Id.toString()))
                .andExpect(status().isConflict());

        // Seed an active supervisor_assignment for lecturer 1 to verify AT18.3 preservation
        OffsetDateTime now = OffsetDateTime.of(2026, 12, 29, 4, 0, 0, 0, ZoneOffset.UTC);
        jdbc.update("INSERT INTO class_students(class_id, student_id, in_scope, created_at, updated_at) VALUES (?, ?, true, ?, ?)",
                classId, studentId, now, now);
        Long groupId = jdbc.queryForObject(
                "INSERT INTO student_groups(class_id, name, leader_id, created_at, updated_at) VALUES (?, 'Nhóm 1', ?, ?, ?) RETURNING id",
                Long.class, classId, studentId, now, now);
        Long projectId = jdbc.queryForObject(
                "INSERT INTO projects(group_id, status, version, created_at, updated_at) VALUES (?, 'DRAFT', 0, ?, ?) RETURNING id",
                Long.class, groupId, now, now);
        Long supAssignId = jdbc.queryForObject(
                "INSERT INTO supervisor_assignments(project_id, lecturer_id, assigned_by, started_at, ended_at, created_at, updated_at) VALUES (?, ?, ?, ?, NULL, ?, ?) RETURNING id",
                Long.class, projectId, lecturer1Id, adminId, now, now, now);

        // AT18.3: Replace coordinator from lecturer 1 to lecturer 2
        mvc.perform(post("/admin/classes/" + classId + "/coordinator").session(adminSession).with(csrf())
                        .param("lecturerId", lecturer2Id.toString()))
                .andExpect(status().is3xxRedirection());

        // Verify exactly 1 active coordinator assignment and 1 ended assignment in history
        assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM coordinator_assignments WHERE class_id = ? AND ended_at IS NULL",
                Integer.class, classId)).isOne();
        assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM coordinator_assignments WHERE class_id = ? AND ended_at IS NOT NULL",
                Integer.class, classId)).isOne();
        // Verify supervisor_assignment for lecturer 1 is preserved untouched
        assertThat(jdbc.queryForObject(
                "SELECT ended_at FROM supervisor_assignments WHERE id = ?",
                OffsetDateTime.class, supAssignId)).isNull();

        // Verify LecturerQuery contract
        SecurityContextHolder.setContext(new SecurityContextImpl(
                UsernamePasswordAuthenticationToken.authenticated(
                        new AcademicPrincipal(adminId, "admin01", UserType.ADMIN, 1, false),
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_ADMIN")))));
        assertThat(lecturerQuery.getCoordinator(classId)).isPresent()
                .get().extracting("lecturerId").isEqualTo(lecturer2Id);
        assertThat(lecturerQuery.isCurrentCoordinator(classId, lecturer1Id)).isFalse();
        assertThat(lecturerQuery.isCurrentCoordinator(classId, lecturer2Id)).isTrue();
        assertThat(lecturerQuery.getClassLecturers(classId)).hasSize(2);
        assertThat(lecturerQuery.getLecturerEligibility(classId, lecturer1Id))
                .isEqualTo(new Eligibility(true, true, 10));

        // AT06.6: Locked lecturer reflects enabled=false in eligibility
        jdbc.update("UPDATE accounts SET enabled = false WHERE user_id = ?", lecturer1Id);
        assertThat(lecturerQuery.getLecturerEligibility(classId, lecturer1Id))
                .isEqualTo(new Eligibility(true, false, 10));
    }

    @Test
    void uc057CoordinationDisplaysCapacitySummaryAndWarningsFromRegistrationContract() throws Exception {
        MockHttpSession adminSession = sessionFor(adminId, "admin01", UserType.ADMIN);
        when(assignmentQuery.getCapacitySummary(classId)).thenReturn(
                new CapacitySummary(15, 20, 10, 3, List.of("Thiếu nguồn lực hướng dẫn so với số nhóm tối thiểu.")));

        mvc.perform(post("/admin/classes/" + classId + "/lecturers").session(adminSession).with(csrf())
                        .param("lecturerId", lecturer1Id.toString()))
                .andExpect(status().is3xxRedirection());

        mvc.perform(get("/admin/classes/" + classId + "/lecturers").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Thiếu nguồn lực hướng dẫn")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("15 – 20")));

        mvc.perform(get("/admin/coordination").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("3 chờ · 10 suất trống")));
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

    private static MockHttpSession sessionFor(Long userId, String username, UserType userType) {
        var principal = new AcademicPrincipal(userId, username, userType, 1, false);
        var auth = UsernamePasswordAuthenticationToken.authenticated(
                principal, null, List.of(new SimpleGrantedAuthority("ROLE_" + userType.name())));
        var session = new MockHttpSession();
        session.setAttribute("SPRING_SECURITY_CONTEXT", new SecurityContextImpl(auth));
        return session;
    }
}
