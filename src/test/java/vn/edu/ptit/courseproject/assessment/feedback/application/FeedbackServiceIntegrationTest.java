package vn.edu.ptit.courseproject.assessment.feedback.application;

import java.io.IOException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.feedback.application.dto.FeedbackInput;
import vn.edu.ptit.courseproject.assessment.feedback.application.dto.FeedbackReceipt;
import vn.edu.ptit.courseproject.assessment.feedback.support.FeedbackTestSupport;
import vn.edu.ptit.courseproject.assessment.milestone.domain.ExtensionKind;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.MilestoneExtensionInput;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport.*;

class FeedbackServiceIntegrationTest extends FeedbackTestSupport {

    @Test
    void recordsMultipleFeedbacksOnProgressAndFinalVersionsAndSurvivesStudentResubmission() throws IOException {
        as(ADVISOR_ID);
        FeedbackReceipt first = feedbackService.addFeedback(new FeedbackInput(
                PROJECT_A_ID, progressV1.submissionId(), ASSIGNMENT_A_ID, "k1", "Nhận xét lần 1"));
        control.now = FIXED_NOW.plusSeconds(10);
        FeedbackReceipt second = feedbackService.addFeedback(new FeedbackInput(
                PROJECT_A_ID, progressV1.submissionId(), ASSIGNMENT_A_ID, "k2", "Nhận xét lần 2"));
        assertThat(second.feedbackId()).isNotEqualTo(first.feedbackId());
        assertThat(rows("feedbacks")).isEqualTo(2);
        assertThat(rows("request_deduplications")).isEqualTo(4); // 2 submit + 2 feedback
        assertThat(jdbc.queryForObject(
                "select count(*) from audit_logs where action = 'FEEDBACK' and entity_type = 'FEEDBACK'",
                Integer.class)).isEqualTo(2);

        // Sinh viên nộp bản tiến độ v2 (tăng phiên bản mốc) và nộp cuối kỳ v2 (dù đã FINAL_SUBMITTED)
        as(SV1_ID);
        var progressV2 = send(input(progressId, MilestoneType.PROGRESS, 2, 1, "fb-prog-2"), 21);
        send(input(finalId, MilestoneType.FINAL, 2, 1, "fb-final-2"), 22);

        // GVHD vẫn phản hồi được trên bản cũ progressV1 khi mốc tiến độ còn mở (F1 & F2)
        as(ADVISOR_ID);
        control.now = FIXED_NOW.plusSeconds(20);
        FeedbackReceipt onOld = feedbackService.addFeedback(new FeedbackInput(
                PROJECT_A_ID, progressV1.submissionId(), ASSIGNMENT_A_ID, "k3", "Đối chiếu lại v1"));
        assertThat(onOld.replayed()).isFalse();

        // Xem phản hồi v1 hiển thị banner có bản mới hơn v2 và bộ chuyển nhanh
        var viewV1 = feedbackQueryService.viewSubmissionFeedbacks(PROJECT_A_ID, progressV1.submissionId());
        assertThat(viewV1.newerVersionExists()).isTrue();
        assertThat(viewV1.latestVersionNo()).isEqualTo(2);
        assertThat(viewV1.latestSubmissionId()).isEqualTo(progressV2.submissionId());
        assertThat(viewV1.milestoneVersions()).hasSize(2);
        assertThat(viewV1.feedbacks()).hasSize(3);
        assertThat(viewV1.feedbacks().get(0).feedbackId()).isEqualTo(first.feedbackId());
        assertThat(viewV1.feedbacks().get(2).feedbackId()).isEqualTo(onOld.feedbackId());

        // Đếm gộp số phản hồi theo tập submissionId
        Map<Long, Long> counts = feedbackQueryService.countBySubmissionIds(
                List.of(progressV1.submissionId(), progressV2.submissionId(), finalV1.submissionId()));
        assertThat(counts.get(progressV1.submissionId())).isEqualTo(3L);
        assertThat(counts.getOrDefault(progressV2.submissionId(), 0L)).isEqualTo(0L);
    }

    @Test
    void enforcesPerMilestoneWindowExtensionsAndGradingLock() {
        // Đóng mốc tiến độ (closesAt = FIXED_NOW + 7200), giữ mốc cuối kỳ mở (closesAt = FIXED_NOW + 10800)
        control.now = FIXED_NOW.plusSeconds(7201);
        as(ADVISOR_ID);
        assertThatThrownBy(() -> feedbackService.addFeedback(new FeedbackInput(
                PROJECT_A_ID, progressV1.submissionId(), ASSIGNMENT_A_ID, "closed-p", "Trễ hạn")))
                .isInstanceOf(ContractException.class)
                .extracting(e -> ((ContractException) e).code())
                .isEqualTo(ErrorCode.DEADLINE_VIOLATION);

        // Mốc cuối kỳ vẫn mở -> cho phép phản hồi bình thường
        FeedbackReceipt onFinal = feedbackService.addFeedback(new FeedbackInput(
                PROJECT_A_ID, finalV1.submissionId(), ASSIGNMENT_A_ID, "open-f", "Góp ý cuối kỳ"));
        assertThat(onFinal.milestoneId()).isEqualTo(finalId);

        // Gia hạn riêng cho nhóm ở mốc tiến độ -> mở lại cửa sổ phản hồi đúng hạn mới
        as(COORD_ID);
        milestoneService.extendMilestone(CLASS_ID, progressId, new MilestoneExtensionInput(
                PROJECT_A_ID, ExtensionKind.LATE_WINDOW,
                null, FIXED_NOW.plusSeconds(9000), "Gia hạn cho nhóm A", false));
        as(ADVISOR_ID);
        FeedbackReceipt afterExtend = feedbackService.addFeedback(new FeedbackInput(
                PROJECT_A_ID, progressV1.submissionId(), ASSIGNMENT_A_ID, "ext-p", "Phản hồi sau gia hạn"));
        assertThat(afterExtend.milestoneId()).isEqualTo(progressId);

        // Khóa chấm -> chặn ngay phản hồi mới
        lockGrading(jdbc, PROJECT_A_ID, ASSIGNMENT_A_ID, finalV1.submissionId(),
                control.now, FIXED_NOW.plusSeconds(10800), "DRAFT");
        assertThatThrownBy(() -> feedbackService.addFeedback(new FeedbackInput(
                PROJECT_A_ID, finalV1.submissionId(), ASSIGNMENT_A_ID, "after-lock", "Sau khóa chấm")))
                .isInstanceOf(ContractException.class)
                .extracting(e -> ((ContractException) e).code())
                .isEqualTo(ErrorCode.INVALID_STATE);
    }

    @Test
    void rollsBackFeedbackAndDeduplicationWhenAuditLogFails() {
        int beforeFeedback = rows("feedbacks");
        int beforeDedup = rows("request_deduplications");
        control.failAudit = true;

        as(ADVISOR_ID);
        assertThatThrownBy(() -> feedbackService.addFeedback(new FeedbackInput(
                PROJECT_A_ID, progressV1.submissionId(), ASSIGNMENT_A_ID, "audit-fail", "Sẽ rollback")))
                .isInstanceOf(IllegalStateException.class);

        assertThat(rows("feedbacks")).isEqualTo(beforeFeedback);
        assertThat(rows("request_deduplications")).isEqualTo(beforeDedup);
    }

    @Test
    void preservesOriginalAuthorAndMarksFormerSupervisorAfterReplacementAndReadsLegacyRowsWithoutDedup() {
        as(ADVISOR_ID);
        feedbackService.addFeedback(new FeedbackInput(
                PROJECT_A_ID, progressV1.submissionId(), ASSIGNMENT_A_ID, "old-gv", "Nhận xét từ GVHD cũ"));

        // Chèn một phản hồi kiểu seed CPM01 không có request_deduplications
        jdbc.update("""
                insert into feedbacks(submission_id, lecturer_id, content, created_at)
                values (?, ?, 'Phản hồi mẫu không có dedup', ?)
                """, progressV1.submissionId(), ADVISOR_ID, Timestamp.from(FIXED_NOW.plusSeconds(5)));

        // Thay GVHD sang OTHER_LECTURER_ID
        replaceSupervisor(PROJECT_A_ID, ASSIGNMENT_A_ID, OTHER_LECTURER_ID, 499L, FIXED_NOW.plusSeconds(30));

        // GVHD cũ mất quyền đọc và ghi
        as(ADVISOR_ID);
        assertThatThrownBy(() -> feedbackQueryService.viewSubmissionFeedbacks(PROJECT_A_ID, progressV1.submissionId()))
                .isInstanceOf(ContractException.class)
                .extracting(e -> ((ContractException) e).code())
                .isEqualTo(ErrorCode.ACCESS_DENIED);
        assertThatThrownBy(() -> feedbackService.addFeedback(new FeedbackInput(
                PROJECT_A_ID, progressV1.submissionId(), ASSIGNMENT_A_ID, "old-write", "Không được phép")))
                .isInstanceOf(ContractException.class)
                .extracting(e -> ((ContractException) e).code())
                .isEqualTo(ErrorCode.ACCESS_DENIED);

        // GVHD mới thêm phản hồi mới và thấy nhãn "Giảng viên hướng dẫn trước đó" trên phản hồi của GV cũ
        as(OTHER_LECTURER_ID);
        control.now = FIXED_NOW.plusSeconds(60);
        feedbackService.addFeedback(new FeedbackInput(
                PROJECT_A_ID, progressV1.submissionId(), 499L, "new-gv", "Nhận xét từ GVHD mới"));

        var advisorView = feedbackQueryService.viewSubmissionFeedbacks(PROJECT_A_ID, progressV1.submissionId());
        assertThat(advisorView.feedbacks()).hasSize(3);
        assertThat(advisorView.feedbacks().get(0).lecturerName()).isEqualTo("GV Hướng dẫn");
        assertThat(advisorView.feedbacks().get(0).formerSupervisor()).isTrue();
        assertThat(advisorView.feedbacks().get(1).content()).isEqualTo("Phản hồi mẫu không có dedup");
        assertThat(advisorView.feedbacks().get(1).formerSupervisor()).isTrue();
        assertThat(advisorView.feedbacks().get(2).lecturerName()).isEqualTo("GV Khác");
        assertThat(advisorView.feedbacks().get(2).formerSupervisor()).isFalse();

        // Sinh viên cũng thấy đúng tên gốc và nhãn GVHD trước đó
        as(SV1_ID);
        var studentView = feedbackQueryService.viewSubmissionFeedbacks(PROJECT_A_ID, progressV1.submissionId());
        assertThat(studentView.student()).isTrue();
        assertThat(studentView.canAddFeedback()).isFalse();
        assertThat(studentView.currentAssignmentId()).isNull();
        assertThat(studentView.feedbacks().get(0).formerSupervisor()).isTrue();
        assertThat(studentView.feedbacks().get(2).formerSupervisor()).isFalse();
    }

    @Test
    void rejectsSubmissionIdBelongingToAnotherProjectWithNotFound() {
        as(ADVISOR_ID);
        assertThatThrownBy(() -> feedbackQueryService.viewSubmissionFeedbacks(PROJECT_B_ID, progressV1.submissionId()))
                .isInstanceOf(ContractException.class)
                .extracting(e -> ((ContractException) e).code())
                .isEqualTo(ErrorCode.RESOURCE_NOT_FOUND);
        assertThatThrownBy(() -> feedbackService.addFeedback(new FeedbackInput(
                PROJECT_B_ID, progressV1.submissionId(), ASSIGNMENT_B_ID, "cross", "Sai hồ sơ")))
                .isInstanceOf(ContractException.class)
                .extracting(e -> ((ContractException) e).code())
                .isEqualTo(ErrorCode.RESOURCE_NOT_FOUND);
    }

    @Test
    void allowsExactCloseBoundaryAndRejectsOneMicrosecondAfter() {
        Instant closesAt = FIXED_NOW.plusSeconds(7200);
        control.now = closesAt;
        as(ADVISOR_ID);
        FeedbackReceipt atClose = feedbackService.addFeedback(new FeedbackInput(
                PROJECT_A_ID, progressV1.submissionId(), ASSIGNMENT_A_ID, "at-close", "Đúng lúc đóng"));
        assertThat(atClose.createdAt()).isEqualTo(closesAt);

        control.now = closesAt.plusNanos(1000);
        assertThatThrownBy(() -> feedbackService.addFeedback(new FeedbackInput(
                PROJECT_A_ID, progressV1.submissionId(), ASSIGNMENT_A_ID, "after-close", "Sau 1 µs")))
                .isInstanceOf(ContractException.class)
                .extracting(e -> ((ContractException) e).code())
                .isEqualTo(ErrorCode.DEADLINE_VIOLATION);
    }
}
