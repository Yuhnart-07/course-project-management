package vn.edu.ptit.courseproject.assessment.milestone.application;

import java.time.Instant;
import java.util.List;
import java.util.TimeZone;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.InvalidMilestoneFields;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.MilestoneExtensionInput;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.MilestoneInput;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.MilestoneTrackingView;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.ProjectMilestoneView;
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
class MilestoneServiceIntegrationTest {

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
    @Autowired MilestoneService service;
    @Autowired MilestoneQueryService queryService;
    @Autowired TestControl control;
    @Autowired PlatformTransactionManager transactionManager;

    @BeforeEach
    void setUp() {
        resetAndSeed(jdbc);
        control.failAudit = false;
        control.now = FIXED_NOW;
        control.failOpportunityResolution = false;
        as(COORD_ID);
    }

    @Test
    void rejectsFinalEditWhichUndercutsGroupProgressExtension() {
        Instant opens = Instant.parse("2026-11-15T00:00:00Z");
        Long progress = service.createMilestone(CLASS_ID, new MilestoneInput("Tiến độ", MilestoneType.PROGRESS,
                opens, Instant.parse("2026-12-10T00:00:00Z"), false, null));
        Long fin = service.createMilestone(CLASS_ID, new MilestoneInput("Cuối kỳ", MilestoneType.FINAL,
                opens, Instant.parse("2026-12-20T00:00:00Z"), false, null));
        service.extendMilestone(CLASS_ID, progress, new MilestoneExtensionInput(PROJECT_A_ID, ExtensionKind.ON_TIME,
                Instant.parse("2026-12-17T00:00:00Z"), Instant.parse("2026-12-18T00:00:00Z"), "Gia hạn A", false));

        assertThatThrownBy(() -> service.updateMilestone(CLASS_ID, fin, new MilestoneInput("Cuối kỳ",
                MilestoneType.FINAL, opens, Instant.parse("2026-12-15T00:00:00Z"), false, null)))
                .isInstanceOf(InvalidMilestoneFields.class);
        assertThatThrownBy(() -> service.updateMilestone(CLASS_ID, fin, new MilestoneInput("Cuối kỳ",
                MilestoneType.FINAL, opens, Instant.parse("2026-12-17T00:00:00Z"), false, null)))
                .isInstanceOf(InvalidMilestoneFields.class);
        assertThat(queryService.getEffectiveSchedule(PROJECT_A_ID, fin).dueAt())
                .isEqualTo(Instant.parse("2026-12-20T00:00:00Z"));
        service.updateMilestone(CLASS_ID, fin, new MilestoneInput("Cuối kỳ", MilestoneType.FINAL,
                opens, Instant.parse("2026-12-17T00:00:00Z"), true, Instant.parse("2026-12-18T00:00:00Z")));
        assertThat(queryService.getEffectiveSchedule(PROJECT_B_ID, progress).dueAt())
                .isEqualTo(Instant.parse("2026-12-10T00:00:00Z"));
    }

    @Test
    void createsNoLateMilestoneWithClosesEqualDue_AT07_2() {
        Instant opens = Instant.parse("2026-10-25T00:00:00Z");
        Instant due = Instant.parse("2026-11-10T11:00:00Z");
        Long id = service.createMilestone(CLASS_ID, new MilestoneInput(
                "Tiến độ 1", MilestoneType.PROGRESS, opens, due, false, null));

        var row = jdbc.queryForMap("select due_at, closes_at from milestones where id = ?", id);
        assertThat(((java.sql.Timestamp) row.get("closes_at")).toInstant()).isEqualTo(due);
        assertThat(jdbc.queryForObject("select count(*) from audit_logs where action = 'CREATE_MILESTONE'", Integer.class))
                .isOne();
    }

    @Test
    void protectsMilestoneWithSubmissionsFromDeleteOrScheduleEdit_AT07_6() {
        Long mid = service.createMilestone(CLASS_ID, new MilestoneInput(
                "Cuối kỳ", MilestoneType.FINAL,
                Instant.parse("2026-11-15T00:00:00Z"),
                Instant.parse("2026-12-10T11:00:00Z"),
                true, Instant.parse("2026-12-12T11:00:00Z")));
        jdbc.update("""
                insert into submissions(id, project_id, milestone_id, version_no, submitted_by, submitted_at, is_late,
                    description, original_filename, storage_key, media_type, size_bytes, checksum_sha256,
                    effective_opens_at, effective_due_at, effective_closes_at, created_at)
                values (1, ?, ?, 1, ?, '2026-12-11T10:00:00Z', true, 'late', 'r.pdf', 'k-late', 'application/pdf', 200, ?,
                        '2026-11-15T00:00:00Z', '2026-12-10T11:00:00Z', '2026-12-12T11:00:00Z', now())
                """, PROJECT_A_ID, mid, SV1_ID, "b".repeat(64));

        assertThatThrownBy(() -> service.deleteMilestone(CLASS_ID, mid))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.INVALID_STATE));
        assertThatThrownBy(() -> service.updateMilestone(CLASS_ID, mid, new MilestoneInput(
                "Cuối kỳ", MilestoneType.PROGRESS,
                Instant.parse("2026-11-15T00:00:00Z"),
                Instant.parse("2026-12-10T11:00:00Z"),
                true, Instant.parse("2026-12-12T11:00:00Z"))))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.INVALID_STATE));

        // Extending ON_TIME preserves prior submission's is_late=true -> AT07.11
        service.extendMilestone(CLASS_ID, mid, new MilestoneExtensionInput(
                PROJECT_A_ID, ExtensionKind.ON_TIME,
                Instant.parse("2026-12-15T11:00:00Z"),
                Instant.parse("2026-12-17T11:00:00Z"),
                "Gia hạn đúng hạn sau khi có bài trễ", false));
        assertThat(jdbc.queryForObject("select is_late from submissions where id = 1", Boolean.class)).isTrue();
    }

    @Test
    void lateWindowDoesNotResolveLateAssignmentException_OnTimeDoes_AT07_14_AT07_16() {
        Long progressId = service.createMilestone(CLASS_ID, new MilestoneInput(
                "Tiến độ", MilestoneType.PROGRESS, Instant.parse("2026-11-15T00:00:00Z"),
                Instant.parse("2026-12-07T11:00:00Z"), false, null));
        Long finalId = service.createMilestone(CLASS_ID, new MilestoneInput(
                "Cuối kỳ", MilestoneType.FINAL,
                Instant.parse("2026-11-15T00:00:00Z"),
                Instant.parse("2026-12-10T11:00:00Z"),
                true, Instant.parse("2026-12-12T11:00:00Z")));

        // Move assignment A to after close and open LATE_ASSIGNMENT_SUBMISSION exception
        control.now = Instant.parse("2026-12-14T00:00:00Z");
        jdbc.update("update supervisor_assignments set started_at = '2026-12-13T00:00:00Z' where id = ?", ASSIGNMENT_A_ID);
        jdbc.update("""
                insert into business_exceptions(id, class_id, project_id, exception_type, reason, recorded_by, recorded_at, created_at, updated_at)
                values (50, ?, ?, 'LATE_ASSIGNMENT_SUBMISSION', 'Phân công sau đóng', ?, '2026-12-13T00:00:00Z', now(), now())
                """, CLASS_ID, PROJECT_A_ID, COORD_ID);

        // 1. Only extend LATE_WINDOW -> exception remains OPEN
        service.extendMilestone(CLASS_ID, finalId, new MilestoneExtensionInput(
                PROJECT_A_ID, ExtensionKind.LATE_WINDOW,
                null, Instant.parse("2026-12-18T11:00:00Z"),
                "Chỉ mở nhận trễ", true));
        assertThat(jdbc.queryForObject("select resolved_at is null from business_exceptions where id = 50", Boolean.class))
                .isTrue();

        // 2. Restoring only the final deadline leaves the affected progress milestone unresolved.
        service.extendMilestone(CLASS_ID, finalId, new MilestoneExtensionInput(
                PROJECT_A_ID, ExtensionKind.ON_TIME,
                Instant.parse("2026-12-20T11:00:00Z"),
                Instant.parse("2026-12-22T11:00:00Z"),
                "Khôi phục cơ hội nộp đúng hạn sau phân công muộn", true,
                service.reviewSubmissionOpportunity(CLASS_ID, PROJECT_A_ID).orElseThrow().revision()));
        assertThat(jdbc.queryForObject("select resolved_at is null from business_exceptions where id = 50", Boolean.class))
                .isTrue();

        service.extendMilestone(CLASS_ID, progressId, new MilestoneExtensionInput(
                PROJECT_A_ID, ExtensionKind.ON_TIME,
                Instant.parse("2026-12-17T11:00:00Z"), Instant.parse("2026-12-18T11:00:00Z"),
                "Đã có đủ thời gian thực hiện và nộp cả hai mốc", true,
                service.reviewSubmissionOpportunity(CLASS_ID, PROJECT_A_ID).orElseThrow().revision()));
        assertThat(jdbc.queryForObject("select resolved_at is not null from business_exceptions where id = 50", Boolean.class))
                .isTrue();

        // 3. Project B keeps original class deadline (AT07.16)
        assertThat(queryService.getEffectiveSchedule(PROJECT_B_ID, finalId).dueAt())
                .isEqualTo(Instant.parse("2026-12-10T11:00:00Z"));
    }

    @Test
    void rejectsExtensionOfLockedProjectAndProgressBeyondFinal_AT07_10_AT12_4() {
        Long progId = service.createMilestone(CLASS_ID, new MilestoneInput(
                "Tiến độ 1", MilestoneType.PROGRESS,
                Instant.parse("2026-10-25T00:00:00Z"),
                Instant.parse("2026-11-10T11:00:00Z"),
                true, Instant.parse("2026-11-12T11:00:00Z")));
        Long finalId = service.createMilestone(CLASS_ID, new MilestoneInput(
                "Cuối kỳ", MilestoneType.FINAL,
                Instant.parse("2026-11-15T00:00:00Z"),
                Instant.parse("2026-12-10T11:00:00Z"),
                true, Instant.parse("2026-12-12T11:00:00Z")));

        // Progress extended beyond Final -> rejected (AT07.10)
        assertThatThrownBy(() -> service.extendMilestone(CLASS_ID, progId, new MilestoneExtensionInput(
                null, ExtensionKind.LATE_WINDOW, null,
                Instant.parse("2026-12-15T11:00:00Z"), "Vượt cuối kỳ", false)))
                .isInstanceOf(InvalidMilestoneFields.class);

        // Project C is GRADING -> rejected (AT12.4)
        assertThatThrownBy(() -> service.extendMilestone(CLASS_ID, finalId, new MilestoneExtensionInput(
                PROJECT_C_ID, ExtensionKind.ON_TIME,
                Instant.parse("2026-12-15T11:00:00Z"), null, "Thử gia hạn khi đang chấm", false)))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.INVALID_STATE));
    }

    @Test
    void rollsBackWriteWhenAuditFails() {
        control.failAudit = true;
        assertThatThrownBy(() -> service.createMilestone(CLASS_ID, new MilestoneInput(
                "Không lưu", MilestoneType.PROGRESS,
                Instant.parse("2026-10-25T00:00:00Z"),
                Instant.parse("2026-11-10T11:00:00Z"),
                false, null)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(jdbc.queryForObject("select count(*) from milestones", Integer.class)).isZero();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void rollsBackExtensionAndResolutionTogether(boolean auditFails) {
        Long fin = futureFinal();
        openOpportunityException();
        String revision = service.reviewSubmissionOpportunity(CLASS_ID, PROJECT_A_ID).orElseThrow().revision();
        control.failAudit = auditFails;
        control.failOpportunityResolution = !auditFails;

        assertThatThrownBy(() -> service.extendMilestone(CLASS_ID, fin, new MilestoneExtensionInput(
                PROJECT_A_ID, ExtensionKind.ON_TIME, december(24), null, "Đủ thời gian", true, revision)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(jdbc.queryForObject("select count(*) from milestone_extensions", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("select resolved_at is null from business_exceptions where id = 50",
                Boolean.class)).isTrue();
        assertThat(jdbc.queryForObject("select count(*) from audit_logs where action = 'EXTEND_MILESTONE'",
                Integer.class)).isZero();
    }

    @Test
    void concurrentConfirmationsResolveSameExceptionOnlyOnce() throws Exception {
        futureFinal();
        openOpportunityException();
        String revision = service.reviewSubmissionOpportunity(CLASS_ID, PROJECT_A_ID).orElseThrow().revision();
        Runnable verify = () -> service.verifySubmissionOpportunity(CLASS_ID, PROJECT_A_ID, "Đủ thời gian", revision);
        inOrder(verify, () -> assertThatThrownBy(verify::run).isInstanceOfSatisfying(ContractException.class,
                failure -> assertThat(failure.code()).isEqualTo(ErrorCode.VERSION_CONFLICT)));
        assertThat(jdbc.queryForObject("""
                select count(*) from audit_logs where action = 'VERIFY_SUBMISSION_OPPORTUNITY' and entity_id = 50
                """, Integer.class)).isOne();
    }

    @Test
    void rejectsGroupExtensionAfterTheProjectHasEnded() throws Exception {
        Long fin = futureFinal();
        inOrder(() -> {
            jdbc.queryForObject("select id from course_classes where id = ? for update", Long.class, CLASS_ID);
            jdbc.update("update projects set status = 'NOT_COMPLETED', version = version + 1 where id = ?", PROJECT_A_ID);
        }, () -> assertThatThrownBy(() -> service.extendMilestone(CLASS_ID, fin, new MilestoneExtensionInput(
                PROJECT_A_ID, ExtensionKind.ON_TIME, december(24), null, "Không mở lại", false)))
                .isInstanceOfSatisfying(ContractException.class,
                        failure -> assertThat(failure.code()).isEqualTo(ErrorCode.INVALID_STATE)));
        assertThat(jdbc.queryForObject("select count(*) from milestone_extensions", Integer.class)).isZero();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void keepsIndependentLaterBoundsInBothExtensionOrders(boolean groupFirst) throws Exception {
        Long fin = futureFinal();
        Runnable group = () -> service.extendMilestone(CLASS_ID, fin, new MilestoneExtensionInput(PROJECT_A_ID,
                ExtensionKind.LATE_WINDOW, null, december(28), "Nhận trễ riêng", false));
        Runnable wholeClass = () -> service.extendMilestone(CLASS_ID, fin, new MilestoneExtensionInput(null,
                ExtensionKind.ON_TIME, december(25), december(26), "Hạn đúng hạn chung", false));
        inOrder(groupFirst ? group : wholeClass, groupFirst ? wholeClass : group);

        var a = queryService.getEffectiveSchedule(PROJECT_A_ID, fin);
        var b = queryService.getEffectiveSchedule(PROJECT_B_ID, fin);
        assertThat(a.dueAt()).isEqualTo(december(25));
        assertThat(a.closesAt()).isEqualTo(december(28));
        assertThat(b.closesAt()).isEqualTo(december(26));
        assertThat(jdbc.queryForObject("""
                select jsonb_array_length(details->'affectedProjects')
                from audit_logs where action = 'EXTEND_MILESTONE' and details->>'projectId' is null
                """, Integer.class)).isEqualTo(3);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void editFinalAndExtendProgressCannotCommitAnInconsistentSchedule(boolean editFirst) throws Exception {
        Long fin = futureFinal();
        Long progress = service.createMilestone(CLASS_ID, new MilestoneInput("Tiến độ", MilestoneType.PROGRESS,
                december(1), december(10), false, null));
        Runnable edit = () -> service.updateMilestone(CLASS_ID, fin, new MilestoneInput("Cuối kỳ", MilestoneType.FINAL,
                december(1), december(15), false, null));
        Runnable extend = () -> service.extendMilestone(CLASS_ID, progress, new MilestoneExtensionInput(PROJECT_A_ID,
                ExtensionKind.ON_TIME, december(17), null, "Tăng hạn tiến độ", false));
        Runnable rejected = editFirst ? extend : edit;
        inOrder(editFirst ? edit : extend, () -> assertThatThrownBy(rejected::run).isInstanceOf(InvalidMilestoneFields.class));
        assertThat(queryService.getEffectiveSchedule(PROJECT_A_ID, progress).dueAt()).isBefore(
                queryService.getEffectiveSchedule(PROJECT_A_ID, fin).dueAt());
    }

    private void inOrder(Runnable first, Runnable second) throws Exception {
        var pool = Executors.newFixedThreadPool(2);
        var firstWrote = new CountDownLatch(1);
        var secondStarted = new CountDownLatch(1);
        try {
            var firstDone = pool.submit(() -> {
                as(COORD_ID);
                try {
                    new TransactionTemplate(transactionManager).executeWithoutResult(tx -> {
                        first.run();
                        firstWrote.countDown();
                        await(secondStarted);
                    });
                } finally {
                    SecurityContextHolder.clearContext();
                }
            });
            var secondDone = pool.submit(() -> {
                as(COORD_ID);
                try {
                    await(firstWrote);
                    secondStarted.countDown();
                    second.run();
                } finally {
                    SecurityContextHolder.clearContext();
                }
            });
            firstDone.get(10, TimeUnit.SECONDS);
            secondDone.get(10, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
        }
    }

    private static void await(CountDownLatch latch) {
        try {
            assertThat(latch.await(5, TimeUnit.SECONDS)).isTrue();
        } catch (InterruptedException failure) {
            Thread.currentThread().interrupt();
            throw new AssertionError(failure);
        }
    }

    private Long futureFinal() {
        return service.createMilestone(CLASS_ID, new MilestoneInput(
                "Cuối kỳ", MilestoneType.FINAL, december(1), december(22), false, null));
    }

    private void openOpportunityException() {
        jdbc.update("""
                insert into business_exceptions(id,class_id,project_id,exception_type,reason,recorded_by,recorded_at,
                    created_at,updated_at)
                values (50, ?, ?, 'LATE_ASSIGNMENT_SUBMISSION', 'Chờ đối chiếu', ?,
                        '2026-12-09T00:00:00Z', '2026-12-09T00:00:00Z', '2026-12-09T00:00:00Z')
                """, CLASS_ID, PROJECT_A_ID, COORD_ID);
    }

    private static Instant december(int day) {
        return Instant.parse("2026-12-%02dT03:00:00Z".formatted(day));
    }

    @Test
    void concurrentFinalCreationCommitsOnlyOnce() throws Exception {
        var pool = Executors.newFixedThreadPool(2);
        var start = new CountDownLatch(1);
        Callable<Boolean> task = () -> {
            SecurityContextHolder.setContext(TestSessions.forUser(COORD_ID));
            start.await();
            try {
                service.createMilestone(CLASS_ID, new MilestoneInput(
                        "Cuối kỳ", MilestoneType.FINAL,
                        Instant.parse("2026-11-15T00:00:00Z"),
                        Instant.parse("2026-12-10T11:00:00Z"),
                        false, null));
                return true;
            } catch (InvalidMilestoneFields ex) {
                return false;
            } finally {
                SecurityContextHolder.clearContext();
            }
        };
        try {
            var f1 = pool.submit(task);
            var f2 = pool.submit(task);
            start.countDown();
            assertThat(List.of(f1.get(15, TimeUnit.SECONDS), f2.get(15, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(true, false);
        } finally {
            pool.shutdownNow();
        }
        assertThat(jdbc.queryForObject("select count(*) from milestones where type = 'FINAL'", Integer.class))
                .isOne();
    }

    @Test
    void rejectsClosedClassAndSupportsTrackingAndStudentView_UC030_UC069() {
        assertThatThrownBy(() -> service.createMilestone(CLOSED_CLASS_ID, new MilestoneInput(
                "Mốc lớp đóng", MilestoneType.PROGRESS,
                Instant.parse("2026-10-01T00:00:00Z"),
                Instant.parse("2026-10-05T00:00:00Z"),
                false, null)))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.INVALID_STATE));

        Long finalId = service.createMilestone(CLASS_ID, new MilestoneInput(
                "Cuối kỳ", MilestoneType.FINAL,
                Instant.parse("2026-11-15T00:00:00Z"),
                Instant.parse("2026-12-10T11:00:00Z"),
                true, Instant.parse("2026-12-12T11:00:00Z")));

        MilestoneTrackingView tracking = queryService.getMilestoneDetailForCoordinator(CLASS_ID, finalId);
        assertThat(tracking.missingCount()).isEqualTo(3);
        assertThat(tracking.rows()).hasSize(3);

        as(SV1_ID);
        ProjectMilestoneView studView = queryService.getProjectMilestonesForStudent(PROJECT_A_ID);
        assertThat(studView.milestones()).hasSize(1);
        assertThat(studView.milestones().get(0).windowLabel()).isEqualTo("Đang mở (đúng hạn)");

        as(SV2_ID);
        assertThatThrownBy(() -> queryService.getProjectMilestonesForStudent(PROJECT_A_ID))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.ACCESS_DENIED));
    }

    private static void as(Long userId) {
        SecurityContextHolder.setContext(TestSessions.forUser(userId));
    }
}
