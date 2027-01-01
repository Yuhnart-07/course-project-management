package vn.edu.ptit.courseproject.academic.account;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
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
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import vn.edu.ptit.courseproject.academic.authentication.domain.AcademicPrincipal;
import vn.edu.ptit.courseproject.academic.contracts.dto.AccountSummary;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.contracts.query.AccountQuery;
import vn.edu.ptit.courseproject.support.containers.PostgresTestContainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = vn.edu.ptit.courseproject.academic.AcademicTestContext.class,
        properties = {"DEMO_SEED=false", "academic.registration-opener.enabled=false"})
@AutoConfigureMockMvc(print = org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint.NONE)
@ActiveProfiles({"test", "academic-isolated"})
@Testcontainers
class AccountManagementIntegrationTest {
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
    AccountQuery accountQuery;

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
        SecurityContextHolder.clearContext();
        jdbc.execute("TRUNCATE TABLE audit_logs, student_profiles, accounts, users RESTART IDENTITY CASCADE");
        String hash = passwordEncoder.encode("AdminPass#2026");
        adminId = insertUser("admin01", "admin01@example.invalid", "Phòng Giáo vụ", UserType.ADMIN, hash);
        lecturerId = insertUser("gv01", "gv01@example.invalid", "Giảng viên Một", UserType.LECTURER, hash);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void uc005AndUc006CreateUpdateLockAndResetTemporaryPasswordWithAuditAndSessionInvalidation() throws Exception {
        MockHttpSession adminSession = sessionFor(adminId, "admin01", UserType.ADMIN, 1);

        // Create STUDENT account
        var createResult = mvc.perform(post("/admin/accounts").session(adminSession).with(csrf())
                        .param("username", "sv200")
                        .param("email", "sv200@example.invalid")
                        .param("fullName", "Trần Thảo Nhi")
                        .param("userType", "STUDENT")
                        .param("studentCode", " n23dccn180 "))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/accounts"))
                .andExpect(flash().attributeExists("issuedTemporaryPassword"))
                .andReturn();

        String issuedTempPassword = (String) createResult.getFlashMap().get("issuedTemporaryPassword");
        assertThat(issuedTempPassword).isNotBlank();
        Long studentId = jdbc.queryForObject("SELECT user_id FROM accounts WHERE username = 'sv200'", Long.class);
        assertThat(studentId).isNotNull();
        assertThat(jdbc.queryForObject("SELECT student_code FROM student_profiles WHERE user_id = ?", String.class, studentId))
                .isEqualTo("N23DCCN180");

        // Ensure plaintext temporary password is never stored in audit_logs
        List<String> auditDetails = jdbc.queryForList("SELECT COALESCE(details::text, '') FROM audit_logs", String.class);
        assertThat(auditDetails).noneMatch(d -> d.contains(issuedTempPassword));

        // Duplicate username, email, and student_code are rejected with 400
        String dupHtml = mvc.perform(post("/admin/accounts").session(adminSession).with(csrf())
                        .param("username", "sv200")
                        .param("email", "sv200@example.invalid")
                        .param("fullName", "Trùng")
                        .param("userType", "STUDENT")
                        .param("studentCode", " n23dccn180 "))
                .andExpect(status().isBadRequest())
                .andReturn().getResponse().getContentAsString();
        assertThat(dupHtml).contains("href=\"#username\"", "href=\"#email\"", "href=\"#studentCode\"");

        // Update account
        mvc.perform(post("/admin/accounts/" + studentId).session(adminSession).with(csrf())
                        .param("email", "sv200.new@example.invalid")
                        .param("fullName", "Trần Thảo Nhi Cập Nhật")
                        .param("studentCode", " n23dccn180 "))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/accounts"));

        for (String invalid : List.of("", "S".repeat(31))) {
            mvc.perform(post("/admin/accounts/" + studentId).session(adminSession).with(csrf())
                            .param("email", "sv200.new@example.invalid").param("fullName", "Sinh viên")
                            .param("studentCode", invalid)).andExpect(status().isBadRequest());
        }
        mvc.perform(post("/admin/accounts/" + studentId).session(adminSession).with(csrf())
                        .param("email", "sv200.new@example.invalid").param("fullName", "Sinh viên")
                        .param("studentCode", "s".repeat(30))).andExpect(status().is3xxRedirection());
        assertThat(jdbc.queryForObject("SELECT student_code FROM student_profiles WHERE user_id = ?", String.class, studentId))
                .isEqualTo("S".repeat(30));
        var html = mvc.perform(get("/admin/accounts").session(adminSession)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(html).contains("data-confirm=\"lock-" + studentId + "\"", "id=\"lock-" + studentId + "\"",
                "data-confirm=\"reset-" + studentId + "\"").doesNotContain("onsubmit=");

        // Lock lecturer and verify active session is immediately invalidated
        MockHttpSession lecturerSession = sessionFor(lecturerId, "gv01", UserType.LECTURER, 1);
        mvc.perform(get("/profile").session(lecturerSession)).andExpect(status().isOk());

        mvc.perform(post("/admin/accounts/" + lecturerId + "/lock").session(adminSession).with(csrf()))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/profile").session(lecturerSession)).andExpect(status().isForbidden());

        // Unlock lecturer
        mvc.perform(post("/admin/accounts/" + lecturerId + "/unlock").session(adminSession).with(csrf()))
                .andExpect(status().is3xxRedirection());

        // UC-006: Reset temporary password invalidates old session and sets must_change_password = true
        var resetResult = mvc.perform(post("/admin/accounts/" + lecturerId + "/reset-password")
                        .session(adminSession).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("issuedTemporaryPassword"))
                .andReturn();
        String resetTemp = (String) resetResult.getFlashMap().get("issuedTemporaryPassword");
        assertThat(resetTemp).isNotBlank();
        assertThat(jdbc.queryForObject("SELECT must_change_password FROM accounts WHERE user_id = ?", Boolean.class, lecturerId))
                .isTrue();
        assertThat(passwordEncoder.matches(resetTemp,
                jdbc.queryForObject("SELECT password_hash FROM accounts WHERE user_id = ?", String.class, lecturerId)))
                .isTrue();
        // Old session with version 1 is rejected
        mvc.perform(get("/profile").session(lecturerSession)).andExpect(status().isForbidden());
        // Never logged in plaintext
        List<String> allAuditDetails = jdbc.queryForList("SELECT COALESCE(details::text, '') FROM audit_logs", String.class);
        assertThat(allAuditDetails).noneMatch(d -> d.contains(resetTemp));

        // Admin cannot lock themselves or reset own temporary password (C-01)
        mvc.perform(post("/admin/accounts/" + adminId + "/lock").session(adminSession).with(csrf()))
                .andExpect(status().isConflict());
        mvc.perform(post("/admin/accounts/" + adminId + "/reset-password").session(adminSession).with(csrf()))
                .andExpect(status().isConflict());

        // M-05: Admin cannot reset password of locked account
        mvc.perform(post("/admin/accounts/" + lecturerId + "/lock").session(adminSession).with(csrf()))
                .andExpect(status().is3xxRedirection());
        mvc.perform(post("/admin/accounts/" + lecturerId + "/reset-password").session(adminSession).with(csrf()))
                .andExpect(status().isConflict());
        mvc.perform(post("/admin/accounts/" + lecturerId + "/unlock").session(adminSession).with(csrf()))
                .andExpect(status().is3xxRedirection());

        // M-02: Huge page offset does not overflow
        mvc.perform(get("/admin/accounts").param("page", "999999999").session(adminSession))
                .andExpect(status().isOk());
    }

    @Test
    void enforcesAdminAuthorizationBeforeValidationAndExposesSafeAccountQuery() throws Exception {
        MockHttpSession lecturerSession = sessionFor(lecturerId, "gv01", UserType.LECTURER, 1);

        // Non-admin rejected BEFORE field validation or path variable binding (H-04)
        String denied = mvc.perform(post("/admin/accounts").session(lecturerSession).with(csrf())
                        .param("username", "")
                        .param("email", "bad"))
                .andExpect(status().isForbidden())
                .andReturn().getResponse().getContentAsString();
        assertThat(denied).doesNotContain("Vui lòng nhập tên đăng nhập");

        mvc.perform(get("/admin/accounts/not-a-number/edit").session(lecturerSession))
                .andExpect(status().isForbidden());

        // AccountQuery returns sanitized AccountSummary
        SecurityContextHolder.setContext(new SecurityContextImpl(
                UsernamePasswordAuthenticationToken.authenticated(
                        new AcademicPrincipal(adminId, "admin01", UserType.ADMIN, 1, false),
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_ADMIN")))));
        AccountSummary summary = accountQuery.getAccount(lecturerId);
        assertThat(summary.userId()).isEqualTo(lecturerId);
        assertThat(summary.fullName()).isEqualTo("Giảng viên Một");
        assertThat(summary.userType()).isEqualTo(UserType.LECTURER);
        assertThat(summary.enabled()).isTrue();
        assertThat(accountQuery.getAccounts(Set.of(adminId, lecturerId))).hasSize(2);
        assertThat(accountQuery.isAccountEnabled(lecturerId)).isTrue();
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

    private static MockHttpSession sessionFor(Long userId, String username, UserType userType, int version) {
        var principal = new AcademicPrincipal(userId, username, userType, version, false);
        var auth = UsernamePasswordAuthenticationToken.authenticated(
                principal, null, List.of(new SimpleGrantedAuthority("ROLE_" + userType.name())));
        var session = new MockHttpSession();
        session.setAttribute("SPRING_SECURITY_CONTEXT", new SecurityContextImpl(auth));
        return session;
    }
}
