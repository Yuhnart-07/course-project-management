package vn.edu.ptit.courseproject.assessment.milestone.application;

import java.time.Instant;
import java.util.List;
import java.util.TimeZone;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import vn.edu.ptit.courseproject.assessment.contracts.dto.EffectiveSchedule;
import vn.edu.ptit.courseproject.assessment.contracts.dto.Milestone;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.contracts.dto.Opportunity;
import vn.edu.ptit.courseproject.assessment.contracts.dto.ProposedPlan;
import vn.edu.ptit.courseproject.assessment.contracts.dto.ScheduleCheck;
import vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.MilestoneExtensionInput;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.MilestoneInput;
import vn.edu.ptit.courseproject.assessment.milestone.domain.ExtensionKind;
import vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.support.containers.PostgresTestContainer;
import vn.edu.ptit.courseproject.support.security.TestSessions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport.*;

@SpringBootTest(classes = vn.edu.ptit.courseproject.assessment.AssessmentTestContext.class,
        properties = {"DEMO_SEED=false", "courseproject.integration.registration-providers.enabled=false"})
@ActiveProfiles({"test", "assessment-isolated"})
@Testcontainers
@Import(MilestoneTestSupport.class)
class MilestoneQueryIntegrationTest {

    @Container
    static final PostgreSQLContainer POSTGRES = PostgresTestContainer.create();
    private static final TimeZone ORIGINAL_ZONE = TimeZone.getDefault();

    @BeforeAll
    static void useCanonicalZone() {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
    }

    @AfterAll
    static void restoreZone() {
        TimeZone.setDefault(ORIGINAL_ZONE);
        SecurityContextHolder.clearContext();
    }

    @DynamicPropertySource
    static void db(DynamicPropertyRegistry props) {
        props.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        props.add("spring.datasource.username", POSTGRES::getUsername);
        props.add("spring.datasource.password", POSTGRES::getPassword);
        props.add("spring.datasource.hikari.connection-init-sql", () -> "SET TIME ZONE 'Asia/Ho_Chi_Minh'");
        props.add("spring.flyway.url", POSTGRES::getJdbcUrl);
        props.add("spring.flyway.user", POSTGRES::getUsername);
        props.add("spring.flyway.password", POSTGRES::getPassword);
    }

    @Autowired JdbcTemplate jdbc;
    @Autowired MilestoneQuery milestoneQuery;
    @Autowired MilestoneService milestoneService;
    @Autowired TestControl control;

    private Long progressId;
    private Long finalId;

    @BeforeEach
    void setUp() {
        resetAndSeed(jdbc);
        control.failAudit = false;
        control.now = FIXED_NOW;
        as(COORD_ID);
        progressId = milestoneService.createMilestone(CLASS_ID, new MilestoneInput(
                "Tiến độ 1", MilestoneType.PROGRESS,
                Instant.parse("2026-10-25T00:00:00Z"),
                Instant.parse("2026-11-10T11:00:00Z"),
                true,
                Instant.parse("2026-11-12T11:00:00Z")));
        finalId = milestoneService.createMilestone(CLASS_ID, new MilestoneInput(
                "Cuối kỳ", MilestoneType.FINAL,
                Instant.parse("2026-11-15T00:00:00Z"),
                Instant.parse("2026-12-10T11:00:00Z"),
                true,
                Instant.parse("2026-12-12T11:00:00Z")));
    }

    @Test
    void returnsClassMilestonesAndEnforcesScope() {
        as(SV1_ID);
        List<Milestone> list = milestoneQuery.getClassMilestones(CLASS_ID);
        assertThat(list).extracting(Milestone::type)
                .containsExactly(MilestoneType.PROGRESS, MilestoneType.FINAL);

        as(OTHER_LECTURER_ID);
        assertThatThrownBy(() -> milestoneQuery.getClassMilestones(CLASS_ID))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.ACCESS_DENIED));
    }

    @Test
    void effectiveSchedulePreservesLongerGroupDeadlineAndGradingLock_AT07_8_AT07_9() {
        // Lock project C grading before class extension
        jdbc.update("""
                insert into submissions(id, project_id, milestone_id, version_no, submitted_by, submitted_at, is_late,
                    description, original_filename, storage_key, media_type, size_bytes, checksum_sha256,
                    effective_opens_at, effective_due_at, effective_closes_at, created_at)
                values (1, ?, ?, 1, ?, '2026-12-10T10:00:00Z', false, 'ok', 'f.zip', 'k-1', 'application/zip', 100, ?,
                        '2026-11-15T00:00:00Z', '2026-12-10T11:00:00Z', '2026-12-12T11:00:00Z', now())
                """, PROJECT_C_ID, finalId, SV_OUTSIDE_ID, "a".repeat(64));
        jdbc.update("""
                insert into grade_sheets(id, project_id, final_submission_id, status, version,
                    final_effective_closes_at, grading_started_at, grading_assignment_id, review_required, created_at, updated_at)
                values (1, ?, 1, 'DRAFT', 0, '2026-12-12T11:00:00Z', '2026-12-12T12:00:00Z', ?, false, now(), now())
                """, PROJECT_C_ID, ASSIGNMENT_C_ID);

        // Extend group A to 17/12, then extend whole class to 15/12
        as(COORD_ID);
        control.now = Instant.parse("2026-12-12T13:00:00Z");
        milestoneService.extendMilestone(CLASS_ID, finalId, new MilestoneExtensionInput(
                PROJECT_A_ID, ExtensionKind.ON_TIME,
                Instant.parse("2026-12-15T11:00:00Z"),
                Instant.parse("2026-12-17T11:00:00Z"),
                "Gia hạn riêng nhóm A", false));
        milestoneService.extendMilestone(CLASS_ID, finalId, new MilestoneExtensionInput(
                null, ExtensionKind.ON_TIME,
                Instant.parse("2026-12-14T11:00:00Z"),
                Instant.parse("2026-12-15T11:00:00Z"),
                "Gia hạn toàn lớp", false));

        EffectiveSchedule effA = milestoneQuery.getEffectiveSchedule(PROJECT_A_ID, finalId);
        assertThat(effA.closesAt()).isEqualTo(Instant.parse("2026-12-17T11:00:00Z"));
        assertThat(effA.gradingLocked()).isFalse();

        EffectiveSchedule effB = milestoneQuery.getEffectiveSchedule(PROJECT_B_ID, finalId);
        assertThat(effB.closesAt()).isEqualTo(Instant.parse("2026-12-15T11:00:00Z"));

        EffectiveSchedule effC = milestoneQuery.getEffectiveSchedule(PROJECT_C_ID, finalId);
        assertThat(effC.gradingLocked()).isTrue();
        assertThat(effC.closesAt()).isEqualTo(Instant.parse("2026-12-12T11:00:00Z"));

        // Mismatched student denied
        as(SV2_ID);
        assertThatThrownBy(() -> milestoneQuery.getEffectiveSchedule(PROJECT_A_ID, finalId))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.ACCESS_DENIED));
    }

    @Test
    void checkScheduleConsistencyAndSubmissionOpportunity() {
        as(ADMIN_ID);
        ScheduleCheck valid = milestoneQuery.checkScheduleConsistency(CLASS_ID, new ProposedPlan(
                Instant.parse("2026-10-01T00:00:00Z"),
                Instant.parse("2026-12-31T16:59:00Z"),
                Instant.parse("2026-10-02T00:00:00Z"),
                Instant.parse("2026-10-10T00:00:00Z"),
                Instant.parse("2026-10-15T00:00:00Z"),
                Instant.parse("2026-10-20T00:00:00Z"),
                List.of()));
        assertThat(valid.valid()).isTrue();

        // Wrong assignmentId -> VERSION_CONFLICT
        as(COORD_ID);
        assertThatThrownBy(() -> milestoneQuery.getSubmissionOpportunity(PROJECT_A_ID, 999999L))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.VERSION_CONFLICT));

        Opportunity opp = milestoneQuery.getSubmissionOpportunity(PROJECT_A_ID, ASSIGNMENT_A_ID);
        assertThat(opp.unresolved()).isFalse();
        assertThat(opp.schedules()).hasSize(2);

        // Unauthorized advisor denied for opportunity query
        as(ADVISOR_ID);
        assertThatThrownBy(() -> milestoneQuery.getSubmissionOpportunity(PROJECT_A_ID, ASSIGNMENT_A_ID))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.ACCESS_DENIED));
        assertThat(progressId).isNotNull();
    }

    private static void as(Long userId) {
        SecurityContextHolder.setContext(TestSessions.forUser(userId));
    }
}
