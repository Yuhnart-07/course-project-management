package vn.edu.ptit.courseproject.academic.courseclass;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.TimeZone;
import org.junit.jupiter.api.AfterAll;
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
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import vn.edu.ptit.courseproject.academic.authentication.domain.AcademicPrincipal;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.support.containers.PostgresTestContainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = vn.edu.ptit.courseproject.academic.AcademicTestContext.class,
        properties = {"DEMO_SEED=false", "academic.registration-opener.enabled=false"})
@AutoConfigureMockMvc(print = org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint.NONE)
@ActiveProfiles({"test", "academic-isolated"})
@Testcontainers
class CatalogAndClassIntegrationTest {
    @Container
    static final PostgreSQLContainer POSTGRES = PostgresTestContainer.create();

    private static final TimeZone ORIGINAL_ZONE = TimeZone.getDefault();

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BCryptPasswordEncoder passwordEncoder;

    Long adminId;
    Long lecturerId;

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
        jdbc.execute("TRUNCATE TABLE audit_logs, course_classes, courses, semesters, student_profiles, accounts, users RESTART IDENTITY CASCADE");
        String hash = passwordEncoder.encode("AdminPass#2026");
        adminId = insertUser("admin01", "admin01@example.invalid", "Phòng Giáo vụ", UserType.ADMIN, hash);
        lecturerId = insertUser("gv01", "gv01@example.invalid", "Giảng viên Một", UserType.LECTURER, hash);
    }

    @Test
    void uc007ToUc009ManagesSemestersCoursesAndClassesAndBlocksClosedClassWrites() throws Exception {
        MockHttpSession adminSession = sessionFor(adminId, "admin01", UserType.ADMIN);

        // UC-007: Reject invalid semester date range
        mvc.perform(post("/admin/semesters").session(adminSession).with(csrf())
                        .param("code", "HK1-2627")
                        .param("name", "Học kỳ 1")
                        .param("startsOn", "2026-09-01")
                        .param("endsOn", "2026-09-01"))
                .andExpect(status().isBadRequest());

        // UC-007: Create semester
        mvc.perform(post("/admin/semesters").session(adminSession).with(csrf())
                        .param("code", "HK1-2627")
                        .param("name", "Học kỳ 1 năm 2026-2027")
                        .param("startsOn", "2026-09-01")
                        .param("endsOn", "2026-12-31"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/semesters"));
        Long semesterId = jdbc.queryForObject("SELECT id FROM semesters WHERE code = 'HK1-2627'", Long.class);

        mvc.perform(post("/admin/semesters/" + semesterId).session(adminSession).with(csrf())
                        .param("code", "HK1-2627").param("name", "Học kỳ 1 năm 2026-2027")
                        .param("startsOn", "2026-09-02").param("endsOn", "2026-12-30"))
                .andExpect(status().is3xxRedirection());
        assertThat(jdbc.queryForObject("""
                SELECT concat_ws('/', details #>> '{before,startsOn}', details #>> '{before,endsOn}',
                                 details #>> '{after,startsOn}', details #>> '{after,endsOn}')
                FROM audit_logs WHERE action = 'UPDATE_SEMESTER'
                """, String.class)).isEqualTo("2026-09-01/2026-12-31/2026-09-02/2026-12-30");

        // UC-008: Create course, deactivate, verify inactive course rejected for new class, then reactivate
        mvc.perform(post("/admin/courses").session(adminSession).with(csrf())
                        .param("code", "INT1416")
                        .param("name", "Phân tích thiết kế HTTT"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/courses"));
        Long courseId = jdbc.queryForObject("SELECT id FROM courses WHERE code = 'INT1416'", Long.class);

        mvc.perform(post("/admin/courses/" + courseId + "/deactivate").session(adminSession).with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertThat(jdbc.queryForObject("SELECT active FROM courses WHERE id = ?", Boolean.class, courseId)).isFalse();

        mvc.perform(post("/admin/classes").session(adminSession).with(csrf())
                        .param("code", "D23CQCN01-N01")
                        .param("courseId", courseId.toString())
                        .param("semesterId", semesterId.toString()))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/admin/courses/" + courseId + "/activate").session(adminSession).with(csrf()))
                .andExpect(status().is3xxRedirection());

        // UC-009: Create class in PREPARING state
        mvc.perform(post("/admin/classes").session(adminSession).with(csrf())
                        .param("code", "D23CQCN01-N01")
                        .param("courseId", courseId.toString())
                        .param("semesterId", semesterId.toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/classes"));

        Long classId = jdbc.queryForObject("SELECT id FROM course_classes WHERE code = 'D23CQCN01-N01'", Long.class);
        assertThat(jdbc.queryForObject("""
                select c.plan_starts_at = (s.starts_on::timestamp at time zone 'Asia/Ho_Chi_Minh')
                   and c.plan_ends_at = ((s.ends_on + 1)::timestamp at time zone 'Asia/Ho_Chi_Minh') - interval '1 millisecond'
                from course_classes c join semesters s on s.id=c.semester_id where c.id=?
                """, Boolean.class, classId)).isTrue();
        assertThat(jdbc.queryForObject("SELECT status FROM course_classes WHERE id = ?", String.class, classId))
                .isEqualTo("PREPARING");

        // Update class in PREPARING state
        mvc.perform(post("/admin/classes/" + classId).session(adminSession).with(csrf())
                        .param("code", "D23CQCN01-N02")
                        .param("courseId", courseId.toString())
                        .param("semesterId", semesterId.toString()))
                .andExpect(status().is3xxRedirection());

        // Transition class to CLOSED and verify writes are rejected with 409 INVALID_STATE (BR21, BR25)
        OffsetDateTime t = OffsetDateTime.of(2026, 10, 1, 0, 0, 0, 0, ZoneOffset.UTC);
        jdbc.update("""
                UPDATE course_classes
                SET status = 'CLOSED',
                    active_at = ?,
                    registration_opens_at = ?,
                    registration_due_at = ?,
                    resubmission_due_at = ?,
                    review_due_at = ?,
                    registration_actual_open_at = ?,
                    rubric_locked_at = ?,
                    closed_at = ?
                WHERE id = ?
                """,
                t, t, t.plusDays(5), t.plusDays(7), t.plusDays(10), t, t, t.plusDays(30), classId);

        mvc.perform(get("/admin/classes/" + classId + "/edit").session(adminSession))
                .andExpect(status().isConflict());
        mvc.perform(post("/admin/classes/" + classId).session(adminSession).with(csrf())
                        .param("code", "SHOULD-FAIL")
                        .param("courseId", courseId.toString())
                        .param("semesterId", semesterId.toString()))
                .andExpect(status().isConflict());

        // Non-admin blocked
        MockHttpSession lecturerSession = sessionFor(lecturerId, "gv01", UserType.LECTURER);
        mvc.perform(get("/admin/semesters").session(lecturerSession)).andExpect(status().isForbidden());
        mvc.perform(get("/admin/courses").session(lecturerSession)).andExpect(status().isForbidden());
        mvc.perform(get("/admin/classes").session(lecturerSession)).andExpect(status().isForbidden());

        // Audit logs recorded for all mutations
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM audit_logs", Integer.class)).isGreaterThanOrEqualTo(6);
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
