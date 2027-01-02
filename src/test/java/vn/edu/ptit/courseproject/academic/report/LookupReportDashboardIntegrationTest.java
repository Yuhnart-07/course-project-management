package vn.edu.ptit.courseproject.academic.report;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
import vn.edu.ptit.courseproject.academic.contracts.dto.CriterionCode;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.assessment.contracts.dto.ClassSubmissionSummary;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradingSummary;
import vn.edu.ptit.courseproject.assessment.contracts.dto.PersonalResult;
import vn.edu.ptit.courseproject.assessment.contracts.dto.PublishedRow;
import vn.edu.ptit.courseproject.assessment.contracts.dto.PublishedSummary;
import vn.edu.ptit.courseproject.assessment.contracts.query.GradingQuery;
import vn.edu.ptit.courseproject.assessment.contracts.query.PublishedResultQuery;
import vn.edu.ptit.courseproject.assessment.contracts.query.SubmissionQuery;
import vn.edu.ptit.courseproject.registration.contracts.dto.CapacitySummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.EnrollmentSummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.HistoryItem;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectContext;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectSummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.RegistrationSnapshot;
import vn.edu.ptit.courseproject.registration.contracts.dto.TopicSource;
import vn.edu.ptit.courseproject.registration.contracts.dto.TopicSummary;
import vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.BusinessExceptionQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.EnrollmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.GroupQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.TopicQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.pagination.PageResult;
import vn.edu.ptit.courseproject.support.containers.PostgresTestContainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = vn.edu.ptit.courseproject.academic.AcademicTestContext.class,
        properties = {"DEMO_SEED=false", "academic.registration-opener.enabled=false"})
@AutoConfigureMockMvc(print = org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint.NONE)
@ActiveProfiles({"test", "academic-isolated"})
@Testcontainers
class LookupReportDashboardIntegrationTest {
    @Container
    static final PostgreSQLContainer POSTGRES = PostgresTestContainer.create();

    private static final TimeZone ORIGINAL_ZONE = TimeZone.getDefault();

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BCryptPasswordEncoder passwordEncoder;

    @MockitoBean
    EnrollmentQuery enrollmentQuery;

    @MockitoBean
    TopicQuery topicQuery;

    @MockitoBean
    ProjectQuery projectQuery;

    @MockitoBean
    GroupQuery groupQuery;

    @MockitoBean
    AssignmentQuery assignmentQuery;

    @MockitoBean
    BusinessExceptionQuery exceptionQuery;

    @MockitoBean
    SubmissionQuery submissionQuery;

    @MockitoBean
    GradingQuery gradingQuery;

    @MockitoBean
    PublishedResultQuery publishedResultQuery;

    Long adminId;
    Long coordinatorId;
    Long studentInGroupId;
    Long studentOtherId;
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
        studentInGroupId = insertUser("sv01", "sv01@example.invalid", "Trần Thảo Nhi", UserType.STUDENT, hash);
        studentOtherId = insertUser("sv02", "sv02@example.invalid", "SV Khác Nhóm", UserType.STUDENT, hash);

        Long semId = jdbc.queryForObject(
                "INSERT INTO semesters(code, name, starts_on, ends_on, created_at, updated_at) VALUES ('HK1', 'HK1', DATE '2026-09-01', DATE '2026-12-31', ?, ?) RETURNING id",
                Long.class, now, now);
        Long courseId = jdbc.queryForObject(
                "INSERT INTO courses(code, name, active, created_at, updated_at) VALUES ('INT1416', 'PTTK HTTT', true, ?, ?) RETURNING id",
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
    void uc019Uc020Uc021TopicLookupAndProjectHistoryRespectRoleScope() throws Exception {
        MockHttpSession coordSession = sessionFor(coordinatorId, "gv01", UserType.LECTURER);
        MockHttpSession studentIn = sessionFor(studentInGroupId, "sv01", UserType.STUDENT);
        MockHttpSession studentOut = sessionFor(studentOtherId, "sv02", UserType.STUDENT);

        when(enrollmentQuery.getMyClassIds()).thenReturn(List.of(classId));
        when(enrollmentQuery.isInScope(classId, studentInGroupId)).thenReturn(true);
        // C-07: EnrollmentQuery.isInScope throwing ACCESS_DENIED for non-member is handled safely
        when(enrollmentQuery.isInScope(classId, studentOtherId))
                .thenThrow(new ContractException(ErrorCode.ACCESS_DENIED));
        when(topicQuery.searchTopics(eq(classId), any(), any())).thenReturn(new PageResult<>(
                List.of(new TopicSummary(1L, "Hệ thống quản lý đồ án", "Mô tả", TopicSource.CATALOG, true, null)), 1L));

        // UC-019 & UC-020: Coordinator & enrolled student can view topics; outside student denied
        mvc.perform(get("/lookup/topics").param("classId", classId.toString()).session(coordSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Hệ thống quản lý đồ án")));
        mvc.perform(get("/lookup/topics").param("classId", classId.toString()).session(studentIn))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Hệ thống quản lý đồ án")));
        mvc.perform(get("/lookup/topics").param("classId", classId.toString()).session(studentOut))
                .andExpect(status().isForbidden());

        // H-07: Non-coordinator GVHD cannot access /lookup/topics (403)
        Long gvhdId = insertUser("gvhd02", "gvhd02@example.invalid", "GVHD Thường", UserType.LECTURER,
                passwordEncoder.encode("PassWord#2026"));
        OffsetDateTime now = OffsetDateTime.of(2026, 12, 29, 3, 0, 0, 0, ZoneOffset.UTC);
        jdbc.update("INSERT INTO class_lecturers(class_id, lecturer_id, is_active, max_supervised_groups, created_at, updated_at) VALUES (?, ?, true, 10, ?, ?)",
                classId, gvhdId, now, now);
        MockHttpSession gvhdSession = sessionFor(gvhdId, "gvhd02", UserType.LECTURER);
        mvc.perform(get("/lookup/topics").param("classId", classId.toString()).session(gvhdSession))
                .andExpect(status().isForbidden());

        mvc.perform(get("/profile").session(gvhdSession))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("href=\"/lookup/topics\""))));

        // UC-021: Official group member views project history; non-member denied
        Long projectId = 50L;
        when(projectQuery.getProject(projectId)).thenReturn(new ProjectContext(
                projectId, classId, 10L, 1L, ProjectStatus.SUBMITTED, 1, null, null));
        when(groupQuery.isOfficialMember(projectId, studentInGroupId)).thenReturn(true);
        when(groupQuery.isOfficialMember(projectId, studentOtherId)).thenReturn(false);
        when(projectQuery.getProjectHistory(eq(projectId), any())).thenReturn(new PageResult<>(
                List.of(new HistoryItem(1,
                        new RegistrationSnapshot("Đề tài 33", "Mô tả", "Mục tiêu", "Phạm vi"),
                        Instant.parse("2026-12-29T08:00:00Z"), List.of(), null)), 1L));

        mvc.perform(get("/lookup/projects/" + projectId + "/history").session(studentIn))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Đề tài 33")));
        mvc.perform(get("/lookup/projects/" + projectId + "/history").session(studentOut))
                .andExpect(status().isForbidden());
    }

    @Test
    void uc042Uc044Uc053At13_2At15PersonalResultAndSafeCsvExport() throws Exception {
        MockHttpSession adminSession = sessionFor(adminId, "admin01", UserType.ADMIN);
        MockHttpSession coordSession = sessionFor(coordinatorId, "gv01", UserType.LECTURER);
        MockHttpSession studentIn = sessionFor(studentInGroupId, "sv01", UserType.STUDENT);
        MockHttpSession studentOut = sessionFor(studentOtherId, "sv02", UserType.STUDENT);

        Long projectId = 77L;
        when(groupQuery.isOfficialMember(projectId, studentInGroupId)).thenReturn(true);
        when(groupQuery.isOfficialMember(projectId, studentOtherId)).thenReturn(false);
        when(publishedResultQuery.getPersonalResult(projectId)).thenReturn(Optional.of(new PersonalResult(
                projectId, 99L,
                Map.of(CriterionCode.PROGRESS, new BigDecimal("8.50"),
                        CriterionCode.PRODUCT, new BigDecimal("9.00"),
                        CriterionCode.REPORT, new BigDecimal("8.00")),
                Map.of(CriterionCode.PROGRESS, new BigDecimal("20"),
                        CriterionCode.PRODUCT, new BigDecimal("50"),
                        CriterionCode.REPORT, new BigDecimal("30")),
                new BigDecimal("8.60"),
                Instant.parse("2026-12-30T02:00:00Z"))));

        when(enrollmentQuery.getMyClassIds()).thenReturn(List.of(classId));
        when(projectQuery.getProject(projectId)).thenReturn(new ProjectContext(
                projectId, classId, 1L, 1L, ProjectStatus.COMPLETED, 1, null, null));

        // UC-042 & AT13.2: Member sees own published result; other student denied
        mvc.perform(get("/reports/results/personal/" + projectId).session(studentIn))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("8.60")));
        mvc.perform(get("/reports/results/personal/" + projectId).session(studentOut))
                .andExpect(status().isForbidden());

        // UC-053 & UC-044 & AT15: Coordinator searches and exports sanitized CSV; Admin/Student cannot export CSV
        PublishedRow dangerousRow = new PublishedRow(
                projectId, classId, studentInGroupId, "N23DCCN180", "=HYPERLINK(\"http://evil\")",
                Map.of(CriterionCode.PROGRESS, new BigDecimal("8.50"),
                        CriterionCode.PRODUCT, new BigDecimal("9.00"),
                        CriterionCode.REPORT, new BigDecimal("8.00")),
                Map.of(CriterionCode.PROGRESS, new BigDecimal("20"),
                        CriterionCode.PRODUCT, new BigDecimal("50"),
                        CriterionCode.REPORT, new BigDecimal("30")),
                new BigDecimal("8.60"), 99L, Instant.parse("2026-12-30T02:00:00Z"));
        when(publishedResultQuery.searchPublishedResults(eq(classId), any(), any()))
                .thenReturn(new PageResult<>(List.of(dangerousRow), 1L));
        when(publishedResultQuery.getPublishedResultsForExport(eq(classId), any(), any()))
                .thenReturn(new PageResult<>(java.util.Collections.nCopies(200, dangerousRow), 201L))
                .thenReturn(new PageResult<>(List.of(dangerousRow), 201L));

        mvc.perform(get("/reports/results").param("assignmentId", "12").param("classId", classId.toString()).session(coordSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("N23DCCN180")));

        mvc.perform(post("/reports/results/export").param("classId", classId.toString()).session(coordSession))
                .andExpect(status().isForbidden());
        mvc.perform(get("/reports/results/export").param("classId", classId.toString()).session(coordSession))
                .andExpect(status().isMethodNotAllowed());
        mvc.perform(get("/reports/results/personal/abc").session(coordSession))
                .andExpect(status().isForbidden());
        var csvResult = mvc.perform(post("/reports/results/export").with(csrf()).param("assignmentId", "12").param("classId", classId.toString()).session(coordSession))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("ket-qua-lop-" + classId + ".csv")))
                .andReturn();
        var filter = new vn.edu.ptit.courseproject.shared.pagination.ReportFilter(null, null, 12L);
        org.mockito.Mockito.verify(publishedResultQuery).searchPublishedResults(eq(classId), eq(filter), any());
        for (int index = 0; index < 2; index++) {
            var request = new vn.edu.ptit.courseproject.shared.pagination.PageRequest(index, 200, null, true);
            org.mockito.Mockito.verify(publishedResultQuery).getPublishedResultsForExport(eq(classId), eq(filter), eq(request));
        }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_logs WHERE action='EXPORT_PUBLISHED_RESULTS_CSV'",
                Integer.class)).isEqualTo(1);
        String csvText = new String(csvResult.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
        assertThat(csvText).startsWith("\uFEFF").contains("'=HYPERLINK(");
        assertThat(csvText.lines().count()).isEqualTo(202);
        assertThat(jdbc.queryForObject("SELECT details->>'exportedRows' FROM audit_logs WHERE action='EXPORT_PUBLISHED_RESULTS_CSV'",
                String.class)).isEqualTo("201");

        mvc.perform(post("/reports/results/export").with(csrf()).param("classId", classId.toString()).session(adminSession))
                .andExpect(status().isForbidden());
        mvc.perform(post("/reports/results/export").with(csrf()).param("classId", classId.toString()).session(studentIn))
                .andExpect(status().isForbidden());
    }

    @Test
    void dualRoleChecksEachAssignmentOnce() throws Exception {
        var session = sessionFor(coordinatorId, "gv01", UserType.LECTURER);
        var list = new java.util.ArrayList<vn.edu.ptit.courseproject.registration.contracts.dto.AssignmentOption>();
        for (long i = 1; i <= 10; i++) {
            list.add(new vn.edu.ptit.courseproject.registration.contracts.dto.AssignmentOption(
                    i, i, "G" + i, ProjectStatus.IN_PROGRESS));
            when(projectQuery.getProject(i)).thenReturn(new ProjectContext(i, classId, i, 1L,
                    ProjectStatus.IN_PROGRESS, 1, i, i == 1 ? coordinatorId : 9999L));
        }
        when(assignmentQuery.getVisibleAssignments(classId)).thenReturn(list);
        var page = mvc.perform(get("/dashboard").param("classId", classId.toString()).session(session))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(page).contains("/projects/1/supervision").doesNotContain("/projects/2/supervision");
        for (long i = 1; i <= 10; i++) org.mockito.Mockito.verify(projectQuery).getProject(i);
    }

    @Test
    void uc043Uc045Uc047Uc068DashboardRendersRoleScopedAggregates() throws Exception {
        MockHttpSession adminSession = sessionFor(adminId, "admin01", UserType.ADMIN);
        MockHttpSession coordSession = sessionFor(coordinatorId, "gv01", UserType.LECTURER);
        MockHttpSession studentIn = sessionFor(studentInGroupId, "sv01", UserType.STUDENT);

        when(enrollmentQuery.getMyClassIds()).thenReturn(List.of(classId));
        when(enrollmentQuery.isInScope(classId, studentInGroupId)).thenReturn(true);
        when(enrollmentQuery.getEnrollmentSummary(classId))
                .thenReturn(new EnrollmentSummary(30, 0, 30, true, List.of()));
        when(projectQuery.getClassProjectSummary(eq(classId), any()))
                .thenReturn(new ProjectSummary(Map.of(ProjectStatus.IN_PROGRESS, 5L), 2L, 1L, List.of()));
        when(assignmentQuery.getCapacitySummary(classId))
                .thenReturn(new CapacitySummary(5, 8, 10, 0, List.of()));
        when(submissionQuery.getClassSubmissionSummary(eq(classId), any()))
                .thenReturn(new ClassSubmissionSummary(Map.of(11L, new vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneCounts(4, 1, 2)), 1L, 2L));
        when(gradingQuery.getClassGradingSummary(eq(classId), any()))
                .thenReturn(new GradingSummary(Map.of(vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus.DRAFT, 1L), 3L, 1L));
        when(publishedResultQuery.getPublishedResultSummary(eq(classId), any()))
                .thenReturn(new PublishedSummary(4L, 12L, Map.of()));
        when(exceptionQuery.getOpenExceptions(classId)).thenReturn(List.of());

        mvc.perform(get("/dashboard").param("classId", classId.toString()).session(coordSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("1 thiếu · 2 trễ")));

        mvc.perform(get("/dashboard").param("classId", classId.toString()).session(studentIn))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("4 đã nộp"))))
                .andExpect(content().string(containsString("Lớp L01")));

        jdbc.update("""
                INSERT INTO course_classes(course_id, semester_id, code, min_members, max_members, status,
                                           resend_duration, created_at, updated_at)
                SELECT course_id, semester_id, 'D' || n, 2, 3, 'PREPARING', resend_duration, created_at, updated_at
                FROM course_classes CROSS JOIN generate_series(1, 200) n WHERE id = ?
                """, classId);
        var dashboard = mvc.perform(get("/dashboard").param("classId", classId.toString()).session(adminSession))
                .andExpect(content().string(containsString("4 đã nộp")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Mốc 11"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("aria-label=\"Chọn lớp học phần\""))))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("3 chờ chấm · 1 chờ công bố")))
                .andExpect(content().string(containsString("4 hồ sơ · 12 sinh viên"))).andReturn();
        var shell = (vn.edu.ptit.courseproject.shared.web.PageShell) dashboard.getModelAndView().getModel().get("shell");
        assertThat(shell.classes()).hasSize(201);
        assertThat(shell.selected()).isEqualTo("/dashboard?classId=" + classId);
        assertThat(shell.classes().get(200).url()).isEqualTo(shell.selected());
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

    @Test
    void historicalLecturerKeepsDashboardWithoutRubricLink() throws Exception {
        var actor = sessionFor(coordinatorId, "gv01", UserType.LECTURER);
        String rubricPath = "/classes/" + classId + "/rubric";
        var active = mvc.perform(get("/dashboard").param("classId", classId.toString()).session(actor))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(active).contains(rubricPath);
        jdbc.update("UPDATE coordinator_assignments SET ended_at = started_at WHERE class_id = ?", classId);
        jdbc.update("UPDATE class_lecturers SET is_active = false WHERE class_id = ?", classId);
        var historical = mvc.perform(get("/dashboard").param("classId", classId.toString()).session(actor))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(historical).doesNotContain(rubricPath);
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
