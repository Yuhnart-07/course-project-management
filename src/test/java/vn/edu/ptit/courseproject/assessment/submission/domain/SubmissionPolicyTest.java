package vn.edu.ptit.courseproject.assessment.submission.domain;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import vn.edu.ptit.courseproject.assessment.contracts.dto.*;
import vn.edu.ptit.courseproject.assessment.submission.application.dto.SubmissionInput;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.shared.exception.*;

import static org.assertj.core.api.Assertions.*;

class SubmissionPolicyTest {
    private final Instant opens = Instant.parse("2026-12-10T00:00:00Z");
    private final Instant due = opens.plusSeconds(3600);
    private final Instant closes = due.plusSeconds(3600);
    private final EffectiveSchedule schedule = new EffectiveSchedule(1L, 2L, MilestoneType.PROGRESS,
            opens, due, closes, false);

    @Test
    void inclusiveBoundariesAndNoLateWindow() {
        assertThat(check(schedule, opens)).isFalse();
        assertThat(check(schedule, due)).isFalse();
        assertThat(check(schedule, due.plusNanos(1000))).isTrue();
        assertThat(check(schedule, closes)).isTrue();
        assertCode(() -> check(schedule, opens.minusNanos(1000)), ErrorCode.DEADLINE_VIOLATION);
        assertCode(() -> check(schedule, closes.plusNanos(1000)), ErrorCode.DEADLINE_VIOLATION);
        var instant = new EffectiveSchedule(1L, 2L, MilestoneType.PROGRESS, due, due, due, false);
        assertThat(check(instant, due)).isFalse();
        assertCode(() -> check(instant, due.minusNanos(1000)), ErrorCode.DEADLINE_VIOLATION);
        assertCode(() -> check(instant, due.plusNanos(1000)), ErrorCode.DEADLINE_VIOLATION);
        var noLate = new EffectiveSchedule(1L, 2L, MilestoneType.PROGRESS, opens, due, due, false);
        assertThat(check(noLate, due)).isFalse();
        assertCode(() -> check(noLate, due.plusNanos(1000)), ErrorCode.DEADLINE_VIOLATION);
    }

    @Test
    void everyOtherStateAndGradingLockRejectNewVersions() {
        for (var status : ProjectStatus.values()) {
            if (status == ProjectStatus.IN_PROGRESS || status == ProjectStatus.FINAL_SUBMITTED) {
                assertThat(SubmissionPolicy.classify(ClassStatus.ACTIVE, status, schedule, opens)).isFalse();
            } else {
                assertCode(() -> SubmissionPolicy.classify(ClassStatus.ACTIVE, status, schedule, opens),
                        ErrorCode.INVALID_STATE);
            }
        }
        assertCode(() -> SubmissionPolicy.classify(ClassStatus.CLOSED, ProjectStatus.IN_PROGRESS, schedule, opens),
                ErrorCode.INVALID_STATE);
        var locked = new EffectiveSchedule(1L, 2L, MilestoneType.PROGRESS, opens, due, closes, true);
        assertCode(() -> check(locked, opens), ErrorCode.INVALID_STATE);
    }

    @Test
    void optionalTextAndCodePointLimits() {
        assertThatCode(() -> SubmissionPolicy.validate(input("😀".repeat(4999), "😀".repeat(2047)))).doesNotThrowAnyException();
        assertThatCode(() -> SubmissionPolicy.validate(input(null, null))).doesNotThrowAnyException();
        assertThatCode(() -> SubmissionPolicy.validate(input("😀".repeat(5000), "a".repeat(2048))))
                .doesNotThrowAnyException();
        assertCode(() -> SubmissionPolicy.validate(input("😀".repeat(5001), null)), ErrorCode.VALIDATION_FAILED);
        assertCode(() -> SubmissionPolicy.validate(input("", "a".repeat(2049))), ErrorCode.VALIDATION_FAILED);
    }

    private SubmissionInput input(String description, String url) {
        return new SubmissionInput(1L, 2L, MilestoneType.PROGRESS, 400L, 0, 0,
                "request", description, url, "report.pdf", "application/pdf");
    }

    private boolean check(EffectiveSchedule effective, Instant time) {
        return SubmissionPolicy.classify(ClassStatus.ACTIVE, ProjectStatus.FINAL_SUBMITTED, effective, time);
    }

    private static void assertCode(Runnable action, ErrorCode code) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(ContractException.class,
                error -> assertThat(error.code()).isEqualTo(code));
    }
}
