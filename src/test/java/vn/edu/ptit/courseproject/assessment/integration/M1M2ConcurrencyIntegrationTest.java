package vn.edu.ptit.courseproject.assessment.integration;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.GradeEntryInput;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.MilestoneExtensionInput;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.MilestoneInput;
import vn.edu.ptit.courseproject.assessment.milestone.domain.ExtensionKind;
import vn.edu.ptit.courseproject.assessment.submission.application.dto.SubmissionInput;
import vn.edu.ptit.courseproject.support.SubmissionFiles;
import vn.edu.ptit.courseproject.support.security.TestSessions;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Kiểm thử đồng thời 2 luồng thật trên PostgreSQL 18.7 giữa M1 và M2 để xác minh không còn deadlock AB–BA
 * và triệt tiêu race condition AT07.4, AT06.2, AT12.8.
 */
class M1M2ConcurrencyIntegrationTest extends M1M2IntegrationTestSupport {

    record Prepared(long projectId, long progressId, long finalId, long assignmentId, Instant finalClose) {}

    private Prepared prepareAssignedProject(boolean withFinalSubmission) throws Exception {
        Instant progDue = Instant.parse("2026-10-25T10:00:00Z");
        Instant progClose = Instant.parse("2026-10-27T10:00:00Z");
        Instant finalDue = Instant.parse("2026-11-10T10:00:00Z");
        Instant finalClose = Instant.parse("2026-11-12T10:00:00Z");

        as(COORD_ID);
        long progressId = milestoneService.createMilestone(CLASS_ID, new MilestoneInput(
                "Tiến độ", MilestoneType.PROGRESS, Instant.parse("2026-10-16T00:00:00Z"), progDue, true, progClose));
        long finalId = milestoneService.createMilestone(CLASS_ID, new MilestoneInput(
                "Cuối kỳ", MilestoneType.FINAL, Instant.parse("2026-11-01T00:00:00Z"), finalDue, true, finalClose));
        topicService.save(CLASS_ID, Map.of("title", "Đề tài song song", "description", "Mô tả"));
        long topicId = jdbc.queryForObject("select max(id) from topics where class_id = ?", Long.class, CLASS_ID);

        as(SV1_ID);
        groupService.change(CLASS_ID, "create", "", "", "Nhóm Race");
        long groupId = jdbc.queryForObject("select max(id) from student_groups where class_id = ?", Long.class, CLASS_ID);
        long projectId = jdbc.queryForObject("select id from projects where group_id = ?", Long.class, groupId);
        groupService.change(CLASS_ID, "invite", Long.toString(groupId), Long.toString(SV2_ID), "");
        long invId = jdbc.queryForObject("select max(id) from group_invitations where group_id = ?", Long.class, groupId);
        as(SV2_ID);
        groupService.change(CLASS_ID, "accept", Long.toString(groupId), Long.toString(invId), "");
        as(SV1_ID);
        requestService.save(CLASS_ID, true, Map.of(
                "project", Long.toString(projectId), "version", Integer.toString(projectVersion(projectId)),
                "topic", Long.toString(topicId), "objectives", "MT", "scope", "PV"));
        long revId = jdbc.queryForObject("select max(id) from registrations where project_id = ?", Long.class, projectId);
        as(COORD_ID);
        reviewService.decide(CLASS_ID, Map.of(
                "project", Long.toString(projectId), "revision", Long.toString(revId),
                "version", Integer.toString(projectVersion(projectId)),
                "decision", "APPROVED", "reason", "OK"), false);
        assignmentService.assign(CLASS_ID, false, Map.of(
                "project", Long.toString(projectId), "version", Integer.toString(projectVersion(projectId)),
                "lecturer", Long.toString(GV1_ID)));
        long assignmentId = jdbc.queryForObject(
                "select id from supervisor_assignments where project_id = ? and ended_at is null", Long.class, projectId);

        if (withFinalSubmission) {
            control.now = Instant.parse("2026-11-09T03:00:00Z");
            as(SV1_ID);
            submissionService.submit(new SubmissionInput(
                    projectId, finalId, MilestoneType.FINAL, assignmentId, projectVersion(projectId), 0,
                    "v2." + UUID.nameUUIDFromBytes("race-final".getBytes(StandardCharsets.UTF_8)),
                    "Cuối kỳ", null, "race.zip", "application/zip"),
                    new ByteArrayInputStream(SubmissionFiles.zip(512, 1)));
        }
        return new Prepared(projectId, progressId, finalId, assignmentId, finalClose);
    }

    private static <T> List<T> race(Callable<T> a, Callable<T> b) throws Exception {
        var pool = Executors.newFixedThreadPool(2);
        var barrier = new CyclicBarrier(2);
        try {
            var fa = pool.submit(() -> {
                try {
                    barrier.await(5, TimeUnit.SECONDS);
                    return a.call();
                } finally {
                    SecurityContextHolder.clearContext();
                }
            });
            var fb = pool.submit(() -> {
                try {
                    barrier.await(5, TimeUnit.SECONDS);
                    return b.call();
                } finally {
                    SecurityContextHolder.clearContext();
                }
            });
            return List.of(fa.get(20, TimeUnit.SECONDS), fb.get(20, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
    }

    private static String runOutcome(Callable<String> task) {
        try {
            String err = task.call();
            return err == null ? "OK" : "REJECT:" + err;
        } catch (RuntimeException ex) {
            return "EX:" + ex.getClass().getSimpleName() + ":" + ex.getMessage();
        } catch (Exception ex) {
            return "EX:" + ex.getClass().getSimpleName();
        }
    }

    @Test
    void finalizeAndSpecialHandoverNeverDeadlockAndExactlyOneWins() throws Exception {
        var p = prepareAssignedProject(true);
        control.now = p.finalClose().plusSeconds(60);
        as(GV1_ID);
        var started = gradingService.beginGrading(p.projectId(), p.assignmentId(), projectVersion(p.projectId()), "race-start");
        var draft = gradingService.saveDraft(p.projectId(), p.assignmentId(), started.sheetVersion(), List.of(
                new GradeEntryInput(SV1_ID, progressCriterionId, "8", null, false),
                new GradeEntryInput(SV1_ID, productCriterionId, "8", null, false),
                new GradeEntryInput(SV1_ID, reportCriterionId, "8", null, false),
                new GradeEntryInput(SV2_ID, progressCriterionId, "8", null, false),
                new GradeEntryInput(SV2_ID, productCriterionId, "8", null, false),
                new GradeEntryInput(SV2_ID, reportCriterionId, "8", null, false)));
        int projVer = projectVersion(p.projectId());
        int sheetVer = draft.newVersion();

        var outcomes = race(
                () -> runOutcome(() -> {
                    SecurityContextHolder.setContext(TestSessions.forUser(GV1_ID));
                    gradingService.finalizeGradeSheet(p.projectId(), p.assignmentId(), projVer, sheetVer, "race-fin");
                    return null;
                }),
                () -> runOutcome(() -> {
                    SecurityContextHolder.setContext(TestSessions.forUser(COORD_ID));
                    return assignmentService.assign(CLASS_ID, true, Map.of(
                            "project", Long.toString(p.projectId()),
                            "version", Integer.toString(projVer),
                            "previous", Long.toString(p.assignmentId()),
                            "lecturer", Long.toString(GV2_ID),
                            "sheet", Integer.toString(sheetVer),
                            "confirmed", "yes",
                            "reason", "Đua thay đặc biệt")).error();
                }));

        assertThat(outcomes.stream().filter("OK"::equals).count()).isEqualTo(1);
        assertThat(outcomes).noneMatch(o -> o.contains("Deadlock") || o.contains("CannotAcquireLock"));
        if ("OK".equals(outcomes.get(0))) {
            assertThat(projectStatus(p.projectId())).isEqualTo("GRADED");
            assertThat(sheetStatus(p.projectId())).isEqualTo("FINALIZED");
        } else {
            assertThat(projectStatus(p.projectId())).isEqualTo("GRADING");
            assertThat(sheetStatus(p.projectId())).isEqualTo("DRAFT");
            as(COORD_ID);
            assertThat(assignmentQuery.getCurrentAssignment(p.projectId()).orElseThrow().lecturerId()).isEqualTo(GV2_ID);
        }
    }

    @Test
    void at07_4_classWideExtensionSerializesWithMissingSubmissionClosure() throws Exception {
        var p = prepareAssignedProject(false);
        control.now = p.finalClose().plusSeconds(60);
        int projVer = projectVersion(p.projectId());

        var outcomes = race(
                () -> runOutcome(() -> {
                    SecurityContextHolder.setContext(TestSessions.forUser(COORD_ID));
                    milestoneService.extendMilestone(CLASS_ID, p.finalId(), new MilestoneExtensionInput(
                            null, ExtensionKind.LATE_WINDOW, null,
                            p.finalClose().plusSeconds(86400), "Gia hạn toàn lớp đua AT07.4", false, null));
                    return null;
                }),
                () -> runOutcome(() -> {
                    SecurityContextHolder.setContext(TestSessions.forUser(COORD_ID));
                    return closureService.confirm(CLASS_ID, false, Map.of(
                            "project", Long.toString(p.projectId()),
                            "version", Integer.toString(projVer),
                            "basis", "missing",
                            "confirmed", "yes",
                            "reason", "Đóng thiếu bài đua gia hạn toàn lớp"));
                }));

        assertThat(outcomes).noneMatch(o -> o.contains("Deadlock") || o.contains("CannotAcquireLock"));
        int extCount = jdbc.queryForObject(
                "select count(*) from milestone_extensions where milestone_id = ? and project_id is null",
                Integer.class, p.finalId());
        assertThat(outcomes.get(0)).isEqualTo("OK");
        assertThat(extCount).isEqualTo(1);
        if ("OK".equals(outcomes.get(1))) {
            // ClosureService thắng trước → hồ sơ đóng NOT_COMPLETED; gia hạn toàn lớp sau đó không mở lại hồ sơ đã đóng.
            assertThat(projectStatus(p.projectId())).isEqualTo("NOT_COMPLETED");
        } else {
            // Gia hạn toàn lớp thắng trước → ClosureService thấy hạn mới và từ chối đóng thiếu bài (AT07.4).
            assertThat(outcomes.get(1)).startsWith("REJECT:");
            assertThat(projectStatus(p.projectId())).isEqualTo("IN_PROGRESS");
        }
    }

    @Test
    void at07_4_projectAndClassExtensionsSerializeWithMissingSubmissionClosure() throws Exception {
        var p = prepareAssignedProject(false);
        control.now = p.finalClose().plusSeconds(60);
        int projVer = projectVersion(p.projectId());

        // Đua gia hạn riêng vs đóng thiếu bài
        var outcomes = race(
                () -> runOutcome(() -> {
                    SecurityContextHolder.setContext(TestSessions.forUser(COORD_ID));
                    milestoneService.extendMilestone(CLASS_ID, p.finalId(), new MilestoneExtensionInput(
                            p.projectId(), ExtensionKind.LATE_WINDOW, null,
                            p.finalClose().plusSeconds(86400), "Gia hạn đua AT07.4", false, null));
                    return null;
                }),
                () -> runOutcome(() -> {
                    SecurityContextHolder.setContext(TestSessions.forUser(COORD_ID));
                    return closureService.confirm(CLASS_ID, false, Map.of(
                            "project", Long.toString(p.projectId()),
                            "version", Integer.toString(projVer),
                            "basis", "missing",
                            "confirmed", "yes",
                            "reason", "Đóng thiếu bài đua AT07.4"));
                }));

        assertThat(outcomes).noneMatch(o -> o.contains("Deadlock"));
        assertThat(outcomes.stream().filter("OK"::equals).count()).isEqualTo(1);
        int extCount = jdbc.queryForObject("select count(*) from milestone_extensions where milestone_id = ?", Integer.class, p.finalId());
        if ("OK".equals(outcomes.get(0))) {
            assertThat(extCount).isEqualTo(1);
            assertThat(projectStatus(p.projectId())).isEqualTo("IN_PROGRESS");
        } else {
            assertThat(extCount).isZero();
            assertThat(projectStatus(p.projectId())).isEqualTo("NOT_COMPLETED");
        }
    }

    @Test
    void at06_2_beginGradingAndRoutineReplacementSerializeCleanly() throws Exception {
        var p = prepareAssignedProject(true);
        control.now = p.finalClose().plusSeconds(60);
        int projVer = projectVersion(p.projectId());

        var outcomes = race(
                () -> runOutcome(() -> {
                    SecurityContextHolder.setContext(TestSessions.forUser(GV1_ID));
                    gradingService.beginGrading(p.projectId(), p.assignmentId(), projVer, "race-bg");
                    return null;
                }),
                () -> runOutcome(() -> {
                    SecurityContextHolder.setContext(TestSessions.forUser(COORD_ID));
                    return assignmentService.assign(CLASS_ID, true, Map.of(
                            "project", Long.toString(p.projectId()),
                            "version", Integer.toString(projVer),
                            "previous", Long.toString(p.assignmentId()),
                            "lecturer", Long.toString(GV2_ID),
                            "reason", "Thay thường AT06.2")).error();
                }));

        assertThat(outcomes).noneMatch(o -> o.contains("Deadlock"));
        assertThat(outcomes.stream().filter("OK"::equals).count()).isEqualTo(1);
        if ("OK".equals(outcomes.get(0))) {
            assertThat(projectStatus(p.projectId())).isEqualTo("GRADING");
            assertThat(assignmentQuery.getCurrentAssignment(p.projectId()).orElseThrow().lecturerId()).isEqualTo(GV1_ID);
        } else {
            assertThat(projectStatus(p.projectId())).isEqualTo("FINAL_SUBMITTED");
            assertThat(assignmentQuery.getCurrentAssignment(p.projectId()).orElseThrow().lecturerId()).isEqualTo(GV2_ID);
        }
    }

    @Test
    void at12_8_publishAndReturnRaceOnSameFinalizationAllowsOnlyOne() throws Exception {
        var p = prepareAssignedProject(true);
        control.now = p.finalClose().plusSeconds(60);
        as(GV1_ID);
        var started = gradingService.beginGrading(p.projectId(), p.assignmentId(), projectVersion(p.projectId()), "race-pr-s");
        var draft = gradingService.saveDraft(p.projectId(), p.assignmentId(), started.sheetVersion(), List.of(
                new GradeEntryInput(SV1_ID, progressCriterionId, "8", null, false),
                new GradeEntryInput(SV1_ID, productCriterionId, "8", null, false),
                new GradeEntryInput(SV1_ID, reportCriterionId, "8", null, false),
                new GradeEntryInput(SV2_ID, progressCriterionId, "8", null, false),
                new GradeEntryInput(SV2_ID, productCriterionId, "8", null, false),
                new GradeEntryInput(SV2_ID, reportCriterionId, "8", null, false)));
        var fin = gradingService.finalizeGradeSheet(
                p.projectId(), p.assignmentId(), projectVersion(p.projectId()), draft.newVersion(), "race-pr-f");
        int projVer = projectVersion(p.projectId());
        int sheetVer = fin.sheetVersion();

        var outcomes = race(
                () -> runOutcome(() -> {
                    SecurityContextHolder.setContext(TestSessions.forUser(ADMIN_ID));
                    publicationService.publishGradeSheet(p.projectId(), fin.finalizationId(), p.assignmentId(), projVer, sheetVer, "race-pub");
                    return null;
                }),
                () -> runOutcome(() -> {
                    SecurityContextHolder.setContext(TestSessions.forUser(ADMIN_ID));
                    publicationService.returnGradeSheet(p.projectId(), fin.finalizationId(), projVer, sheetVer, "Trả đua AT12.8", "race-ret");
                    return null;
                }));

        assertThat(outcomes).noneMatch(o -> o.contains("Deadlock"));
        assertThat(outcomes.stream().filter("OK"::equals).count()).isEqualTo(1);
        if ("OK".equals(outcomes.get(0))) {
            assertThat(projectStatus(p.projectId())).isEqualTo("COMPLETED");
            assertThat(sheetStatus(p.projectId())).isEqualTo("PUBLISHED");
        } else {
            assertThat(projectStatus(p.projectId())).isEqualTo("GRADING");
            assertThat(sheetStatus(p.projectId())).isEqualTo("DRAFT");
        }
    }
}
