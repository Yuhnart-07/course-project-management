package vn.edu.ptit.courseproject.assessment.grading.support;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import vn.edu.ptit.courseproject.assessment.contracts.command.GradingAssignmentCommand;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.contracts.query.GradingQuery;
import vn.edu.ptit.courseproject.assessment.grading.application.GradingService;
import vn.edu.ptit.courseproject.assessment.grading.application.GradingViewService;
import vn.edu.ptit.courseproject.assessment.grading.support.GradingTestDependencies.GradingControl;
import vn.edu.ptit.courseproject.assessment.milestone.application.MilestoneService;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.MilestoneInput;
import vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport;
import vn.edu.ptit.courseproject.assessment.submission.application.SubmissionService;
import vn.edu.ptit.courseproject.assessment.submission.application.dto.SubmissionInput;
import vn.edu.ptit.courseproject.assessment.submission.application.dto.SubmissionReceipt;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.support.SubmissionFiles;
import vn.edu.ptit.courseproject.support.containers.PostgresTestContainer;
import vn.edu.ptit.courseproject.support.security.TestSessions;

import static vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport.*;

@SpringBootTest(classes = vn.edu.ptit.courseproject.assessment.AssessmentTestContext.class,
        properties = {"DEMO_SEED=false", "courseproject.integration.registration-providers.enabled=false"})
@ActiveProfiles({"test", "assessment-isolated"})
@Testcontainers
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Import({MilestoneTestSupport.class, GradingTestDependencies.class})
public abstract class GradingTestSupport {

    @Container
    protected static final PostgreSQLContainer POSTGRES = PostgresTestContainer.create()
            .withCommand("postgres", "-c", "shared_preload_libraries=pg_stat_statements");

    @TempDir
    protected static Path storageParent;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry props) {
        props.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        props.add("spring.datasource.username", POSTGRES::getUsername);
        props.add("spring.datasource.password", POSTGRES::getPassword);
        props.add("spring.datasource.hikari.connection-init-sql", () -> "SET TIME ZONE 'Asia/Ho_Chi_Minh'");
        props.add("submission.storage-root", () -> storageParent.resolve("private").toString());
    }

    @Autowired protected JdbcTemplate jdbc;
    @Autowired protected TestControl control;
    @Autowired protected GradingControl gradingControl;
    @Autowired protected MilestoneService milestoneService;
    @Autowired protected SubmissionService submissionService;
    @Autowired protected GradingService gradingService;
    @Autowired protected GradingQuery gradingQuery;
    @Autowired protected GradingAssignmentCommand gradingAssignmentCommand;
    @Autowired protected GradingViewService gradingViewService;

    protected Long progressId;
    protected Long finalId;
    protected Long progressCriterionId;
    protected Long productCriterionId;
    protected Long reportCriterionId;
    protected SubmissionReceipt finalV1;
    protected Instant finalClosesAt;

    @BeforeEach
    void seedGradingScenario() throws IOException {
        resetAndSeed(jdbc);
        control.failAudit = false;
        control.now = FIXED_NOW;
        gradingControl.failProjectCommand = false;
        gradingControl.rubricUnlocked = false;
        gradingControl.progressWeight = BigDecimal.valueOf(20);
        gradingControl.productWeight = BigDecimal.valueOf(50);
        gradingControl.reportWeight = BigDecimal.valueOf(30);

        jdbc.update("""
                insert into class_lecturers(class_id, lecturer_id, max_supervised_groups, is_active, created_at, updated_at)
                values (?, ?, 10, true, now(), now())
                on conflict do nothing
                """, CLASS_ID, OTHER_LECTURER_ID);

        jdbc.update("""
                update course_classes
                set registration_actual_open_at = coalesce(registration_actual_open_at, '2026-10-01T00:00:00Z'),
                    rubric_locked_at = coalesce(rubric_locked_at, '2026-10-01T00:00:00Z'),
                    updated_at = now()
                where id = ?
                """, CLASS_ID);
        jdbc.update("""
                insert into rubric_criteria(class_id, code, name, weight_percent, created_at, updated_at)
                values (?, 'PROGRESS', 'Tiến độ', 20, now(), now()),
                       (?, 'PRODUCT', 'Sản phẩm', 50, now(), now()),
                       (?, 'REPORT', 'Báo cáo', 30, now(), now())
                on conflict (class_id, code) do nothing
                """, CLASS_ID, CLASS_ID, CLASS_ID);

        // Move SV2 into Group A so Group A has 2 locked members (SV1, SV2) matching AT11.1 / AT23.1
        jdbc.update("update group_members set ended_at = '2026-10-04T00:00:00Z', updated_at = now() where group_id = ? and student_id = ?",
                GROUP_B_ID, SV2_ID);
        jdbc.update("""
                insert into group_members(id, group_id, student_id, class_id, joined_at, created_at, updated_at)
                values (1002, ?, ?, ?, '2026-10-04T00:00:00Z', now(), now())
                """, GROUP_A_ID, SV2_ID, CLASS_ID);

        progressCriterionId = jdbc.queryForObject(
                "select id from rubric_criteria where class_id = ? and code = 'PROGRESS'", Long.class, CLASS_ID);
        productCriterionId = jdbc.queryForObject(
                "select id from rubric_criteria where class_id = ? and code = 'PRODUCT'", Long.class, CLASS_ID);
        reportCriterionId = jdbc.queryForObject(
                "select id from rubric_criteria where class_id = ? and code = 'REPORT'", Long.class, CLASS_ID);

        as(COORD_ID);
        progressId = milestoneService.createMilestone(CLASS_ID, new MilestoneInput(
                "Tiến độ", MilestoneType.PROGRESS, Instant.parse("2026-10-25T00:00:00Z"),
                FIXED_NOW.plusSeconds(3600), true, FIXED_NOW.plusSeconds(7200)));
        finalClosesAt = FIXED_NOW.plusSeconds(7200);
        finalId = milestoneService.createMilestone(CLASS_ID, new MilestoneInput(
                "Cuối kỳ", MilestoneType.FINAL, Instant.parse("2026-11-15T00:00:00Z"),
                FIXED_NOW.plusSeconds(3600), true, finalClosesAt));

        // Submit final v1 as SV1 -> project A becomes FINAL_SUBMITTED
        as(SV1_ID);
        finalV1 = submissionService.submit(
                new SubmissionInput(PROJECT_A_ID, finalId, MilestoneType.FINAL, ASSIGNMENT_A_ID,
                        projectVersion(PROJECT_A_ID), 0,
                        "v2." + UUID.nameUUIDFromBytes("grading-final-v1".getBytes(StandardCharsets.UTF_8)),
                        "", null, "final-v1.zip", "application/zip"),
                new ByteArrayInputStream(SubmissionFiles.zip(1024, 1)));

        // Seed a locked DRAFT grade sheet for PROJECT_C_ID (matches status='GRADING')
        jdbc.update("""
                insert into submissions(id, project_id, milestone_id, version_no, submitted_by, submitted_at, is_late,
                                        description, original_filename, storage_key, media_type, size_bytes, checksum_sha256,
                                        effective_opens_at, effective_due_at, effective_closes_at, created_at)
                values (900, ?, ?, 1, ?, ?, false, 'Báo cáo C', 'c-final.zip', 'seed-c-final',
                        'application/zip', 1024, ?, ?, ?, ?, now())
                """, PROJECT_C_ID, finalId, SV_OUTSIDE_ID,
                Timestamp.from(FIXED_NOW.plusSeconds(100)),
                "0".repeat(64),
                Timestamp.from(Instant.parse("2026-11-15T00:00:00Z")),
                Timestamp.from(FIXED_NOW.plusSeconds(3600)),
                Timestamp.from(finalClosesAt));
        jdbc.update("""
                insert into grade_sheets(id, project_id, final_submission_id, grading_assignment_id,
                                         final_effective_closes_at, grading_started_at, status, version, created_at, updated_at)
                values (900, ?, 900, ?, ?, ?, 'DRAFT', 0, now(), now())
                """, PROJECT_C_ID, ASSIGNMENT_C_ID,
                Timestamp.from(finalClosesAt),
                Timestamp.from(finalClosesAt.plusSeconds(10)));

        // Advance time strictly past finalClosesAt for normal grading tests.
        control.now = finalClosesAt.plusSeconds(60);
        as(ADVISOR_ID);
    }

    @AfterEach
    void clearActor() {
        SecurityContextHolder.clearContext();
    }

    protected static void as(long userId) {
        SecurityContextHolder.setContext(TestSessions.forUser(userId));
    }

    protected int projectVersion(long projectId) {
        Integer v = jdbc.queryForObject("select version from projects where id = ?", Integer.class, projectId);
        return v == null ? 0 : v;
    }

    protected ProjectStatus projectStatus(long projectId) {
        return ProjectStatus.valueOf(
                jdbc.queryForObject("select status from projects where id = ?", String.class, projectId));
    }

    protected long replaceAssignment(long projectId, long oldAssignmentId, long newLecturerId, long newAssignmentId, Instant at) {
        jdbc.update("update supervisor_assignments set ended_at = ?, reason = 'Thay GVHD', updated_at = now() where id = ?",
                Timestamp.from(at), oldAssignmentId);
        jdbc.update("""
                insert into supervisor_assignments(id, project_id, lecturer_id, assigned_by, started_at, created_at, updated_at)
                values (?, ?, ?, ?, ?, now(), now())
                """, newAssignmentId, projectId, newLecturerId, COORD_ID, Timestamp.from(at));
        return newAssignmentId;
    }

    protected void simulateReturn(long finalizationId, long sheetId, long projectId, String reason, Instant at) {
        jdbc.update("""
                insert into grade_returns(finalization_id, returned_by, returned_at, reason, created_at)
                values (?, ?, ?, ?, ?)
                """, finalizationId, ADMIN_ID, Timestamp.from(at), reason, Timestamp.from(at));
        jdbc.update("""
                update grade_sheets
                set status = 'DRAFT', version = version + 1, current_finalization_id = null, finalized_at = null, updated_at = ?
                where id = ?
                """, Timestamp.from(at), sheetId);
        jdbc.update("""
                update projects
                set status = 'GRADING', version = version + 1, updated_at = ?
                where id = ?
                """, Timestamp.from(at), projectId);
    }

    protected void addThirdMemberToGroupA(long studentId) {
        jdbc.update("""
                insert into users(id, email, full_name, user_type, created_at, updated_at)
                values (?, ?, ?, 'STUDENT', now(), now())
                on conflict do nothing
                """, studentId, "sv" + studentId + "@ptit.edu.vn", "Sinh viên " + studentId);
        jdbc.update("""
                insert into accounts(user_id, username, password_hash, must_change_password, enabled, created_at, updated_at)
                values (?, ?, '$2a$10$hash', false, true, now(), now())
                on conflict do nothing
                """, studentId, "sv" + studentId);
        jdbc.update("""
                insert into student_profiles(user_id, student_code, created_at, updated_at)
                values (?, ?, now(), now())
                on conflict do nothing
                """, studentId, "SV" + studentId);
        jdbc.update("""
                insert into class_students(class_id, student_id, in_scope, created_at, updated_at)
                values (?, ?, true, now(), now())
                on conflict do nothing
                """, CLASS_ID, studentId);
        jdbc.update("""
                insert into group_members(id, group_id, class_id, student_id, joined_at, created_at, updated_at)
                values (?, ?, ?, ?, '2026-10-01T00:00:00Z', now(), now())
                """, 9000L + studentId, GROUP_A_ID, CLASS_ID, studentId);
    }

    protected int count(String table) {
        Integer c = jdbc.queryForObject("select count(*) from " + table, Integer.class);
        return c == null ? 0 : c;
    }
}
