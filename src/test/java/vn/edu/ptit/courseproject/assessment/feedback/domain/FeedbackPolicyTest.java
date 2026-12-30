package vn.edu.ptit.courseproject.assessment.feedback.domain;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.assessment.contracts.dto.EffectiveSchedule;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FeedbackPolicyTest {

    private static final Instant OPENS = Instant.parse("2026-12-01T00:00:00Z");
    private static final Instant DUE = Instant.parse("2026-12-10T00:00:00Z");
    private static final Instant CLOSES = Instant.parse("2026-12-12T00:00:00Z");

    private static EffectiveSchedule schedule(Instant opens, Instant due, Instant closes, boolean locked) {
        return new EffectiveSchedule(300L, 10L, MilestoneType.PROGRESS, opens, due, closes, locked);
    }

    @Test
    void validatesAndNormalizesContentByUnicodeCodePoints() {
        assertThat(FeedbackPolicy.normalizeAndValidateContent("Nhận xét\r\ndòng 2\rdòng 3"))
                .isEqualTo("Nhận xét\ndòng 2\ndòng 3");

        String vi2000 = "đ".repeat(2000);
        assertThat(FeedbackPolicy.normalizeAndValidateContent(vi2000)).hasSize(2000);

        String emoji2000 = "😀".repeat(2000);
        assertThat(FeedbackPolicy.normalizeAndValidateContent(emoji2000).codePointCount(0, emoji2000.length()))
                .isEqualTo(2000);

        String crlfWithinLimit = "a".repeat(1998) + "\r\n" + "b";
        assertThat(FeedbackPolicy.normalizeAndValidateContent(crlfWithinLimit)).hasSize(2000);

        for (String invalid : new String[]{null, "", "   \t\n  ", "a\0b", "đ".repeat(2001), "😀".repeat(2001)}) {
            assertThatThrownBy(() -> FeedbackPolicy.normalizeAndValidateContent(invalid))
                    .isInstanceOf(ContractException.class)
                    .extracting(e -> ((ContractException) e).code())
                    .isEqualTo(ErrorCode.VALIDATION_FAILED);
        }
    }

    @Test
    void validatesRequestKeyAndAssignmentId() {
        assertThat(FeedbackPolicy.validateRequestKey("req-001")).isEqualTo("req-001");
        assertThat(FeedbackPolicy.validateRequestKey("k".repeat(100))).hasSize(100);
        assertThat(FeedbackPolicy.validateAssignmentId(400L)).isEqualTo(400L);

        for (String badKey : new String[]{null, "", " req", "req ", "req\n1", "k".repeat(101), "a\u0007b"}) {
            assertThatThrownBy(() -> FeedbackPolicy.validateRequestKey(badKey))
                    .isInstanceOf(ContractException.class)
                    .extracting(e -> ((ContractException) e).code())
                    .isEqualTo(ErrorCode.VALIDATION_FAILED);
        }
        for (Long badId : new Long[]{null, 0L, -5L}) {
            assertThatThrownBy(() -> FeedbackPolicy.validateAssignmentId(badId))
                    .isInstanceOf(ContractException.class)
                    .extracting(e -> ((ContractException) e).code())
                    .isEqualTo(ErrorCode.VALIDATION_FAILED);
        }
    }

    @Test
    void enforcesInclusiveWindowBoundariesWithAndWithoutLateWindow() {
        EffectiveSchedule withLate = schedule(OPENS, DUE, CLOSES, false);
        assertThatCode(() -> FeedbackPolicy.requireWritableWindow(
                ClassStatus.ACTIVE, ProjectStatus.IN_PROGRESS, withLate, OPENS)).doesNotThrowAnyException();
        assertThatCode(() -> FeedbackPolicy.requireWritableWindow(
                ClassStatus.ACTIVE, ProjectStatus.IN_PROGRESS, withLate, DUE)).doesNotThrowAnyException();
        assertThatCode(() -> FeedbackPolicy.requireWritableWindow(
                ClassStatus.ACTIVE, ProjectStatus.IN_PROGRESS, withLate, DUE.plusNanos(1000))).doesNotThrowAnyException();
        assertThatCode(() -> FeedbackPolicy.requireWritableWindow(
                ClassStatus.ACTIVE, ProjectStatus.FINAL_SUBMITTED, withLate, CLOSES)).doesNotThrowAnyException();

        assertThatThrownBy(() -> FeedbackPolicy.requireWritableWindow(
                ClassStatus.ACTIVE, ProjectStatus.IN_PROGRESS, withLate, OPENS.minusNanos(1000)))
                .isInstanceOf(ContractException.class)
                .extracting(e -> ((ContractException) e).code())
                .isEqualTo(ErrorCode.DEADLINE_VIOLATION);
        assertThatThrownBy(() -> FeedbackPolicy.requireWritableWindow(
                ClassStatus.ACTIVE, ProjectStatus.IN_PROGRESS, withLate, CLOSES.plusNanos(1000)))
                .isInstanceOf(ContractException.class)
                .extracting(e -> ((ContractException) e).code())
                .isEqualTo(ErrorCode.DEADLINE_VIOLATION);

        EffectiveSchedule noLate = schedule(OPENS, DUE, DUE, false);
        assertThatCode(() -> FeedbackPolicy.requireWritableWindow(
                ClassStatus.ACTIVE, ProjectStatus.IN_PROGRESS, noLate, DUE)).doesNotThrowAnyException();
        assertThatThrownBy(() -> FeedbackPolicy.requireWritableWindow(
                ClassStatus.ACTIVE, ProjectStatus.IN_PROGRESS, noLate, DUE.plusNanos(1000)))
                .isInstanceOf(ContractException.class)
                .extracting(e -> ((ContractException) e).code())
                .isEqualTo(ErrorCode.DEADLINE_VIOLATION);
    }

    @Test
    void rejectsNonWritableClassProjectAndGradingLockStates() {
        EffectiveSchedule open = schedule(OPENS, DUE, CLOSES, false);
        EffectiveSchedule locked = schedule(OPENS, DUE, CLOSES, true);

        for (ClassStatus status : new ClassStatus[]{ClassStatus.PREPARING, ClassStatus.CLOSED}) {
            assertThatThrownBy(() -> FeedbackPolicy.requireWritableWindow(
                    status, ProjectStatus.IN_PROGRESS, open, DUE))
                    .isInstanceOf(ContractException.class)
                    .extracting(e -> ((ContractException) e).code())
                    .isEqualTo(ErrorCode.INVALID_STATE);
        }
        for (ProjectStatus status : new ProjectStatus[]{
                ProjectStatus.DRAFT, ProjectStatus.SUBMITTED, ProjectStatus.REVISION_REQUIRED,
                ProjectStatus.REJECTED, ProjectStatus.APPROVED, ProjectStatus.GRADING,
                ProjectStatus.GRADED, ProjectStatus.COMPLETED, ProjectStatus.NOT_COMPLETED}) {
            assertThatThrownBy(() -> FeedbackPolicy.requireWritableWindow(
                    ClassStatus.ACTIVE, status, open, DUE))
                    .isInstanceOf(ContractException.class)
                    .extracting(e -> ((ContractException) e).code())
                    .isEqualTo(ErrorCode.INVALID_STATE);
        }
        assertThatThrownBy(() -> FeedbackPolicy.requireWritableWindow(
                ClassStatus.ACTIVE, ProjectStatus.FINAL_SUBMITTED, locked, DUE))
                .isInstanceOf(ContractException.class)
                .extracting(e -> ((ContractException) e).code())
                .isEqualTo(ErrorCode.INVALID_STATE);

        assertThat(FeedbackPolicy.readOnlyReason(ClassStatus.ACTIVE, ProjectStatus.IN_PROGRESS, open, DUE, false))
                .isNull();
        assertThat(FeedbackPolicy.readOnlyReason(ClassStatus.ACTIVE, ProjectStatus.COMPLETED, open, DUE, true))
                .contains("Giảng viên hướng dẫn cuối cùng");
        assertThat(FeedbackPolicy.readOnlyReason(ClassStatus.CLOSED, ProjectStatus.IN_PROGRESS, open, DUE, false))
                .contains("Lớp học phần đã kết thúc");
        assertThat(FeedbackPolicy.readOnlyReason(ClassStatus.ACTIVE, ProjectStatus.GRADING, locked, DUE, false))
                .contains("khóa chấm");
        assertThat(FeedbackPolicy.readOnlyReason(ClassStatus.ACTIVE, ProjectStatus.IN_PROGRESS, open, OPENS.minusSeconds(1), false))
                .contains("chưa đến");
        assertThat(FeedbackPolicy.readOnlyReason(ClassStatus.ACTIVE, ProjectStatus.IN_PROGRESS, open, CLOSES.plusSeconds(1), false))
                .contains("đóng nhận bài");
    }
}
