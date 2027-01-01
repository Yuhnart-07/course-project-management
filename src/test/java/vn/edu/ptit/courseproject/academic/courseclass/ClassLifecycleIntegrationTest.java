package vn.edu.ptit.courseproject.academic.courseclass;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import vn.edu.ptit.courseproject.academic.authentication.domain.AcademicPrincipal;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.academic.courseclass.application.ClassLifecycleService;
import vn.edu.ptit.courseproject.academic.courseclass.application.dto.ActivationResult;
import vn.edu.ptit.courseproject.academic.courseclass.application.dto.ClassPolicyCommand;
import vn.edu.ptit.courseproject.academic.courseclass.application.dto.LifecycleBlockException;
import vn.edu.ptit.courseproject.academic.courseclass.application.dto.OpenRegistrationResult;
import vn.edu.ptit.courseproject.academic.courseclass.application.dto.PlanAdjustmentCommand;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradingSummary;
import vn.edu.ptit.courseproject.assessment.contracts.dto.ScheduleCheck;
import vn.edu.ptit.courseproject.assessment.contracts.query.GradingQuery;
import vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery;
import vn.edu.ptit.courseproject.registration.contracts.command.BusinessExceptionCommand;
import vn.edu.ptit.courseproject.registration.contracts.dto.CapacitySummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.ClosureReadiness;
import vn.edu.ptit.courseproject.registration.contracts.dto.EnrollmentSummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.ExceptionSummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.ExceptionType;
import vn.edu.ptit.courseproject.registration.contracts.dto.Scope;
import vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.BusinessExceptionQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.EnrollmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.support.containers.PostgresTestContainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = vn.edu.ptit.courseproject.academic.AcademicTestContext.class,
        properties = {"DEMO_SEED=false", "academic.registration-opener.enabled=false"})
@AutoConfigureMockMvc(print = org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint.NONE)
@ActiveProfiles({"test", "academic-isolated"})
@Testcontainers
class ClassLifecycleIntegrationTest {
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
    ClassLifecycleService lifecycleService;

    @Autowired
    ClassQuery classQuery;

    @MockitoBean
    EnrollmentQuery enrollmentQuery;

    @MockitoBean
    AssignmentQuery assignmentQuery;

    @MockitoBean
    MilestoneQuery milestoneQuery;

    @MockitoBean
    ProjectQuery projectQuery;

    @MockitoBean
    BusinessExceptionQuery exceptionQuery;

    @MockitoBean
    BusinessExceptionCommand exceptionCommand;

    @MockitoBean
    GradingQuery gradingQuery;

    Long adminId;
    Long coordinatorId;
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
        adminId = insertUser("admin01", "admin01@example.invalid", "Phòng Giáo vụ", UserType.ADMIN, hash);
        coordinatorId = insertUser("gv01", "gv01@example.invalid", "GV Phụ Trách", UserType.LECTURER, hash);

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

        when(milestoneQuery.checkScheduleConsistency(eq(classId), any()))
                .thenReturn(new ScheduleCheck(true, Set.of(), Set.of(), List.of()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void uc061Uc062At18_4At18_6At18_8At18_10At18_11AndClassQueryFullFlow() {
        setAuth(coordinatorId, "gv01", UserType.LECTURER);

        // AT18.4: Activate before rubric & schedule -> blocked with clear list
        when(enrollmentQuery.getEnrollmentSummary(classId))
                .thenReturn(new EnrollmentSummary(0, 0, 0, false, List.of()));
        when(assignmentQuery.getCapacitySummary(classId))
                .thenReturn(new CapacitySummary(0, 0, 10, 0, List.of()));

        assertThatThrownBy(() -> lifecycleService.activateClass(classId))
                .isInstanceOf(LifecycleBlockException.class)
                .satisfies(ex -> {
                    LifecycleBlockException lbe = (LifecycleBlockException) ex;
                    assertThat(lbe.blockers()).hasSizeGreaterThanOrEqualTo(3);
                });

        // C-02: Coordinator cannot change planStartsAt/planEndsAt via UC-061
        Instant now = Instant.now();
        assertThatThrownBy(() -> lifecycleService.configurePolicy(classId, new ClassPolicyCommand(
                2, 3,
                now.minusSeconds(3600),
                now.plusSeconds(3600),
                now.plusSeconds(7200),
                now.plusSeconds(10800),
                now.minusSeconds(7200),
                now.plusSeconds(86400),
                Duration.ofHours(48))))
                .isInstanceOf(ContractException.class)
                .extracting("code").isEqualTo(ErrorCode.ACCESS_DENIED);

        // Configure valid policy (opens in the past, due in the future so openRegistration can run immediately)
        lifecycleService.configurePolicy(classId, new ClassPolicyCommand(
                2, 3,
                now.minusSeconds(3600),
                now.plusSeconds(3600),
                now.plusSeconds(7200),
                now.plusSeconds(10800),
                null,
                null,
                Duration.ofHours(48)));
        seedValidRubric(classId);

        // AT18.8: 60 students, 2-3 members -> minGroups=20, maxGroups=30; 20 slots -> allowed with warning
        when(enrollmentQuery.getEnrollmentSummary(classId))
                .thenReturn(new EnrollmentSummary(60, 0, 60, true, List.of()));
        when(assignmentQuery.getCapacitySummary(classId))
                .thenReturn(new CapacitySummary(20, 30, 20, 0, List.of()));

        ActivationResult activated = lifecycleService.activateClass(classId);
        assertThat(activated.status()).isEqualTo(ClassStatus.ACTIVE);
        assertThat(activated.warnings()).isNotEmpty();
        assertThat(classQuery.getClassState(classId).actualOpenAt()).isNull();

        // AT18.6 & AT18.10: At opening time, capacity drops to 10 (< 20) -> blocked, exception recorded, NOT locked
        when(assignmentQuery.getCapacitySummary(classId))
                .thenReturn(new CapacitySummary(20, 30, 10, 0, List.of()));
        OpenRegistrationResult blocked = lifecycleService.openRegistration(classId);
        assertThat(blocked.opened()).isFalse();
        assertThat(blocked.blockers()).isNotEmpty();
        assertThat(classQuery.getClassState(classId).actualOpenAt()).isNull();
        verify(exceptionCommand).recordRegistrationOpeningBlock(eq(classId), any());

        // AT18.11: Capacity restored -> open succeeds, locks actualOpenAt & rubricLockedAt, resolves open REGISTRATION_NOT_OPENED exception
        when(assignmentQuery.getCapacitySummary(classId))
                .thenReturn(new CapacitySummary(20, 30, 30, 0, List.of()));
        when(exceptionQuery.getOpenExceptions(classId)).thenReturn(List.of(
                new ExceptionSummary(55L, new Scope(classId, null, null),
                        ExceptionType.REGISTRATION_NOT_OPENED, "Blocked", now)));
        when(exceptionCommand.resolveRegistrationOpeningBlock(eq(classId), any(), any()))
                .thenThrow(new ContractException(ErrorCode.INVALID_STATE)).thenReturn(null);
        assertThatThrownBy(() -> lifecycleService.openRegistration(classId)).isInstanceOf(ContractException.class);
        assertThat(classQuery.getClassState(classId).actualOpenAt()).isNull();
        assertThat(classQuery.getClassState(classId).rubricLockedAt()).isNull();
        org.mockito.Mockito.clearInvocations(exceptionCommand);
        OpenRegistrationResult opened = lifecycleService.openRegistration(classId);
        assertThat(opened.opened()).isTrue();
        assertThat(opened.actualOpenAt()).isNotNull();
        assertThat(classQuery.getClassState(classId).actualOpenAt()).isNotNull();
        assertThat(classQuery.getClassState(classId).rubricLockedAt()).isNotNull();
        verify(exceptionCommand).resolveRegistrationOpeningBlock(eq(classId), eq(opened.actualOpenAt()), any());

        // AT18.2 & C-02: Changing group size OR review/resubmission/resendDuration after actual open is rejected
        assertThatThrownBy(() -> lifecycleService.configurePolicy(classId, new ClassPolicyCommand(
                3, 3, null, null, null, null, null, null, null)))
                .isInstanceOf(ContractException.class)
                .extracting("code").isEqualTo(ErrorCode.INVALID_STATE);
        assertThatThrownBy(() -> lifecycleService.configurePolicy(classId, new ClassPolicyCommand(
                null, null, null, null, null, now.plusSeconds(20000), null, null, null)))
                .isInstanceOf(ContractException.class)
                .extracting("code").isEqualTo(ErrorCode.INVALID_STATE);

        assertThatThrownBy(() -> lifecycleService.configurePolicy(classId, new ClassPolicyCommand(
                null, null, null, null, null, null, null, null, Duration.ofHours(24))))
                .isInstanceOf(ContractException.class)
                .extracting("code").isEqualTo(ErrorCode.INVALID_STATE);

        // ClassQuery DTO verification
        assertThat(classQuery.getClassInfo(classId).status()).isEqualTo(ClassStatus.ACTIVE);
        assertThat(classQuery.getRegistrationPolicy(classId).actualOpenAt()).isNotNull();
        assertThat(classQuery.getClassPlan(classId).reviewDueAt()).isNotNull();
    }

    private Instant activateWithExpiredRegistration() {
        setAuth(coordinatorId, "gv01", UserType.LECTURER);
        Instant now = Instant.now();
        // Set past registration window (never opened)
        lifecycleService.configurePolicy(classId, new ClassPolicyCommand(
                2, 3,
                now.minusSeconds(7200),
                now.minusSeconds(3600),
                now.plusSeconds(3600),
                now.plusSeconds(7200),
                null,
                null,
                Duration.ofHours(48)));
        seedValidRubric(classId);
        when(enrollmentQuery.getEnrollmentSummary(classId))
                .thenReturn(new EnrollmentSummary(10, 0, 10, true, List.of()));
        when(assignmentQuery.getCapacitySummary(classId))
                .thenReturn(new CapacitySummary(4, 5, 10, 0, List.of()));
        lifecycleService.activateClass(classId);
        return now;
    }

    @Test
    void mixedAdjustmentRequiresOptInBeforeSavingAnyMilestone() throws Exception {
        Instant now = activateWithExpiredRegistration().truncatedTo(java.time.temporal.ChronoUnit.SECONDS);
        SecurityContextHolder.clearContext();
        var actor = sessionFor(adminId, "admin01", UserType.ADMIN);
        String url = "/classes/" + classId + "/lifecycle/plan-adjustment";
        when(exceptionQuery.getOpenExceptions(classId)).thenReturn(List.of(
                new ExceptionSummary(72L, new Scope(classId, null, null), ExceptionType.PLAN_ADJUSTMENT, "Đổi lịch", now)));
        var request = post(url).session(actor).with(csrf()).param("reason", "Đổi lịch đăng ký")
                .param("exceptionId", "72")
                .param("registrationOpensAt", now.minusSeconds(300).toString())
                .param("registrationDueAt", now.plusSeconds(600).toString())
                .param("planEndsAt", now.plusSeconds(86400).toString());
        var response = mvc.perform(request).andExpect(status().isBadRequest()).andReturn().getResponse();
        assertThat(response.getContentAsString()).contains("href=\"#adjRegistrationOpensAt\"",
                "href=\"#adjRegistrationDueAt\"", "id=\"adjReschedule\"");
        assertThat(jdbc.queryForObject("SELECT plan_ends_at IS NULL FROM course_classes WHERE id = ?",
                Boolean.class, classId)).isTrue();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_logs WHERE action='ADJUST_CLASS_PLAN'",
                Integer.class)).isZero();
        org.mockito.Mockito.verifyNoInteractions(exceptionCommand);

        mvc.perform(request.param("rescheduleUnopenedRegistration", "true")).andExpect(status().is3xxRedirection());
        assertThat(jdbc.queryForObject("""
                SELECT registration_opens_at = ? AND registration_due_at = ? AND plan_ends_at = ?
                FROM course_classes WHERE id = ?
                """, Boolean.class, now.minusSeconds(300).atOffset(ZoneOffset.UTC),
                now.plusSeconds(600).atOffset(ZoneOffset.UTC), now.plusSeconds(86400).atOffset(ZoneOffset.UTC),
                classId)).isTrue();
        verify(exceptionCommand).resolvePlanAdjustment(eq(new Scope(classId, null, null)), eq(72L), any());
    }

    @Test
    void uc059Uc060At18_12At18_13At22_4At22_8At22_12PlanAdjustmentAndClosureReadiness() {
        Instant now = activateWithExpiredRegistration();

        // AT18.12: Coordinator cannot edit schedule via UC-061 after due date when never opened
        assertThatThrownBy(() -> lifecycleService.configurePolicy(classId, new ClassPolicyCommand(
                2, 3, now.minusSeconds(100), now.plusSeconds(3600),
                now.plusSeconds(7200), now.plusSeconds(10800), null, null, Duration.ofHours(48))))
                .isInstanceOf(ContractException.class)
                .extracting("code").isEqualTo(ErrorCode.INVALID_STATE);

        // AT18.12: Coordinator cannot call UC-059
        assertThatThrownBy(() -> lifecycleService.adjustPlanByException(classId, new PlanAdjustmentCommand(
                null, null, now.minusSeconds(100), now.plusSeconds(3600),
                now.plusSeconds(7200), now.plusSeconds(10800), true, null, null, "Gia hạn")))
                .isInstanceOf(ContractException.class)
                .extracting("code").isEqualTo(ErrorCode.ACCESS_DENIED);

        // Switch to Admin (Phòng Giáo vụ)
        setAuth(adminId, "admin01", UserType.ADMIN);

        // AT22.12: Cannot close class that was never actually opened
        when(projectQuery.getClosureReadiness(classId))
                .thenReturn(new ClosureReadiness(Set.of(), Set.of(), Set.of(), Set.of(), Set.of(), now.minusSeconds(60)));
        when(exceptionQuery.getOpenExceptions(classId)).thenReturn(List.of());
        when(gradingQuery.getClassGradingSummary(eq(classId), any()))
                .thenReturn(new GradingSummary(Map.of(), 0, 0));

        assertThatThrownBy(() -> lifecycleService.closeClass(classId))
                .isInstanceOf(LifecycleBlockException.class)
                .hasMessageContaining("chưa từng mở đăng ký thực tế");

        // UC-059: Admin reschedules unopened registration window
        lifecycleService.adjustPlanByException(classId, new PlanAdjustmentCommand(
                now.minusSeconds(3600), now.plusSeconds(172800),
                now.minusSeconds(600), now.plusSeconds(3600),
                now.plusSeconds(7200), now.plusSeconds(10800),
                true, null, null, "Bổ sung đủ GVHD sau hạn cũ"));

        // Open registration now succeeds
        assertThat(lifecycleService.openRegistration(classId).opened()).isTrue();

        // AT18.13: Cannot apply unopened branch after class is actually opened
        assertThatThrownBy(() -> lifecycleService.adjustPlanByException(classId, new PlanAdjustmentCommand(
                null, null, now.minusSeconds(100), now.plusSeconds(4000),
                now.plusSeconds(8000), now.plusSeconds(12000), true, null, null, "Thử dời lại")))
                .isInstanceOf(ContractException.class)
                .extracting("code").isEqualTo(ErrorCode.INVALID_STATE);

        // C-04: Blocked if effectiveRegistrationEnd is still in the future
        when(projectQuery.getClosureReadiness(classId))
                .thenReturn(new ClosureReadiness(Set.of(), Set.of(), Set.of(), Set.of(), Set.of(), now.plusSeconds(3600)));
        assertThatThrownBy(() -> lifecycleService.closeClass(classId))
                .isInstanceOf(LifecycleBlockException.class)
                .hasMessageContaining("thời hạn đăng ký hiệu lực");

        // Restore effectiveRegistrationEnd in the past
        when(projectQuery.getClosureReadiness(classId))
                .thenReturn(new ClosureReadiness(Set.of(), Set.of(), Set.of(), Set.of(), Set.of(), now.minusSeconds(60)));

        // AT22.4: Blocked if open exception still exists even when no pending projects
        when(exceptionQuery.getOpenExceptions(classId)).thenReturn(List.of(
                new ExceptionSummary(99L, new Scope(classId, null, null),
                        ExceptionType.RESUBMISSION_OPPORTUNITY, "Còn ngoại lệ", now)));
        assertThatThrownBy(() -> lifecycleService.closeClass(classId))
                .isInstanceOf(LifecycleBlockException.class)
                .hasMessageContaining("ngoại lệ");

        // AT22.8: Blocked if waitingForPublication > 0
        when(exceptionQuery.getOpenExceptions(classId)).thenReturn(List.of());
        when(gradingQuery.getClassGradingSummary(eq(classId), any()))
                .thenReturn(new GradingSummary(Map.of(), 0, 2));
        assertThatThrownBy(() -> lifecycleService.closeClass(classId))
                .isInstanceOf(LifecycleBlockException.class)
                .hasMessageContaining("chưa công bố");

        // All clear -> UC-060 closes class cleanly
        when(gradingQuery.getClassGradingSummary(eq(classId), any()))
                .thenReturn(new GradingSummary(Map.of(), 0, 0));
        lifecycleService.closeClass(classId);
        assertThat(classQuery.getClassState(classId).status()).isEqualTo(ClassStatus.CLOSED);
        assertThat(classQuery.getClassState(classId).closedAt()).isNotNull();
    }

    @Test
    void lifecycleControllerEnforcesAuthBeforeBindingAndValidatesBadNumbers() throws Exception {
        MockHttpSession coordSession = sessionFor(coordinatorId, "gv01", UserType.LECTURER);
        MockHttpSession adminSession = sessionFor(adminId, "admin01", UserType.ADMIN);

        // H-04: Coordinator calling Admin-only plan-adjustment with bad number gets 403 BEFORE 400
        mvc.perform(post("/classes/" + classId + "/lifecycle/plan-adjustment").session(coordSession).with(csrf())
                        .param("exceptionId", "not-a-number")
                        .param("reason", ""))
                .andExpect(status().isForbidden());

        // Coordinator submitting invalid number / overflowing hours gets 400 (not 500)
        mvc.perform(post("/classes/" + classId + "/lifecycle/policy").session(coordSession).with(csrf())
                        .param("minMembers", "abc")
                        .param("resendDurationHours", "99999"))
                .andExpect(status().isBadRequest());

        // Admin submitting invalid number on plan-adjustment gets 400 (not 500)
        mvc.perform(post("/classes/" + classId + "/lifecycle/plan-adjustment").session(adminSession).with(csrf())
                        .param("exceptionId", "abc")
                        .param("reason", "Test"))
                .andExpect(status().isBadRequest())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .string(org.hamcrest.Matchers.containsString("href=\"#adjExceptionId\"")));

        // H-06 & M-03: System auto-opening writes audit_logs with actor_id = null inside SystemAuditContext
        setAuth(coordinatorId, "gv01", UserType.LECTURER);
        Instant now = Instant.now();
        lifecycleService.configurePolicy(classId, new ClassPolicyCommand(
                2, 3, now.minusSeconds(600), now.plusSeconds(3600),
                now.plusSeconds(7200), now.plusSeconds(10800), null, null, Duration.ofHours(48)));
        seedValidRubric(classId);
        when(enrollmentQuery.getEnrollmentSummary(classId))
                .thenReturn(new EnrollmentSummary(10, 0, 10, true, List.of()));
        when(assignmentQuery.getCapacitySummary(classId))
                .thenReturn(new CapacitySummary(4, 5, 10, 0, List.of()));
        when(exceptionQuery.getOpenExceptions(classId)).thenReturn(List.of());
        lifecycleService.activateClass(classId);

        SecurityContextHolder.clearContext();
        OpenRegistrationResult sysOpened = lifecycleService.openRegistrationBySystem(classId);
        assertThat(sysOpened.opened()).isTrue();
        Integer sysAuditCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM audit_logs WHERE action = 'OPEN_REGISTRATION' AND actor_id IS NULL",
                Integer.class);
        assertThat(sysAuditCount).isEqualTo(1);
    }

    @Test
    void changingOnlyDurationLeavesTrace() {
        setAuth(coordinatorId, "gv01", UserType.LECTURER);
        lifecycleService.configurePolicy(classId, new ClassPolicyCommand(null, null, null, null,
                null, null, null, null, Duration.ofHours(36)));
        assertThat(jdbc.queryForObject("""
                SELECT (details #>> '{before,resendDuration}') || '/' || (details #>> '{after,resendDuration}')
                FROM audit_logs WHERE action = 'CONFIGURE_CLASS_POLICY'
                """, String.class)).isEqualTo("PT48H/PT36H");
    }

    @Test
    void scheduleRejectsImpossibleDatesAndRecordsDurationChange() throws Exception {
        var actor = sessionFor(coordinatorId, "gv01", UserType.LECTURER);
        String url = "/classes/" + classId + "/lifecycle/policy";
        for (String invalid : List.of("2026-02-31T10:15", "2026-04-30T24:00", "2026-04-30T24:00:00Z")) {
            mvc.perform(post(url).session(actor).with(csrf()).param("registrationOpensAt", invalid))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(post(url).session(actor).with(csrf())
                        .param("registrationOpensAt", "2028-02-29T10:15")
                        .param("resendDurationHours", "36"))
                .andExpect(status().is3xxRedirection());
        assertThat(jdbc.queryForObject("SELECT registration_opens_at FROM course_classes WHERE id = ?",
                OffsetDateTime.class, classId).toInstant()).isEqualTo(Instant.parse("2028-02-29T03:15:00Z"));
        assertThat(jdbc.queryForObject("""
                SELECT (details #>> '{before,resendDuration}') || '/' || (details #>> '{after,resendDuration}')
                FROM audit_logs WHERE action = 'CONFIGURE_CLASS_POLICY'
                """, String.class)).isEqualTo("PT48H/PT36H");
    }

    @Test
    void adjustmentOffersOnlyApplicableExceptionsAndUsesTheirScope() throws Exception {
        var actor = sessionFor(adminId, "admin01", UserType.ADMIN);
        var now = Instant.now();
        when(exceptionQuery.getOpenExceptions(classId)).thenReturn(List.of(
                new ExceptionSummary(71L, new Scope(classId, 91L, null), ExceptionType.PLAN_ADJUSTMENT, "Đổi <mốc>", now),
                new ExceptionSummary(72L, new Scope(classId, null, null), ExceptionType.PLAN_ADJUSTMENT, "Toàn lớp", now),
                new ExceptionSummary(73L, new Scope(classId, null, null), ExceptionType.REGISTRATION_NOT_OPENED, "Chưa mở", now),
                new ExceptionSummary(74L, new Scope(classId + 1, null, null), ExceptionType.PLAN_ADJUSTMENT, "Sai lớp", now)));
        var url = "/classes/" + classId + "/lifecycle";
        var html = mvc.perform(get(url).session(actor)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(html).doesNotContain("id=\"adjReschedule\"")
                .containsPattern("id=\"adjRegistrationOpensAt\"[^>]*readonly")
                .containsPattern("id=\"adjRegistrationDueAt\"[^>]*readonly");
        assertThat(html).contains("<select id=\"adjExceptionId\"", "value=\"71\"", "value=\"72\"",
                "Đổi &lt;mốc&gt;", "91").doesNotContain("value=\"73\"", "value=\"74\"", "name=\"projectId\"");
        mvc.perform(post(url + "/plan-adjustment").session(actor).with(csrf())
                        .param("exceptionId", "71").param("reason", "Không đổi lịch"))
                .andExpect(status().isBadRequest())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.model()
                        .attribute("errors", org.hamcrest.Matchers.hasKey("schedule")));
        mvc.perform(post(url + "/plan-adjustment").session(actor).with(csrf())
                        .param("exceptionId", "71").param("planEndsAt", "2026-02-29T15:00").param("reason", "Sai ngày"))
                .andExpect(status().isBadRequest())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.model()
                        .attribute("errors", org.hamcrest.Matchers.hasKey("planEndsAt")));
        org.mockito.Mockito.verifyNoInteractions(exceptionCommand);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_logs WHERE action='ADJUST_CLASS_PLAN'",
                Integer.class)).isZero();
        mvc.perform(post(url + "/plan-adjustment").session(actor).with(csrf())
                        .param("exceptionId", "71").param("planEndsAt", "2028-02-29T15:00").param("reason", "Dời lịch"))
                .andExpect(status().is3xxRedirection());
        verify(exceptionCommand).resolvePlanAdjustment(eq(new Scope(classId, 91L, null)), eq(71L), any());
        assertThat(jdbc.queryForObject("SELECT details->>'projectId' FROM audit_logs WHERE action='ADJUST_CLASS_PLAN'",
                String.class)).isEqualTo("91");
    }

    @Test
    void unchangedBrowserTimeAndStaleExceptionCannotResolvePlan() throws Exception {
        jdbc.update("UPDATE course_classes SET plan_ends_at = ? WHERE id = ?",
                OffsetDateTime.parse("2028-02-29T08:00:47.123456Z"), classId);
        var actor = sessionFor(adminId, "admin01", UserType.ADMIN);
        String url = "/classes/" + classId + "/lifecycle";
        when(exceptionQuery.getOpenExceptions(classId)).thenReturn(List.of(
                new ExceptionSummary(72L, new Scope(classId, null, null), ExceptionType.PLAN_ADJUSTMENT, "Mốc", Instant.now())));
        var html = mvc.perform(get(url).session(actor)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(html).contains("2028-02-29T15:00:47.123");
        mvc.perform(post(url + "/plan-adjustment").session(actor).with(csrf())
                        .param("exceptionId", "72").param("planEndsAt", "2028-02-29T15:00:47.123")
                        .param("reason", "Giữ nguyên"))
                .andExpect(status().isBadRequest())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.model()
                        .attribute("errors", org.hamcrest.Matchers.hasKey("schedule")));
        when(exceptionQuery.getOpenExceptions(classId)).thenReturn(List.of());
        setAuth(adminId, "admin01", UserType.ADMIN);
        assertThatThrownBy(() -> lifecycleService.adjustPlanByException(classId, new PlanAdjustmentCommand(
                null, Instant.parse("2028-03-01T08:00:00Z"), null, null, null, null, false, 72L, null, "Đã xử lý")))
                .isInstanceOf(ContractException.class).extracting("code").isEqualTo(ErrorCode.INVALID_STATE);
        org.mockito.Mockito.verifyNoInteractions(exceptionCommand);
        assertThat(jdbc.queryForObject("SELECT plan_ends_at FROM course_classes WHERE id = ?",
                OffsetDateTime.class, classId).toInstant()).isEqualTo(Instant.parse("2028-02-29T08:00:47.123456Z"));
    }

    @Test
    void noChangeCannotResolveClassException() {
        setAuth(adminId, "admin01", UserType.ADMIN);
        when(exceptionQuery.getOpenExceptions(classId)).thenReturn(List.of(
                new ExceptionSummary(72L, new Scope(classId, null, null), ExceptionType.PLAN_ADJUSTMENT, "Mốc", Instant.now())));
        assertThatThrownBy(() -> lifecycleService.adjustPlanByException(classId, new PlanAdjustmentCommand(
                null, null, null, null, null, null, false, 72L, null, "Không đổi mốc")))
                .isInstanceOf(vn.edu.ptit.courseproject.academic.account.application.dto.FieldValidationException.class);
        org.mockito.Mockito.verifyNoInteractions(exceptionCommand);
    }

    private static MockHttpSession sessionFor(Long userId, String username, UserType userType) {
        var principal = new AcademicPrincipal(userId, username, userType, 1, false);
        var auth = UsernamePasswordAuthenticationToken.authenticated(
                principal, null, List.of(new SimpleGrantedAuthority("ROLE_" + userType.name())));
        var session = new MockHttpSession();
        session.setAttribute("SPRING_SECURITY_CONTEXT", new SecurityContextImpl(auth));
        return session;
    }

    private void seedValidRubric(Long targetClassId) {
        OffsetDateTime now = OffsetDateTime.of(2026, 12, 29, 3, 0, 0, 0, ZoneOffset.UTC);
        jdbc.update("INSERT INTO rubric_criteria(class_id, code, name, weight_percent, created_at, updated_at) VALUES (?, 'PROGRESS', 'Tiến độ', 20, ?, ?)", targetClassId, now, now);
        jdbc.update("INSERT INTO rubric_criteria(class_id, code, name, weight_percent, created_at, updated_at) VALUES (?, 'PRODUCT', 'Sản phẩm', 50, ?, ?)", targetClassId, now, now);
        jdbc.update("INSERT INTO rubric_criteria(class_id, code, name, weight_percent, created_at, updated_at) VALUES (?, 'REPORT', 'Báo cáo', 30, ?, ?)", targetClassId, now, now);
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
}
