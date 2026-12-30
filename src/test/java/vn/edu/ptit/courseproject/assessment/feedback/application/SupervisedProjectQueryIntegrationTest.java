package vn.edu.ptit.courseproject.assessment.feedback.application;

import java.sql.Timestamp;
import org.junit.jupiter.api.Test;
import vn.edu.ptit.courseproject.assessment.feedback.application.dto.FeedbackInput;
import vn.edu.ptit.courseproject.assessment.milestone.domain.ExtensionKind;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.MilestoneExtensionInput;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport.*;

class SupervisedProjectQueryIntegrationTest extends vn.edu.ptit.courseproject.assessment.feedback.support.FeedbackTestSupport {

    @Test
    void returnsProjectDetailsMembersMilestonesExtensionsAndPaginatedHistory() {
        // Bổ sung sinh viên thứ hai mới (ID=9) vào nhóm A và đánh dấu !inScope để kiểm tra hiển thị theo §3.17
        jdbc.update("insert into users(id, email, full_name, user_type, created_at, updated_at) values (9,'sv4@ptit.edu.vn','Sinh viên 4','STUDENT',now(),now())");
        jdbc.update("""
                insert into accounts(user_id, username, password_hash, must_change_password, credentials_version, enabled, created_at, updated_at)
                values (9, 'sv4', '$2a$10$dummyhashdummyhashdummyhashdummyhashdummyhashdummyhash', false, 1, true, now(), now())
                """);
        jdbc.update("insert into student_profiles(user_id, student_code, created_at, updated_at) values (9,'SV004',now(),now())");
        jdbc.update("insert into class_students(class_id, student_id, in_scope, created_at, updated_at) values (?,?,false,now(),now())",
                CLASS_ID, 9L);
        jdbc.update("insert into group_members(id, group_id, student_id, class_id, joined_at, created_at, updated_at) values (20,?,?,?,'2026-10-03T00:00:00Z',now(),now())",
                GROUP_A_ID, 9L, CLASS_ID);

        // Thêm 10 lần gửi nữa (tổng 12 lần gửi) để kiểm tra phân trang 10 dòng/trang
        for (int rev = 3; rev <= 12; rev++) {
            jdbc.update("""
                    insert into registrations(id, project_id, revision_no, topic_id, submitted_by, submitted_at,
                                              title_snapshot, description_snapshot, objectives_snapshot, scope_snapshot, created_at)
                    values (?, ?, ?, 10, ?, ?, ?, 'Mô tả', 'Mục tiêu', 'Phạm vi', now())
                    """, 10 + rev, PROJECT_A_ID, rev, SV1_ID,
                    Timestamp.from(FIXED_NOW.minusSeconds(3600L * (20 - rev))),
                    "Đề tài A bản " + rev);
        }

        as(COORD_ID);
        milestoneService.extendMilestone(CLASS_ID, progressId, new MilestoneExtensionInput(
                PROJECT_A_ID, ExtensionKind.LATE_WINDOW, null, FIXED_NOW.plusSeconds(8500), "Gia hạn tiến độ", false));

        as(ADVISOR_ID);
        feedbackService.addFeedback(new FeedbackInput(
                PROJECT_A_ID, progressV1.submissionId(), ASSIGNMENT_A_ID, "sp-1", "Góp ý 1"));
        feedbackService.addFeedback(new FeedbackInput(
                PROJECT_A_ID, progressV1.submissionId(), ASSIGNMENT_A_ID, "sp-2", "Góp ý 2"));

        var page0 = supervisedProjectQueryService.viewProject(PROJECT_A_ID, 0);
        assertThat(page0.historicalReadOnly()).isFalse();
        assertThat(page0.advisorName()).isEqualTo("GV Hướng dẫn");
        assertThat(page0.latestRegistration().revisionNo()).isEqualTo(12);
        assertThat(page0.registrationHistory().total()).isEqualTo(12L);
        assertThat(page0.registrationHistory().items()).hasSize(10);
        assertThat(page0.members()).hasSize(2);
        assertThat(page0.members().get(0).leader()).isTrue();
        assertThat(page0.members().get(0).inScope()).isTrue();
        assertThat(page0.members().get(1).leader()).isFalse();
        assertThat(page0.members().get(1).inScope()).isFalse();
        assertThat(page0.extensions()).hasSize(1);
        assertThat(page0.gradingLock()).isNull();

        var progSummary = page0.milestones().stream()
                .filter(m -> m.milestoneId().equals(progressId)).findFirst().orElseThrow();
        assertThat(progSummary.latestVersionNo()).isEqualTo(1);
        assertThat(progSummary.feedbackCount()).isEqualTo(2L);

        // Trang 1 vẫn giữ latestRegistration là lần gửi mới nhất (#12)
        var page1 = supervisedProjectQueryService.viewProject(PROJECT_A_ID, 1);
        assertThat(page1.latestRegistration().revisionNo()).isEqualTo(12);
        assertThat(page1.registrationHistory().items()).hasSize(2);
    }

    @Test
    void enforcesHistoricalReadOnlyModeAndHidesGradingLockOnNotCompleted() {
        // Thay GVHD từ ADVISOR -> OTHER rồi kết thúc hồ sơ COMPLETED
        replaceSupervisor(PROJECT_A_ID, ASSIGNMENT_A_ID, OTHER_LECTURER_ID, 495L, FIXED_NOW.plusSeconds(10));
        lockGrading(jdbc, PROJECT_A_ID, 495L, finalV1.submissionId(),
                FIXED_NOW.plusSeconds(15), FIXED_NOW.plusSeconds(10800), "PUBLISHED");
        closeProject(PROJECT_A_ID, 495L, "COMPLETED", FIXED_NOW.plusSeconds(20));

        // GVHD cũ bị thay mất quyền hoàn toàn
        as(ADVISOR_ID);
        assertThatThrownBy(() -> supervisedProjectQueryService.viewProject(PROJECT_A_ID, 0))
                .isInstanceOf(ContractException.class)
                .extracting(e -> ((ContractException) e).code())
                .isEqualTo(ErrorCode.ACCESS_DENIED);

        // GVHD cuối cùng xem ở chế độ chỉ đọc và thấy thông tin khóa chấm
        as(OTHER_LECTURER_ID);
        var completed = supervisedProjectQueryService.viewProject(PROJECT_A_ID, 0);
        assertThat(completed.historicalReadOnly()).isTrue();
        assertThat(completed.assignment().endedAt()).isNotNull();
        assertThat(completed.gradingLock()).isNotNull();

        // Hồ sơ NOT_COMPLETED không trả gradingLock
        closeProject(PROJECT_B_ID, ASSIGNMENT_B_ID, "NOT_COMPLETED", FIXED_NOW.plusSeconds(30));
        as(ADVISOR_ID);
        var notCompleted = supervisedProjectQueryService.viewProject(PROJECT_B_ID, 0);
        assertThat(notCompleted.historicalReadOnly()).isTrue();
        assertThat(notCompleted.gradingLock()).isNull();
    }

    @Test
    void deniesStudentsAdminCoordinatorAndInvalidPageNumber() {
        for (long denied : new long[]{SV1_ID, ADMIN_ID, COORD_ID, LOCKED_LECTURER_ID}) {
            as(denied);
            assertThatThrownBy(() -> supervisedProjectQueryService.viewProject(PROJECT_A_ID, 0))
                    .isInstanceOf(ContractException.class)
                    .extracting(e -> ((ContractException) e).code())
                    .isEqualTo(ErrorCode.ACCESS_DENIED);
        }

        as(ADVISOR_ID);
        assertThatThrownBy(() -> supervisedProjectQueryService.viewProject(PROJECT_A_ID, -1))
                .isInstanceOf(ContractException.class)
                .extracting(e -> ((ContractException) e).code())
                .isEqualTo(ErrorCode.VALIDATION_FAILED);
    }
}
