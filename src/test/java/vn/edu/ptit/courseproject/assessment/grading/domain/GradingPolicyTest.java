package vn.edu.ptit.courseproject.assessment.grading.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.academic.contracts.dto.Criterion;
import vn.edu.ptit.courseproject.academic.contracts.dto.CriterionCode;
import vn.edu.ptit.courseproject.academic.contracts.dto.Rubric;
import vn.edu.ptit.courseproject.assessment.contracts.dto.EffectiveSchedule;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.grading.domain.GradingPolicy.GradeItemRecord;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.registration.contracts.dto.StudentSummary;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GradingPolicyTest {

    private static final Instant LOCKED_AT = Instant.parse("2026-10-01T00:00:00Z");
    private static final Instant OPENS = Instant.parse("2026-10-10T00:00:00Z");
    private static final Instant DUE = Instant.parse("2026-10-20T00:00:00Z");
    private static final Instant CLOSES = Instant.parse("2026-10-25T00:00:00Z");

    private static final List<Criterion> DEFAULT_CRITERIA = List.of(
            new Criterion(1L, CriterionCode.PROGRESS, "Tiến độ", BigDecimal.valueOf(20)),
            new Criterion(2L, CriterionCode.PRODUCT, "Sản phẩm", BigDecimal.valueOf(50)),
            new Criterion(3L, CriterionCode.REPORT, "Báo cáo", BigDecimal.valueOf(30)));

    @Test
    void parsesStrictScoreFormatAndBounds() {
        assertThat(GradingPolicy.parseScore("0")).isEqualByComparingTo("0.00");
        assertThat(GradingPolicy.parseScore(" 8.5 ")).isEqualByComparingTo("8.50");
        assertThat(GradingPolicy.parseScore("10.00")).isEqualByComparingTo("10.00");
        assertThat(GradingPolicy.parseScore("8.01")).isEqualByComparingTo("8.01");

        for (String bad : new String[]{"", " ", "-0.01", "10.01", "11", "8.125", "1e1", "+8", "8,5", "abc"}) {
            assertThatThrownBy(() -> GradingPolicy.parseScore(bad))
                    .isInstanceOfSatisfying(ContractException.class,
                            ex -> assertThat(ex.code()).isEqualTo(ErrorCode.VALIDATION_FAILED));
        }
    }

    @Test
    void normalizesCommentAndReasonByUnicodeCodePoints() {
        assertThat(GradingPolicy.normalizeComment(null)).isNull();
        assertThat(GradingPolicy.normalizeComment("   \t\r\n  ")).isNull();
        String viet = "ể".repeat(2000);
        assertThat(GradingPolicy.normalizeComment(viet)).hasSize(2000);
        String withCrlf = "a\r\nb".repeat(500);
        assertThat(GradingPolicy.normalizeComment(withCrlf)).doesNotContain("\r");
        assertThat(GradingPolicy.normalizeComment("😀".repeat(2000)).codePointCount(0, 4000)).isEqualTo(2000);

        assertThatThrownBy(() -> GradingPolicy.normalizeComment("a".repeat(2001)))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.VALIDATION_FAILED));
        assertThatThrownBy(() -> GradingPolicy.normalizeComment("ok\0bad"))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.VALIDATION_FAILED));
        assertThatThrownBy(() -> GradingPolicy.normalizeReason("   "))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.VALIDATION_FAILED));
        assertThat(GradingPolicy.normalizeReason("  Lý do\r\nhợp lệ  ")).isEqualTo("Lý do\nhợp lệ");
    }

    @Test
    void validatesLockedRubricStrictly() {
        Rubric valid = new Rubric(1L, DEFAULT_CRITERIA, LOCKED_AT);
        assertThat(GradingPolicy.validateLockedRubric(valid)).isSameAs(valid);

        assertThatThrownBy(() -> GradingPolicy.validateLockedRubric(new Rubric(1L, DEFAULT_CRITERIA, null)))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.INVALID_STATE));
        assertThatThrownBy(() -> GradingPolicy.validateLockedRubric(new Rubric(1L, List.of(
                new Criterion(1L, CriterionCode.PROGRESS, "Tiến độ", BigDecimal.valueOf(50)),
                new Criterion(2L, CriterionCode.PRODUCT, "Sản phẩm", BigDecimal.valueOf(50))), LOCKED_AT)))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.INVALID_STATE));
        assertThatThrownBy(() -> GradingPolicy.validateLockedRubric(new Rubric(1L, List.of(
                new Criterion(1L, CriterionCode.PROGRESS, "Tiến độ", BigDecimal.valueOf(20)),
                new Criterion(2L, CriterionCode.PRODUCT, "Sản phẩm", BigDecimal.valueOf(50)),
                new Criterion(3L, CriterionCode.REPORT, "Báo cáo", BigDecimal.valueOf(29))), LOCKED_AT)))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.INVALID_STATE));
        assertThatThrownBy(() -> GradingPolicy.validateLockedRubric(new Rubric(1L, List.of(
                new Criterion(1L, CriterionCode.PROGRESS, "Tiến độ", BigDecimal.ZERO),
                new Criterion(2L, CriterionCode.PRODUCT, "Sản phẩm", BigDecimal.valueOf(50)),
                new Criterion(3L, CriterionCode.REPORT, "Báo cáo", BigDecimal.valueOf(50))), LOCKED_AT)))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.INVALID_STATE));
    }

    @Test
    void calculatesWeightedTotalsWithSingleHalfUpRounding() {
        // AT10.2: 20/50/30 with 8, 9, 7 -> 8.20
        assertThat(GradingPolicy.calculateWeightedTotal(
                Map.of(1L, new BigDecimal("8.00"), 2L, new BigDecimal("9.00"), 3L, new BigDecimal("7.00")),
                DEFAULT_CRITERIA)).isEqualTo(new BigDecimal("8.20"));

        // AT10.3: 30/40/30 with 8, 9, 7 -> 8.10
        List<Criterion> custom = List.of(
                new Criterion(1L, CriterionCode.PROGRESS, "Tiến độ", BigDecimal.valueOf(30)),
                new Criterion(2L, CriterionCode.PRODUCT, "Sản phẩm", BigDecimal.valueOf(40)),
                new Criterion(3L, CriterionCode.REPORT, "Báo cáo", BigDecimal.valueOf(30)));
        assertThat(GradingPolicy.calculateWeightedTotal(
                Map.of(1L, new BigDecimal("8.00"), 2L, new BigDecimal("9.00"), 3L, new BigDecimal("7.00")),
                custom)).isEqualTo(new BigDecimal("8.10"));

        // AT23.1: 20/50/30 with 8.00, 8.01, 8.00 -> 8.005 -> 8.01
        assertThat(GradingPolicy.calculateWeightedTotal(
                Map.of(1L, new BigDecimal("8.00"), 2L, new BigDecimal("8.01"), 3L, new BigDecimal("8.00")),
                DEFAULT_CRITERIA)).isEqualTo(new BigDecimal("8.01"));

        // Decimal fractions rounded once after sum: 8.33*0.3 + 7.67*0.4 + 9.01*0.3 = 2.499 + 3.068 + 2.703 = 8.270
        assertThat(GradingPolicy.calculateWeightedTotal(
                Map.of(1L, new BigDecimal("8.33"), 2L, new BigDecimal("7.67"), 3L, new BigDecimal("9.01")),
                custom)).isEqualTo(new BigDecimal("8.27"));
    }

    @Test
    void enforcesStrictAfterCloseBoundaryForStartingGrading() {
        EffectiveSchedule open = new EffectiveSchedule(10L, 2L, MilestoneType.FINAL, OPENS, DUE, CLOSES, false);
        assertThatThrownBy(() -> GradingPolicy.requireStartEligible(
                ClassStatus.ACTIVE, ProjectStatus.FINAL_SUBMITTED, open, CLOSES.minusNanos(1000)))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.DEADLINE_VIOLATION));
        assertThatThrownBy(() -> GradingPolicy.requireStartEligible(
                ClassStatus.ACTIVE, ProjectStatus.FINAL_SUBMITTED, open, CLOSES))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.DEADLINE_VIOLATION));
        GradingPolicy.requireStartEligible(
                ClassStatus.ACTIVE, ProjectStatus.FINAL_SUBMITTED, open, CLOSES.plusNanos(1000));

        EffectiveSchedule locked = new EffectiveSchedule(10L, 2L, MilestoneType.FINAL, OPENS, DUE, CLOSES, true);
        assertThatThrownBy(() -> GradingPolicy.requireStartEligible(
                ClassStatus.ACTIVE, ProjectStatus.FINAL_SUBMITTED, locked, CLOSES.plusSeconds(60)))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.INVALID_STATE));
        assertThatThrownBy(() -> GradingPolicy.requireStartEligible(
                ClassStatus.CLOSED, ProjectStatus.FINAL_SUBMITTED, open, CLOSES.plusSeconds(60)))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.INVALID_STATE));
        assertThatThrownBy(() -> GradingPolicy.requireStartEligible(
                ClassStatus.ACTIVE, ProjectStatus.IN_PROGRESS, open, CLOSES.plusSeconds(60)))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.INVALID_STATE));
    }

    @Test
    void validatesMatrixCompletenessUnexpectedPairsAndReviewFlags() {
        List<StudentSummary> twoMembers = List.of(
                new StudentSummary(101L, "SV01", "An", true),
                new StudentSummary(102L, "SV02", "Bình", true));
        List<GradeItemRecord> fullSix = List.of(
                new GradeItemRecord(101L, 1L, new BigDecimal("8.00"), null, 50L, 500L),
                new GradeItemRecord(101L, 2L, new BigDecimal("9.00"), null, 50L, 500L),
                new GradeItemRecord(101L, 3L, new BigDecimal("7.00"), null, 50L, 500L),
                new GradeItemRecord(102L, 1L, new BigDecimal("8.00"), null, 50L, 500L),
                new GradeItemRecord(102L, 2L, new BigDecimal("8.50"), null, 50L, 500L),
                new GradeItemRecord(102L, 3L, new BigDecimal("7.50"), null, 50L, 500L));

        // AT11.1: 6/6 valid
        assertThat(GradingPolicy.requireValidFinalizationMatrix(twoMembers, DEFAULT_CRITERIA, fullSix, false, 500L).valid())
                .isTrue();

        // AT11.1: missing 1/6
        assertThatThrownBy(() -> GradingPolicy.requireValidFinalizationMatrix(
                twoMembers, DEFAULT_CRITERIA, fullSix.subList(0, 5), false, 500L))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.VALIDATION_FAILED));

        // AT11.2: 6 records but 1 unexpected pair
        List<GradeItemRecord> unexpected = new java.util.ArrayList<>(fullSix.subList(0, 5));
        unexpected.add(new GradeItemRecord(999L, 3L, new BigDecimal("7.50"), null, 50L, 500L));
        assertThatThrownBy(() -> GradingPolicy.requireValidFinalizationMatrix(
                twoMembers, DEFAULT_CRITERIA, unexpected, false, 500L))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.VALIDATION_FAILED));

        // Review required under new assignment 501L -> blocked until all cells reviewed by 501L
        assertThatThrownBy(() -> GradingPolicy.requireValidFinalizationMatrix(
                twoMembers, DEFAULT_CRITERIA, fullSix, true, 501L))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.INVALID_STATE));
    }
}
