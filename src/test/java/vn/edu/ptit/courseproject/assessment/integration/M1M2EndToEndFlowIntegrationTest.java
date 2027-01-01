package vn.edu.ptit.courseproject.assessment.integration;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.feedback.application.dto.FeedbackInput;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.GradeEntryInput;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.MilestoneExtensionInput;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.MilestoneInput;
import vn.edu.ptit.courseproject.assessment.milestone.domain.ExtensionKind;
import vn.edu.ptit.courseproject.assessment.submission.application.dto.SubmissionInput;
import vn.edu.ptit.courseproject.registration.contracts.dto.ExceptionType;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.pagination.PageRequest;
import vn.edu.ptit.courseproject.shared.pagination.ReportFilter;
import vn.edu.ptit.courseproject.support.SubmissionFiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Kiểm thử tích hợp xuyên suốt M1 ↔ M2 trên PostgreSQL 18.7 thật (chỉ giả lập biên M3).
 */
class M1M2EndToEndFlowIntegrationTest extends M1M2IntegrationTestSupport {

    record Setup(long projectId, long groupId, long topicId, long progressId, long finalId, long assignmentId) {}

    protected Setup createMilestonesAndApprovedProject(Instant progressDue, Instant progressClose,
                                                     Instant finalDue, Instant finalClose,
                                                     boolean assignNow) throws Exception {
        as(COORD_ID);
        long progressId = milestoneService.createMilestone(CLASS_ID, new MilestoneInput(
                "Báo cáo tiến độ", MilestoneType.PROGRESS,
                Instant.parse("2026-10-16T00:00:00Z"), progressDue, true, progressClose));
        long finalId = milestoneService.createMilestone(CLASS_ID, new MilestoneInput(
                "Báo cáo cuối kỳ", MilestoneType.FINAL,
                Instant.parse("2026-10-16T00:00:00Z"), finalDue, true, finalClose));
        assertThat(topicService.save(CLASS_ID, Map.of("title", "Hệ thống quản lý đồ án", "description", "Mô tả đề tài"))).isNull();
        long topicId = jdbc.queryForObject("select max(id) from topics where class_id = ?", Long.class, CLASS_ID);

        // SV1 tạo nhóm, mời SV2, SV2 đồng ý, SV1 gửi đăng ký
        as(SV1_ID);
        assertThat(groupService.change(CLASS_ID, "create", "", "", "Nhóm 1")).isNull();
        long groupId = jdbc.queryForObject("select max(id) from student_groups where class_id = ?", Long.class, CLASS_ID);
        long projectId = jdbc.queryForObject("select id from projects where group_id = ?", Long.class, groupId);
        assertThat(groupService.change(CLASS_ID, "invite", Long.toString(groupId), Long.toString(SV2_ID), "")).isNull();
        long inviteId = jdbc.queryForObject("select max(id) from group_invitations where group_id = ?", Long.class, groupId);
        as(SV2_ID);
        assertThat(groupService.change(CLASS_ID, "accept", Long.toString(groupId), Long.toString(inviteId), "")).isNull();
        as(SV1_ID);
        var req = requestService.save(CLASS_ID, true, Map.of(
                "project", Long.toString(projectId),
                "version", Integer.toString(projectVersion(projectId)),
                "topic", Long.toString(topicId),
                "objectives", "Mục tiêu",
                "scope", "Phạm vi"));
        assertThat(req.error()).isNull();
        long revisionId = jdbc.queryForObject("select max(id) from registrations where project_id = ?", Long.class, projectId);

        as(COORD_ID);
        assertThat(reviewService.decide(CLASS_ID, Map.of(
                "project", Long.toString(projectId),
                "revision", Long.toString(revisionId),
                "version", Integer.toString(projectVersion(projectId)),
                "decision", "APPROVED",
                "reason", "Đạt yêu cầu"), false)).isNull();

        long assignmentId = 0L;
        if (assignNow) {
            var res = assignmentService.assign(CLASS_ID, false, Map.of(
                    "project", Long.toString(projectId),
                    "version", Integer.toString(projectVersion(projectId)),
                    "lecturer", Long.toString(GV1_ID)));
            assertThat(res.error()).isNull();
            assignmentId = jdbc.queryForObject(
                    "select id from supervisor_assignments where project_id = ? and ended_at is null", Long.class, projectId);
        }
        return new Setup(projectId, groupId, topicId, progressId, finalId, assignmentId);
    }

    private static String v2Key(String name) {
        return "v2." + UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void fullLifecycleFromGroupCreationToPublishedResult() throws Exception {
        Instant progDue = Instant.parse("2026-10-25T10:00:00Z");
        Instant progClose = Instant.parse("2026-10-27T10:00:00Z");
        Instant finalDue = Instant.parse("2026-12-01T10:00:00Z");
        Instant finalClose = Instant.parse("2026-12-03T10:00:00Z");
        var s = createMilestonesAndApprovedProject(progDue, progClose, finalDue, finalClose, true);
        assertThat(projectStatus(s.projectId())).isEqualTo("IN_PROGRESS");

        // Nộp tiến độ & phản hồi
        control.now = Instant.parse("2026-10-20T03:00:00Z");
        as(SV2_ID); // Thành viên thường vẫn nộp được (AT09.1)
        var progV1 = submissionService.submit(new SubmissionInput(
                s.projectId(), s.progressId(), MilestoneType.PROGRESS, s.assignmentId(),
                projectVersion(s.projectId()), 0, v2Key("e2e-prog-v1"), "Tiến độ 1", null,
                "prog.zip", "application/zip"), new ByteArrayInputStream(SubmissionFiles.zip(512, 1)));
        assertThat(progV1.late()).isFalse();
        assertThat(projectStatus(s.projectId())).isEqualTo("IN_PROGRESS");

        as(GV1_ID);
        var fb = feedbackService.addFeedback(new FeedbackInput(
                s.projectId(), progV1.submissionId(), s.assignmentId(), "fb-e2e-1", "Làm tốt tiến độ."));
        assertThat(fb.feedbackId()).isPositive();

        // Nộp cuối kỳ v1 và v2 (kiểm tra D4.2: version luôn tăng)
        control.now = Instant.parse("2026-11-30T03:00:00Z");
        int verBeforeFinalV1 = projectVersion(s.projectId());
        as(SV1_ID);
        var finalV1 = submissionService.submit(new SubmissionInput(
                s.projectId(), s.finalId(), MilestoneType.FINAL, s.assignmentId(),
                verBeforeFinalV1, 0, v2Key("e2e-final-v1"), "Cuối kỳ v1", null,
                "final-v1.zip", "application/zip"), new ByteArrayInputStream(SubmissionFiles.zip(512, 2)));
        assertThat(projectStatus(s.projectId())).isEqualTo("FINAL_SUBMITTED");
        assertThat(projectVersion(s.projectId())).isEqualTo(verBeforeFinalV1 + 1);

        int verBeforeFinalV2 = projectVersion(s.projectId());
        var finalV2 = submissionService.submit(new SubmissionInput(
                s.projectId(), s.finalId(), MilestoneType.FINAL, s.assignmentId(),
                verBeforeFinalV2, finalV1.version(), v2Key("e2e-final-v2"), "Cuối kỳ v2", null,
                "final-v2.zip", "application/zip"), new ByteArrayInputStream(SubmissionFiles.zip(512, 3)));
        assertThat(finalV2.version()).isEqualTo(2);
        assertThat(projectVersion(s.projectId())).isEqualTo(verBeforeFinalV2 + 1);

        // Chấm, chốt lần 1, PGV trả lại, chốt lần 2, công bố
        control.now = finalClose.plusSeconds(60);
        as(GV1_ID);
        var started = gradingService.beginGrading(s.projectId(), s.assignmentId(), projectVersion(s.projectId()), "start-e2e");
        assertThat(started.finalSubmissionId()).isEqualTo(finalV2.submissionId());
        assertThat(projectStatus(s.projectId())).isEqualTo("GRADING");

        var draft = gradingService.saveDraft(s.projectId(), s.assignmentId(), started.sheetVersion(), List.of(
                new GradeEntryInput(SV1_ID, progressCriterionId, "8.00", "Tốt", false),
                new GradeEntryInput(SV1_ID, productCriterionId, "9.00", "Tốt", false),
                new GradeEntryInput(SV1_ID, reportCriterionId, "7.00", "Khá", false),
                new GradeEntryInput(SV2_ID, progressCriterionId, "8.00", "Đạt", false),
                new GradeEntryInput(SV2_ID, productCriterionId, "8.01", "Đạt", false),
                new GradeEntryInput(SV2_ID, reportCriterionId, "8.00", "Đạt", false)));
        var fin1 = gradingService.finalizeGradeSheet(
                s.projectId(), s.assignmentId(), projectVersion(s.projectId()), draft.newVersion(), "fin-e2e-1");
        assertThat(projectStatus(s.projectId())).isEqualTo("GRADED");
        assertThat(sheetStatus(s.projectId())).isEqualTo("FINALIZED");

        as(ADMIN_ID);
        var ret = publicationService.returnGradeSheet(
                s.projectId(), fin1.finalizationId(), projectVersion(s.projectId()), fin1.sheetVersion(),
                "Cần đối chiếu minh chứng", "ret-e2e-1");
        assertThat(projectStatus(s.projectId())).isEqualTo("GRADING");
        assertThat(sheetStatus(s.projectId())).isEqualTo("DRAFT");

        as(GV1_ID);
        var fin2 = gradingService.finalizeGradeSheet(
                s.projectId(), s.assignmentId(), projectVersion(s.projectId()), ret.newSheetVersion(), "fin-e2e-2");
        assertThat(projectStatus(s.projectId())).isEqualTo("GRADED");

        as(ADMIN_ID);
        var pub = publicationService.publishGradeSheet(
                s.projectId(), fin2.finalizationId(), s.assignmentId(),
                projectVersion(s.projectId()), fin2.sheetVersion(), "pub-e2e-1");
        assertThat(pub.newProjectVersion()).isEqualTo(projectVersion(s.projectId()));
        assertThat(projectStatus(s.projectId())).isEqualTo("COMPLETED");
        assertThat(sheetStatus(s.projectId())).isEqualTo("PUBLISHED");

        // Phân công tự kết thúc & giải phóng tải GV1
        assertThat(assignmentQuery.getCurrentAssignment(s.projectId())).isEmpty();
        assertThat(assignmentQuery.getFinalAssignment(s.projectId()))
                .hasValueSatisfying(a -> assertThat(a.lecturerId()).isEqualTo(GV1_ID));

        // Kiểm tra kết quả cá nhân SV1 = 8.20 (AT10.2) & SV2 = 8.01 (AT23.1)
        as(SV1_ID);
        assertThat(publishedResultQuery.getPersonalResult(s.projectId()))
                .hasValueSatisfying(r -> assertThat(r.total()).isEqualByComparingTo(new BigDecimal("8.20")));
        as(SV2_ID);
        assertThat(publishedResultQuery.getPersonalResult(s.projectId()))
                .hasValueSatisfying(r -> assertThat(r.total()).isEqualByComparingTo(new BigDecimal("8.01")));

        // Kiểm tra tổng hợp M1 qua scope thật
        as(COORD_ID);
        assertThat(submissionQuery.getClassSubmissionSummary(CLASS_ID, new ReportFilter(null, null, null))
                .byMilestone().get(s.finalId()).submittedCount()).isEqualTo(1);
        assertThat(gradingQuery.getClassGradingSummary(CLASS_ID, new ReportFilter(null, null, null))
                .countsByStatus().get(GradeSheetStatus.PUBLISHED)).isEqualTo(1);
        assertThat(publishedResultQuery.searchPublishedResults(CLASS_ID, new ReportFilter(null, null, null),
                new PageRequest(0, 10, "studentCode", false)).total()).isEqualTo(2);
    }

    @Test
    void qd03LateAssignmentBlocksMissingClosureUntilOnTimeExtensionResolvesException() throws Exception {
        Instant progDue = Instant.parse("2026-10-20T10:00:00Z");
        Instant progClose = Instant.parse("2026-10-22T10:00:00Z");
        Instant finalDue = Instant.parse("2026-10-25T10:00:00Z");
        Instant finalClose = Instant.parse("2026-10-27T10:00:00Z");
        var s = createMilestonesAndApprovedProject(progDue, progClose, finalDue, finalClose, false);

        // Phân công sau khi mốc cuối kỳ đã đóng
        control.now = finalClose.plusSeconds(3600);
        as(COORD_ID);
        var assignRes = assignmentService.assign(CLASS_ID, false, Map.of(
                "project", Long.toString(s.projectId()),
                "version", Integer.toString(projectVersion(s.projectId())),
                "lecturer", Long.toString(GV1_ID)));
        assertThat(assignRes.notice()).contains("đối chiếu cơ hội nộp");
        assertThat(exceptionQuery.getOpenExceptions(CLASS_ID))
                .extracting(e -> e.exceptionType())
                .containsExactly(ExceptionType.LATE_ASSIGNMENT_SUBMISSION);

        // AT22.13: chưa khôi phục cơ hội nộp đúng hạn -> FinalEvidence.opportunityEvidence rỗng & Closure bị chặn
        var evBefore = submissionQuery.getFinalSubmissionEvidence(s.projectId());
        assertThat(evBefore.opportunityEvidence()).isEmpty();
        assertThat(closureService.confirm(CLASS_ID, false, Map.of(
                "project", Long.toString(s.projectId()),
                "version", Integer.toString(projectVersion(s.projectId())),
                "basis", "missing",
                "confirmed", "yes",
                "reason", "Thiếu bài"))).isNotNull();
        assertThat(projectStatus(s.projectId())).isEqualTo("IN_PROGRESS");

        // AT07.14: chỉ mở rộng nhận trễ KHÔNG giải quyết được ngoại lệ
        var review = milestoneService.reviewSubmissionOpportunity(CLASS_ID, s.projectId()).orElseThrow();
        milestoneService.extendMilestone(CLASS_ID, s.finalId(), new MilestoneExtensionInput(
                s.projectId(), ExtensionKind.LATE_WINDOW, null,
                finalClose.plusSeconds(86400 * 10), "Chỉ mở nhận trễ", false, null));
        assertThat(exceptionQuery.getOpenExceptions(CLASS_ID)).hasSize(1);
        assertThat(submissionQuery.getFinalSubmissionEvidence(s.projectId()).opportunityEvidence()).isEmpty();

        // Gia hạn ON_TIME cho FINAL trước rồi mới tới PROGRESS (giữ đúng thứ tự hạn PROGRESS ≤ FINAL) và giải quyết ngoại lệ qua ExceptionCommands thật
        Instant newProgDue = control.now.plusSeconds(86400 * 5);
        Instant newProgClose = newProgDue.plusSeconds(86400);
        Instant newFinalDue = control.now.plusSeconds(86400 * 8);
        Instant newFinalClose = newFinalDue.plusSeconds(86400 * 2);
        milestoneService.extendMilestone(CLASS_ID, s.finalId(), new MilestoneExtensionInput(
                s.projectId(), ExtensionKind.ON_TIME, newFinalDue, newFinalClose,
                "Bù thời gian đúng hạn cuối kỳ", false, null));
        var refreshedReview = milestoneService.reviewSubmissionOpportunity(CLASS_ID, s.projectId()).orElseThrow();
        milestoneService.extendMilestone(CLASS_ID, s.progressId(), new MilestoneExtensionInput(
                s.projectId(), ExtensionKind.ON_TIME, newProgDue, newProgClose,
                "Bù thời gian tiến độ", true, refreshedReview.revision()));
        assertThat(exceptionQuery.getOpenExceptions(CLASS_ID)).isEmpty();
        assertThat(submissionQuery.getFinalSubmissionEvidence(s.projectId()).opportunityEvidence()).isNotEmpty();

        // AT22.14: đúng lúc đóng vẫn chặn, sau đóng cho phép xác nhận Không hoàn thành
        control.now = newFinalClose;
        assertThat(closureService.confirm(CLASS_ID, false, Map.of(
                "project", Long.toString(s.projectId()),
                "version", Integer.toString(projectVersion(s.projectId())),
                "basis", "missing",
                "confirmed", "yes",
                "reason", "Quá hạn không nộp"))).isNotNull();

        control.now = newFinalClose.plusSeconds(1);
        assertThat(closureService.confirm(CLASS_ID, false, Map.of(
                "project", Long.toString(s.projectId()),
                "version", Integer.toString(projectVersion(s.projectId())),
                "basis", "missing",
                "confirmed", "yes",
                "reason", "Không nộp sau khi đã khôi phục cơ hội nộp"))).isNull();
        assertThat(projectStatus(s.projectId())).isEqualTo("NOT_COMPLETED");
        assertThat(assignmentQuery.getCurrentAssignment(s.projectId())).isEmpty();
    }

    @Test
    void specialHandoverDuringGradingPreservesProvenanceAndEnforcesAt06_4AndAt21_1() throws Exception {
        Instant progDue = Instant.parse("2026-10-25T10:00:00Z");
        Instant progClose = Instant.parse("2026-10-27T10:00:00Z");
        Instant finalDue = Instant.parse("2026-11-10T10:00:00Z");
        Instant finalClose = Instant.parse("2026-11-12T10:00:00Z");
        var s = createMilestonesAndApprovedProject(progDue, progClose, finalDue, finalClose, true);

        control.now = Instant.parse("2026-11-09T03:00:00Z");
        as(SV1_ID);
        submissionService.submit(new SubmissionInput(
                s.projectId(), s.finalId(), MilestoneType.FINAL, s.assignmentId(),
                projectVersion(s.projectId()), 0, v2Key("ho-final"), "Bài cuối kỳ", null,
                "final.zip", "application/zip"), new ByteArrayInputStream(SubmissionFiles.zip(512, 4)));

        control.now = finalClose.plusSeconds(60);
        as(GV1_ID);
        var started = gradingService.beginGrading(s.projectId(), s.assignmentId(), projectVersion(s.projectId()), "ho-start");
        var draft = gradingService.saveDraft(s.projectId(), s.assignmentId(), started.sheetVersion(), List.of(
                new GradeEntryInput(SV1_ID, progressCriterionId, "7.00", "Ổn", false),
                new GradeEntryInput(SV1_ID, productCriterionId, "8.00", "Tốt", false)));

        // Thay GVHD đặc biệt GV1 -> GV2 qua AssignmentService -> GradingAssignmentService thật
        as(COORD_ID);
        var replace = assignmentService.assign(CLASS_ID, true, Map.of(
                "project", Long.toString(s.projectId()),
                "version", Integer.toString(projectVersion(s.projectId())),
                "previous", Long.toString(s.assignmentId()),
                "lecturer", Long.toString(GV2_ID),
                "sheet", Integer.toString(draft.newVersion()),
                "confirmed", "yes",
                "reason", "GV1 nghỉ ốm"));
        assertThat(replace.error()).isNull();
        long newAssignmentId = jdbc.queryForObject(
                "select id from supervisor_assignments where project_id = ? and ended_at is null", Long.class, s.projectId());
        var ctx = gradingQuery.getGradingAssignmentContext(s.projectId());
        assertThat(ctx.assignmentId()).isEqualTo(newAssignmentId);
        assertThat(ctx.reviewRequired()).isTrue();

        // GV1 bị thu hồi quyền ngay lập tức
        as(GV1_ID);
        assertThatThrownBy(() -> gradingService.saveDraft(s.projectId(), s.assignmentId(), ctx.version(), List.of()))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.ACCESS_DENIED));

        // GV2 rà soát, giữ nguyên điểm 7.00 (giữ entered_by = GV1), sửa 8.00 -> 8.50 (cập nhật entered_by = GV2) và điền đủ 6 ô
        as(GV2_ID);
        var reviewed = gradingService.saveDraft(s.projectId(), newAssignmentId, ctx.version(), List.of(
                new GradeEntryInput(SV1_ID, progressCriterionId, "7.00", "Xác nhận", true),
                new GradeEntryInput(SV1_ID, productCriterionId, "8.50", "Điều chỉnh", true),
                new GradeEntryInput(SV1_ID, reportCriterionId, "8.00", "Mới", true),
                new GradeEntryInput(SV2_ID, progressCriterionId, "7.50", "Mới", true),
                new GradeEntryInput(SV2_ID, productCriterionId, "8.00", "Mới", true),
                new GradeEntryInput(SV2_ID, reportCriterionId, "7.50", "Mới", true)));
        long keptAuthor = jdbc.queryForObject(
                "select entered_by from grade_items where grade_sheet_id = ? and student_id = ? and criterion_id = ?",
                Long.class, ctx.sheetId(), SV1_ID, progressCriterionId);
        long updatedAuthor = jdbc.queryForObject(
                "select entered_by from grade_items where grade_sheet_id = ? and student_id = ? and criterion_id = ?",
                Long.class, ctx.sheetId(), SV1_ID, productCriterionId);
        assertThat(keptAuthor).isEqualTo(GV1_ID);
        assertThat(updatedAuthor).isEqualTo(GV2_ID);

        var fin = gradingService.finalizeGradeSheet(
                s.projectId(), newAssignmentId, projectVersion(s.projectId()), reviewed.newVersion(), "ho-fin");

        // AT06.4: thay GVHD trên hồ sơ GRADED phải trả INVALID_STATE
        as(COORD_ID);
        assertThatThrownBy(() -> assignmentService.assign(CLASS_ID, true, Map.of(
                "project", Long.toString(s.projectId()),
                "version", Integer.toString(projectVersion(s.projectId())),
                "previous", Long.toString(newAssignmentId),
                "lecturer", Long.toString(GV1_ID),
                "confirmed", "yes",
                "reason", "Thử thay sau chốt")))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.INVALID_STATE));

        // Công bố và kiểm tra AT21.1: GV2 xem được, GV1 bị chặn
        as(ADMIN_ID);
        publicationService.publishGradeSheet(s.projectId(), fin.finalizationId(), newAssignmentId,
                projectVersion(s.projectId()), fin.sheetVersion(), "ho-pub");
        as(GV2_ID);
        assertThat(publishedResultQuery.searchPublishedResults(CLASS_ID, new ReportFilter(null, null, null),
                new PageRequest(0, 10, "studentCode", false)).total()).isEqualTo(2);
        as(GV1_ID);
        assertThatThrownBy(() -> publishedResultQuery.searchPublishedResults(CLASS_ID, new ReportFilter(null, null, null),
                new PageRequest(0, 10, "studentCode", false)))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.ACCESS_DENIED));
    }

    @Test
    void uc063PrivateResubmissionExtensionCallsRealMilestoneConsistencyAndAuditRollbackWorksBothWays() throws Exception {
        Instant progDue = Instant.parse("2026-10-25T10:00:00Z");
        Instant progClose = Instant.parse("2026-10-27T10:00:00Z");
        Instant finalDue = Instant.parse("2026-12-01T10:00:00Z");
        Instant finalClose = Instant.parse("2026-12-03T10:00:00Z");
        var s = createMilestonesAndApprovedProject(progDue, progClose, finalDue, finalClose, true);

        // Kiểm tra rollback 2 chiều khi AuditLogWriter lỗi lúc công bố
        control.now = Instant.parse("2026-11-30T03:00:00Z");
        as(SV1_ID);
        submissionService.submit(new SubmissionInput(
                s.projectId(), s.finalId(), MilestoneType.FINAL, s.assignmentId(),
                projectVersion(s.projectId()), 0, v2Key("rb-final"), "Bài", null,
                "rb.zip", "application/zip"), new ByteArrayInputStream(SubmissionFiles.zip(512, 9)));
        control.now = finalClose.plusSeconds(60);
        as(GV1_ID);
        var started = gradingService.beginGrading(s.projectId(), s.assignmentId(), projectVersion(s.projectId()), "rb-start");
        var draft = gradingService.saveDraft(s.projectId(), s.assignmentId(), started.sheetVersion(), List.of(
                new GradeEntryInput(SV1_ID, progressCriterionId, "8", null, false),
                new GradeEntryInput(SV1_ID, productCriterionId, "8", null, false),
                new GradeEntryInput(SV1_ID, reportCriterionId, "8", null, false),
                new GradeEntryInput(SV2_ID, progressCriterionId, "8", null, false),
                new GradeEntryInput(SV2_ID, productCriterionId, "8", null, false),
                new GradeEntryInput(SV2_ID, reportCriterionId, "8", null, false)));
        var fin = gradingService.finalizeGradeSheet(
                s.projectId(), s.assignmentId(), projectVersion(s.projectId()), draft.newVersion(), "rb-fin");

        as(ADMIN_ID);
        Class<? extends RuntimeException> failure = rejectTransitionAudit();
        assertThatThrownBy(() -> publicationService.publishGradeSheet(
                s.projectId(), fin.finalizationId(), s.assignmentId(),
                projectVersion(s.projectId()), fin.sheetVersion(), "rb-pub"))
                .isInstanceOf(failure);
        assertThat(projectStatus(s.projectId())).isEqualTo("GRADED");
        assertThat(sheetStatus(s.projectId())).isEqualTo("FINALIZED");
        assertThat(assignmentQuery.getCurrentAssignment(s.projectId())).isPresent();

        // UC-063: gia hạn riêng kiểm tra thật MilestoneQuery.checkScheduleConsistency
        restoreTransitionAudit();
        control.now = Instant.parse("2026-10-02T01:00:00Z");
        as(SV3_ID);
        assertThat(groupService.change(CLASS_ID, "create", "", "", "Nhóm 2")).isNull();
        long g2 = jdbc.queryForObject("select max(id) from student_groups where name = 'Nhóm 2'", Long.class);
        long p2 = jdbc.queryForObject("select id from projects where group_id = ?", Long.class, g2);
        assertThat(groupService.change(CLASS_ID, "invite", Long.toString(g2), Long.toString(SV4_ID), "")).isNull();
        long inv2 = jdbc.queryForObject("select max(id) from group_invitations where group_id = ?", Long.class, g2);
        as(SV4_ID);
        assertThat(groupService.change(CLASS_ID, "accept", Long.toString(g2), Long.toString(inv2), "")).isNull();
        as(SV3_ID);
        assertThat(requestService.save(CLASS_ID, true, Map.of(
                "project", Long.toString(p2),
                "version", Integer.toString(projectVersion(p2)),
                "title", "Đề tài tự đề xuất 2",
                "description", "Mô tả",
                "objectives", "Mục tiêu",
                "scope", "Phạm vi")).error()).isNull();
        long rev2 = jdbc.queryForObject("select max(id) from registrations where project_id = ?", Long.class, p2);
        as(COORD_ID);
        assertThat(reviewService.decide(CLASS_ID, Map.of(
                "project", Long.toString(p2),
                "revision", Long.toString(rev2),
                "version", Integer.toString(projectVersion(p2)),
                "decision", "REVISION_REQUIRED",
                "reason", "Cần bổ sung",
                "until", "2026-10-13T17:00"), false)).isNull();
        assertThat(jdbc.queryForObject("select count(*) from registration_extensions where project_id = ?", Integer.class, p2))
                .isEqualTo(1);
    }
    protected Class<? extends RuntimeException> rejectTransitionAudit() {
        control.failAudit = true;
        control.failAuditAction = "PROJECT_TRANSITION";
        return IllegalStateException.class;
    }

    protected void restoreTransitionAudit() {
        control.failAudit = false;
        control.failAuditAction = null;
    }
}
