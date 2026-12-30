package vn.edu.ptit.courseproject.assessment.milestone.domain;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassPlan;
import vn.edu.ptit.courseproject.assessment.contracts.dto.EffectiveSchedule;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.contracts.dto.Opportunity;
import vn.edu.ptit.courseproject.assessment.contracts.dto.ProposedPlan;
import vn.edu.ptit.courseproject.assessment.contracts.dto.ScheduleChange;
import vn.edu.ptit.courseproject.assessment.milestone.domain.MilestoneSchedulePolicy.GradingLockInfo;
import vn.edu.ptit.courseproject.assessment.milestone.domain.MilestoneSchedulePolicy.ScheduleWindow;
import vn.edu.ptit.courseproject.assessment.milestone.domain.MilestoneSchedulePolicy.SubmissionTiming;

import static org.assertj.core.api.Assertions.assertThat;

class MilestoneSchedulePolicyTest {

    private static final Instant T0 = Instant.parse("2026-11-01T00:00:00Z");
    private static final Instant DUE = Instant.parse("2026-12-10T11:00:00Z");
    private static final Instant CLOSES = Instant.parse("2026-12-12T11:00:00Z");
    private static final Instant PLAN_START = Instant.parse("2026-10-01T00:00:00Z");
    private static final Instant PLAN_END = Instant.parse("2026-12-31T16:59:00Z");
    private static final Instant REVIEW_DUE = Instant.parse("2026-10-20T00:00:00Z");

    private static ClassPlan plan() {
        return new ClassPlan(1L, PLAN_START, PLAN_END, REVIEW_DUE);
    }

    @Test
    void classifiesExactBoundaryTimestamps_AT07_1_and_AT07_2() {
        // With late window (due < closes)
        assertThat(MilestoneSchedulePolicy.classifySubmissionTime(T0.minusSeconds(1), T0, DUE, CLOSES))
                .isEqualTo(SubmissionTiming.BEFORE_OPEN);
        assertThat(MilestoneSchedulePolicy.classifySubmissionTime(T0, T0, DUE, CLOSES))
                .isEqualTo(SubmissionTiming.ON_TIME);
        assertThat(MilestoneSchedulePolicy.classifySubmissionTime(DUE, T0, DUE, CLOSES))
                .isEqualTo(SubmissionTiming.ON_TIME);
        assertThat(MilestoneSchedulePolicy.classifySubmissionTime(DUE.plusSeconds(1), T0, DUE, CLOSES))
                .isEqualTo(SubmissionTiming.LATE);
        assertThat(MilestoneSchedulePolicy.classifySubmissionTime(CLOSES, T0, DUE, CLOSES))
                .isEqualTo(SubmissionTiming.LATE);
        assertThat(MilestoneSchedulePolicy.classifySubmissionTime(CLOSES.plusSeconds(1), T0, DUE, CLOSES))
                .isEqualTo(SubmissionTiming.CLOSED);

        // No late window (closes == due) -> AT07.2
        assertThat(MilestoneSchedulePolicy.classifySubmissionTime(DUE, T0, DUE, DUE))
                .isEqualTo(SubmissionTiming.ON_TIME);
        assertThat(MilestoneSchedulePolicy.classifySubmissionTime(DUE.plusSeconds(1), T0, DUE, DUE))
                .isEqualTo(SubmissionTiming.CLOSED);
    }

    @Test
    void mergesClassAndProjectExtensionsTakingLaterBound_AT07_8() {
        var milestone = new MilestoneEntity(1L, "Cuối kỳ", MilestoneType.FINAL, T0, DUE, CLOSES, T0);
        // Group A has closes 17/12, class extended only to 15/12 -> Group A keeps 17/12
        var groupExt = new MilestoneExtensionEntity(
                10L, 100L, ExtensionKind.ON_TIME,
                DUE, Instant.parse("2026-12-15T11:00:00Z"),
                CLOSES, Instant.parse("2026-12-17T11:00:00Z"),
                2L, Instant.parse("2026-12-08T00:00:00Z"), "Gia hạn riêng A", Instant.parse("2026-12-08T00:00:00Z"));
        var classExt = new MilestoneExtensionEntity(
                10L, null, ExtensionKind.ON_TIME,
                DUE, Instant.parse("2026-12-14T11:00:00Z"),
                CLOSES, Instant.parse("2026-12-15T11:00:00Z"),
                2L, Instant.parse("2026-12-09T00:00:00Z"), "Gia hạn lớp", Instant.parse("2026-12-09T00:00:00Z"));

        // Use reflection? No need, MilestoneEntity.getId() is null for pure unit entity; verify directly
        EffectiveSchedule effA = MilestoneSchedulePolicy.computeEffectiveSchedule(
                100L, new MilestoneWithId(10L, milestone), List.of(groupExt, classExt), Optional.empty());
        assertThat(effA.dueAt()).isEqualTo(Instant.parse("2026-12-15T11:00:00Z"));
        assertThat(effA.closesAt()).isEqualTo(Instant.parse("2026-12-17T11:00:00Z"));
        assertThat(effA.gradingLocked()).isFalse();

        // Group B has no own extension -> gets class extension
        EffectiveSchedule effB = MilestoneSchedulePolicy.computeEffectiveSchedule(
                200L, new MilestoneWithId(10L, milestone), List.of(groupExt, classExt), Optional.empty());
        assertThat(effB.dueAt()).isEqualTo(Instant.parse("2026-12-14T11:00:00Z"));
        assertThat(effB.closesAt()).isEqualTo(Instant.parse("2026-12-15T11:00:00Z"));
    }

    @Test
    void gradingLockFreezesScheduleAndIgnoresLaterClassExtension_AT07_9() {
        var milestone = new MilestoneWithId(10L,
                new MilestoneEntity(1L, "Cuối kỳ", MilestoneType.FINAL, T0, DUE, CLOSES, T0));
        var afterLockExt = new MilestoneExtensionEntity(
                10L, null, ExtensionKind.ON_TIME,
                DUE, Instant.parse("2026-12-20T11:00:00Z"),
                CLOSES, Instant.parse("2026-12-22T11:00:00Z"),
                2L, Instant.parse("2026-12-15T00:00:00Z"), "Gia hạn lớp sau khóa", Instant.parse("2026-12-15T00:00:00Z"));
        var lock = new GradingLockInfo(99L, Instant.parse("2026-12-13T00:00:00Z"), CLOSES, GradeSheetStatus.DRAFT);

        EffectiveSchedule locked = MilestoneSchedulePolicy.computeEffectiveSchedule(
                100L, milestone, List.of(afterLockExt), Optional.of(lock));
        assertThat(locked.gradingLocked()).isTrue();
        assertThat(locked.dueAt()).isEqualTo(DUE);
        assertThat(locked.closesAt()).isEqualTo(CLOSES);
    }

    @Test
    void validatesMilestoneOrderingAndPlanBounds_AT07_5_AT07_10_AT07_13() {
        var existingFinal = new MilestoneEntity(1L, "Cuối kỳ", MilestoneType.FINAL, T0, DUE, CLOSES, T0);

        // Duplicate FINAL
        var dupFinal = MilestoneSchedulePolicy.validateMilestoneFields(
                "Cuối kỳ 2", MilestoneType.FINAL, T0, DUE, CLOSES, plan(), REVIEW_DUE, List.of(existingFinal));
        assertThat(dupFinal).containsKey("type");

        // Progress closes after Final closes -> AT07.10
        var progAfterFinal = MilestoneSchedulePolicy.validateMilestoneFields(
                "Tiến độ 1", MilestoneType.PROGRESS, T0, DUE, CLOSES.plusSeconds(60),
                plan(), REVIEW_DUE, List.of(existingFinal));
        assertThat(progAfterFinal).containsKey("closesAt");

        // Exceeds class plan -> AT07.13
        var exceedsPlan = MilestoneSchedulePolicy.validateMilestoneFields(
                "Cuối kỳ", MilestoneType.FINAL, T0, DUE, PLAN_END.plusSeconds(60),
                plan(), REVIEW_DUE, List.of());
        assertThat(exceedsPlan).containsKey("closesAt");

        // Progress due not after reviewDueAt
        var beforeReview = MilestoneSchedulePolicy.validateMilestoneFields(
                "Tiến độ 1", MilestoneType.PROGRESS, PLAN_START, REVIEW_DUE, REVIEW_DUE.plusSeconds(3600),
                plan(), REVIEW_DUE, List.of(existingFinal));
        assertThat(beforeReview).containsKey("dueAt");
    }

    @Test
    void validatesExtensionKinds_AT07_7_and_AT07_10() {
        ScheduleWindow effFinal = new ScheduleWindow(T0, DUE, CLOSES);

        // LATE_WINDOW must keep due unchanged and increase closes
        assertThat(MilestoneSchedulePolicy.validateExtension(
                ExtensionKind.LATE_WINDOW, DUE, CLOSES, DUE.plusSeconds(60), CLOSES.plusSeconds(3600),
                "Lý do", plan(), MilestoneType.FINAL, null)).containsKey("dueAfter");
        assertThat(MilestoneSchedulePolicy.validateExtension(
                ExtensionKind.LATE_WINDOW, DUE, CLOSES, DUE, CLOSES,
                "Lý do", plan(), MilestoneType.FINAL, null)).containsKey("closesAfter");

        // ON_TIME must increase due and not shorten closes
        assertThat(MilestoneSchedulePolicy.validateExtension(
                ExtensionKind.ON_TIME, DUE, CLOSES, DUE, CLOSES.plusSeconds(3600),
                "Lý do", plan(), MilestoneType.FINAL, null)).containsKey("dueAfter");
        assertThat(MilestoneSchedulePolicy.validateExtension(
                ExtensionKind.ON_TIME, DUE, CLOSES, DUE.plusSeconds(3600), CLOSES.plusSeconds(7200),
                "Lý do", plan(), MilestoneType.PROGRESS, effFinal)).containsKeys("dueAfter", "closesAfter");

        // Valid ON_TIME within plan
        assertThat(MilestoneSchedulePolicy.validateExtension(
                ExtensionKind.ON_TIME, DUE, CLOSES, DUE.plusSeconds(3600), CLOSES.plusSeconds(7200),
                "Hợp lệ", plan(), MilestoneType.FINAL, null)).isEmpty();
    }

    @Test
    void evaluatesLateAssignmentOpportunity_AT07_14() {
        EffectiveSchedule fin = new EffectiveSchedule(100L, 10L, MilestoneType.FINAL, T0, DUE, CLOSES, false);

        // Assigned after close -> unresolved
        Opportunity afterClose = MilestoneSchedulePolicy.evaluateOpportunity(CLOSES.plusSeconds(60), List.of(fin), false);
        assertThat(afterClose.unresolved()).isTrue();

        // Assigned during late window -> unresolved
        Opportunity inLate = MilestoneSchedulePolicy.evaluateOpportunity(DUE.plusSeconds(60), List.of(fin), false);
        assertThat(inLate.unresolved()).isTrue();

        // Assigned before due, no open exception -> resolved
        Opportunity ok = MilestoneSchedulePolicy.evaluateOpportunity(DUE.minusSeconds(3600), List.of(fin), false);
        assertThat(ok.unresolved()).isFalse();

        // Assigned before due, but open exception not yet verified -> unresolved
        Opportunity openIssue = MilestoneSchedulePolicy.evaluateOpportunity(DUE.minusSeconds(3600), List.of(fin), true);
        assertThat(openIssue.unresolved()).isTrue();
    }

    @Test
    void evaluatesConsistencyDetectsMissingProgressAndLockedOverride() {
        var fin = new MilestoneWithId(10L, new MilestoneEntity(1L, "Cuối kỳ", MilestoneType.FINAL, T0, DUE, CLOSES, T0));
        var proposed = new ProposedPlan(PLAN_START, PLAN_END, null, null, null, REVIEW_DUE,
                List.of(new ScheduleChange(100L, 10L, T0, DUE.plusSeconds(3600), CLOSES.plusSeconds(3600))));
        var lock = new GradingLockInfo(99L, Instant.parse("2026-12-13T00:00:00Z"), CLOSES, GradeSheetStatus.DRAFT);

        var check = MilestoneSchedulePolicy.evaluateConsistency(
                1L, proposed, List.of(fin), Map.of(), Map.of(100L, lock));
        assertThat(check.valid()).isFalse();
        assertThat(check.affectedProjectIds()).contains(100L);
        assertThat(check.blockers()).hasSizeGreaterThanOrEqualTo(2); // missing PROGRESS + locked project
    }

    @Test
    void usesDecisionTimeAndPreservesEvidenceOfAnEarlierOnTimeSubmission() {
        var progress = new EffectiveSchedule(100L, 10L, MilestoneType.PROGRESS, T0, DUE, CLOSES, false);
        var fin = new EffectiveSchedule(100L, 11L, MilestoneType.FINAL, T0,
                DUE.plusSeconds(86400 * 5), CLOSES.plusSeconds(86400 * 5), false);
        var replacementStarted = DUE.plusSeconds(60);
        assertThat(MilestoneSchedulePolicy.evaluateOpportunity(replacementStarted, List.of(progress, fin), false,
                replacementStarted, Set.of(10L)).unresolved()).isFalse();
        assertThat(MilestoneSchedulePolicy.evaluateOpportunity(replacementStarted, List.of(progress, fin), false,
                replacementStarted, Set.of()).unresolved()).isTrue();
        assertThat(MilestoneSchedulePolicy.evaluateOpportunity(T0, List.of(progress, fin), false,
                fin.dueAt(), Set.of(10L)).unresolved()).isTrue();
    }

    @Test
    void proposedClassChangePreservesExistingClassExtension() {
        var progress = new MilestoneWithId(10L,
                new MilestoneEntity(1L, "Tiến độ", MilestoneType.PROGRESS, T0, DUE, CLOSES, T0));
        var fin = new MilestoneWithId(11L,
                new MilestoneEntity(1L, "Cuối kỳ", MilestoneType.FINAL, T0, DUE, CLOSES, T0));
        var extension = new MilestoneExtensionEntity(11L, null, ExtensionKind.ON_TIME,
                DUE, DUE.plusSeconds(7200), CLOSES, CLOSES.plusSeconds(7200), 2L, T0, "Gia hạn lớp", T0);
        var proposed = new ProposedPlan(PLAN_START, PLAN_END, null, null, null, REVIEW_DUE, List.of(
                new ScheduleChange(null, 10L, T0, DUE.plusSeconds(3600), CLOSES.plusSeconds(3600)),
                new ScheduleChange(null, 11L, T0, DUE, CLOSES)));

        assertThat(MilestoneSchedulePolicy.evaluateConsistency(1L, proposed, List.of(progress, fin),
                Map.of(11L, List.of(extension)), Map.of()).valid()).isTrue();
    }

    private static final class MilestoneWithId extends MilestoneEntity {
        private final Long fixedId;

        MilestoneWithId(Long id, MilestoneEntity delegate) {
            super(delegate.getClassId(), delegate.getName(), delegate.getType(),
                    delegate.getOpensAt(), delegate.getDueAt(), delegate.getClosesAt(), delegate.getCreatedAt());
            this.fixedId = id;
        }

        @Override
        public Long getId() {
            return fixedId;
        }
    }
}
