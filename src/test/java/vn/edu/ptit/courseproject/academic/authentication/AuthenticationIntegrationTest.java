package vn.edu.ptit.courseproject.academic.authentication;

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
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.validation.BeanPropertyBindingResult;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import vn.edu.ptit.courseproject.academic.authentication.application.AuthenticationService;
import vn.edu.ptit.courseproject.academic.authentication.domain.AcademicPrincipal;
import vn.edu.ptit.courseproject.academic.authentication.presentation.AuthenticationController;
import vn.edu.ptit.courseproject.academic.authentication.presentation.form.LoginForm;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.support.containers.PostgresTestContainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "DEMO_SEED=false")
@AutoConfigureMockMvc(print = org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint.NONE)
@ActiveProfiles("test")
@Testcontainers
class AuthenticationIntegrationTest {
    @Container
    static final PostgreSQLContainer POSTGRES = PostgresTestContainer.create();

    private static final TimeZone ORIGINAL_ZONE = TimeZone.getDefault();
    private static final String INITIAL_PASSWORD = "Password#2026";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BCryptPasswordEncoder passwordEncoder;

    @Autowired
    AuthenticationService authenticationService;

    @Autowired
    AuthenticationController authenticationController;

    Long studentId;
    Long temporaryUserId;
    Long lockedUserId;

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
        jdbc.execute("TRUNCATE TABLE audit_logs, student_profiles, accounts, users RESTART IDENTITY CASCADE");
        String hash = passwordEncoder.encode(INITIAL_PASSWORD);
        studentId = insertUser("sv01", "sv01@example.invalid", "Nguyễn <script>alert(1)</script> An",
                UserType.STUDENT, "N23DCCN180", hash, false, true);
        temporaryUserId = insertUser("sv09", "sv09@example.invalid", "Trần Tạm Thời",
                UserType.STUDENT, "N23DCCN189", hash, true, true);
        lockedUserId = insertUser("sv10", "sv10@example.invalid", "Lê Bị Khóa",
                UserType.STUDENT, "N23DCCN190", hash, false, false);
    }

    @Test
    void uc001LoginAuthenticatesNormalTemporaryAndRejectsInvalidOrLocked() {
        var normal = authenticationService.authenticate("sv01", INITIAL_PASSWORD);
        assertThat(normal.authenticated()).isTrue();
        assertThat(normal.mustChangePassword()).isFalse();
        assertThat(normal.principal()).isNotNull();
        assertThat(normal.principal().userId()).isEqualTo(studentId);

        // H-03: Case-insensitive username login
        var upperCase = authenticationService.authenticate("SV01", INITIAL_PASSWORD);
        assertThat(upperCase.authenticated()).isTrue();
        assertThat(upperCase.principal()).isNotNull();
        assertThat(upperCase.principal().userId()).isEqualTo(studentId);

        var temporary = authenticationService.authenticate("sv09", INITIAL_PASSWORD);
        assertThat(temporary.authenticated()).isTrue();
        assertThat(temporary.mustChangePassword()).isTrue();

        assertThat(authenticationService.authenticate("sv01", "WrongPass#123").authenticated()).isFalse();
        assertThat(authenticationService.authenticate("unknown", INITIAL_PASSWORD).authenticated()).isFalse();
        assertThat(authenticationService.authenticate("sv10", INITIAL_PASSWORD).authenticated()).isFalse();
        assertThat(authenticationService.authenticate("sv01", "a".repeat(73)).authenticated()).isFalse();

        // Controller login flow for normal user, temporary password user, and failed login
        var normalRequest = new MockHttpServletRequest("POST", "/login");
        var normalResponse = new MockHttpServletResponse();
        var normalModel = new ExtendedModelMap();
        var normalForm = new LoginForm("sv01", INITIAL_PASSWORD);
        String normalView = authenticationController.login(
                normalForm,
                new BeanPropertyBindingResult(normalForm, "loginForm"),
                normalRequest,
                normalResponse,
                normalModel);
        assertThat(normalView).isEqualTo("redirect:/dashboard");
        assertThat(normalRequest.getSession(false)).isNotNull();

        var tempRequest = new MockHttpServletRequest("POST", "/login");
        var tempResponse = new MockHttpServletResponse();
        var tempForm = new LoginForm("sv09", INITIAL_PASSWORD);
        String tempView = authenticationController.login(
                tempForm,
                new BeanPropertyBindingResult(tempForm, "loginForm"),
                tempRequest,
                tempResponse,
                new ExtendedModelMap());
        assertThat(tempView).isEqualTo("redirect:/change-password");

        var failRequest = new MockHttpServletRequest("POST", "/login");
        var failResponse = new MockHttpServletResponse();
        var failModel = new ExtendedModelMap();
        var failForm = new LoginForm("sv10", INITIAL_PASSWORD);
        String failView = authenticationController.login(
                failForm,
                new BeanPropertyBindingResult(failForm, "loginForm"),
                failRequest,
                failResponse,
                failModel);
        assertThat(failView).isEqualTo("academic/authentication/login");
        assertThat(failResponse.getStatus()).isEqualTo(401);
        assertThat(failModel.get("loginState")).isEqualTo("failed");
    }

    @Test
    void uc002TemporaryPasswordMustBeChangedBeforeAccessingProfileAndValidatesUtf8Bounds() throws Exception {
        MockHttpSession tempSession = sessionFor(temporaryUserId, "sv09", UserType.STUDENT, 1, true);

        // Blocked from accessing profile until temporary password is changed
        mvc.perform(get("/profile").session(tempSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/change-password"));
        mvc.perform(get("/dashboard").session(tempSession))
                .andExpect(status().isForbidden());

        String tempFormHtml = mvc.perform(get("/change-password").session(tempSession))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(tempFormHtml).contains("Đổi mật khẩu tạm", "name=\"_csrf\"");

        // Rejects 9-char password, 16-char password, no-digit password
        String tooShort = mvc.perform(post("/change-password").session(tempSession).with(csrf())
                        .param("currentPassword", INITIAL_PASSWORD)
                        .param("newPassword", "short1234")
                        .param("confirmPassword", "short1234"))
                .andExpect(status().isBadRequest())
                .andReturn().getResponse().getContentAsString();
        assertThat(tooShort).contains("Từ 10 đến 15 ký tự, phải có ít nhất 1 chữ số.", "href=\"#newPassword\"")
                .doesNotContain("short1234", INITIAL_PASSWORD);

        String noDigit = mvc.perform(post("/change-password").session(tempSession).with(csrf())
                        .param("currentPassword", INITIAL_PASSWORD)
                        .param("newPassword", "MatKhauKhongSo")
                        .param("confirmPassword", "MatKhauKhongSo"))
                .andExpect(status().isBadRequest())
                .andReturn().getResponse().getContentAsString();
        assertThat(noDigit).contains("href=\"#newPassword\"");

        String tooLong = mvc.perform(post("/change-password").session(tempSession).with(csrf())
                        .param("currentPassword", INITIAL_PASSWORD)
                        .param("newPassword", "MatKhauQuaDai123")
                        .param("confirmPassword", "MatKhauQuaDai123"))
                .andExpect(status().isBadRequest())
                .andReturn().getResponse().getContentAsString();
        assertThat(tooLong).contains("href=\"#newPassword\"");

        // Accepts valid 15-char password with digit
        String validPassword = "MatKhauMoi2026#";
        mvc.perform(post("/change-password").session(tempSession).with(csrf())
                        .param("currentPassword", INITIAL_PASSWORD)
                        .param("newPassword", validPassword)
                        .param("confirmPassword", validPassword))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"))
                .andExpect(flash().attribute("statusMessage", "Đổi mật khẩu thành công."));

        Boolean mustChange = jdbc.queryForObject(
                "SELECT must_change_password FROM accounts WHERE user_id = ?", Boolean.class, temporaryUserId);
        Integer version = jdbc.queryForObject(
                "SELECT credentials_version FROM accounts WHERE user_id = ?", Integer.class, temporaryUserId);
        String updatedHash = jdbc.queryForObject(
                "SELECT password_hash FROM accounts WHERE user_id = ?", String.class, temporaryUserId);
        assertThat(mustChange).isFalse();
        assertThat(version).isEqualTo(2);
        assertThat(passwordEncoder.matches(validPassword, updatedHash)).isTrue();
        assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM audit_logs WHERE actor_id = ? AND action = 'CHANGE_PASSWORD' AND from_status = 'TEMPORARY_PASSWORD'",
                Integer.class, temporaryUserId)).isOne();

        mvc.perform(get("/dashboard").session(tempSession))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Đổi mật khẩu thành công.")));
        mvc.perform(get("/profile").session(tempSession))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Trần Tạm Thời")));
    }

    @Test
    void uc003ProfileReturnsEscapedOwnDataAndRejectsLockedOrStaleSession() throws Exception {
        // Unauthenticated / expired session is rejected
        mvc.perform(get("/profile")).andExpect(status().isForbidden());

        MockHttpSession session = sessionFor(studentId, "sv01", UserType.STUDENT, 1, false);
        String html = mvc.perform(get("/profile").session(session))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(html).contains("Nguyễn &lt;script&gt;alert(1)&lt;/script&gt; An", "N23DCCN180", "sv01@example.invalid")
                .doesNotContain("<script>alert(1)</script>", "$2a$", "$2b$");

        // Stale credentials_version (e.g. after admin resets temporary password) is rejected
        jdbc.update("UPDATE accounts SET credentials_version = 2 WHERE user_id = ?", studentId);
        mvc.perform(get("/profile").session(session)).andExpect(status().isForbidden());

        // Locked account is rejected BEFORE validation on POST /change-password
        jdbc.update("UPDATE accounts SET credentials_version = 1, enabled = false WHERE user_id = ?", studentId);
        String denied = mvc.perform(post("/change-password").session(session).with(csrf())
                        .param("currentPassword", "bad")
                        .param("newPassword", "short")
                        .param("confirmPassword", "mismatch"))
                .andExpect(status().isForbidden())
                .andReturn().getResponse().getContentAsString();
        assertThat(denied).doesNotContain("Mật khẩu mới phải");
    }

    @Test
    void uc004LogoutRequiresCsrfInvalidatesSessionAndBlocksSubsequentRequests() throws Exception {
        MockHttpSession session = sessionFor(studentId, "sv01", UserType.STUDENT, 1, false);

        // Missing CSRF is rejected and keeps session intact
        mvc.perform(post("/logout").session(session)).andExpect(status().isForbidden());
        assertThat(session.isInvalid()).isFalse();

        // Valid CSRF logs out and invalidates session
        mvc.perform(post("/logout").session(session).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?loggedOut=1"));
        assertThat(session.isInvalid()).isTrue();

        // Subsequent request with the invalidated session is rejected
        mvc.perform(get("/profile").session(session)).andExpect(status().isForbidden());
    }

    private Long insertUser(
            String username,
            String email,
            String fullName,
            UserType userType,
            String studentCode,
            String passwordHash,
            boolean mustChangePassword,
            boolean enabled) {
        OffsetDateTime now = OffsetDateTime.of(2026, 12, 29, 3, 0, 0, 0, ZoneOffset.UTC);
        Long id = jdbc.queryForObject(
                """
                INSERT INTO users(email, full_name, user_type, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                email,
                fullName,
                userType.name(),
                now,
                now);
        jdbc.update(
                """
                INSERT INTO accounts(user_id, username, password_hash, must_change_password, credentials_version, enabled, created_at, updated_at)
                VALUES (?, ?, ?, ?, 1, ?, ?, ?)
                """,
                id,
                username,
                passwordHash,
                mustChangePassword,
                enabled,
                now,
                now);
        if (userType == UserType.STUDENT) {
            jdbc.update(
                    """
                    INSERT INTO student_profiles(user_id, student_code, created_at, updated_at)
                    VALUES (?, ?, ?, ?)
                    """,
                    id,
                    studentCode,
                    now,
                    now);
        }
        return id;
    }

    private static MockHttpSession sessionFor(
            Long userId,
            String username,
            UserType userType,
            int credentialsVersion,
            boolean mustChangePassword) {
        var principal = new AcademicPrincipal(userId, username, userType, credentialsVersion, mustChangePassword);
        var auth = UsernamePasswordAuthenticationToken.authenticated(
                principal,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + userType.name())));
        var session = new MockHttpSession();
        session.setAttribute("SPRING_SECURITY_CONTEXT", new SecurityContextImpl(auth));
        return session;
    }
}
