package vn.edu.ptit.courseproject.assessment.publication.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.academic.contracts.dto.Criterion;
import vn.edu.ptit.courseproject.academic.contracts.dto.CriterionCode;
import vn.edu.ptit.courseproject.academic.contracts.dto.Rubric;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.contracts.dto.PublishedRow;
import vn.edu.ptit.courseproject.assessment.publication.domain.PublicationPolicy.AnomalyCode;
import vn.edu.ptit.courseproject.assessment.publication.domain.PublicationPolicy.LockedSubmissionSnapshot;
import vn.edu.ptit.courseproject.assessment.publication.domain.PublicationPolicy.SnapshotItem;
import vn.edu.ptit.courseproject.assessment.publication.domain.PublicationPolicy.StudentTotal;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.registration.contracts.dto.StudentSummary;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PublicationPolicyTest {

    private static final Instant CLOSES = Instant.parse("2026-12-10T10:00:00Z");
    private static final Instant STARTED = Instant.parse("2026-12-10T10:01:00Z");
    private static final StudentSummary S1 = new StudentSummary(1L, "SV01", "An", true);
    private static final StudentSummary S2 = new StudentSummary(2L, "SV02", "Bình", true);
    private static final StudentSummary S3_OUT = new StudentSummary(3L, "SV03", "Chi", false);
    private static final Rubric RUBRIC = new Rubric(10L, List.of(
            new Criterion(1L, CriterionCode.PROGRESS, "Tiến độ", new BigDecimal("20")),
            new Criterion(2L, CriterionCode.PRODUCT, "Sản phẩm", new BigDecimal("50")),
            new Criterion(3L, CriterionCode.REPORT, "Báo cáo", new BigDecimal("30"))),
            Instant.parse("2026-10-01T00:00:00Z"));
    private static final LockedSubmissionSnapshot VALID_SUB = new LockedSubmissionSnapshot(
            50L, 100L, 20L, MilestoneType.FINAL, CLOSES.minusSeconds(10), false);

    @Test
    void calculatesTotalsUsingExactHalfUpRoundingOnceAfterWeightedSum() {
        Map<CriterionCode, BigDecimal> defaultWeights = Map.of(
                CriterionCode.PROGRESS, new BigDecimal("20"),
                CriterionCode.PRODUCT, new BigDecimal("50"),
                CriterionCode.REPORT, new BigDecimal("30"));

        // AT10.2: 8*20% + 9*50% + 7*30% = 8.20
        assertThat(PublicationPolicy.calculateTotalFromSnapshot(Map.of(
                CriterionCode.PROGRESS, new BigDecimal("8.00"),
                CriterionCode.PRODUCT, new BigDecimal("9.00"),
                CriterionCode.REPORT, new BigDecimal("7.00")), defaultWeights))
                .isEqualByComparingTo("8.20");

        // AT23.1: 8.00*20% + 8.01*50% + 8.00*30% = 8.005 -> HALF_UP 8.01
        assertThat(PublicationPolicy.calculateTotalFromSnapshot(Map.of(
                CriterionCode.PROGRESS, new BigDecimal("8.00"),
                CriterionCode.PRODUCT, new BigDecimal("8.01"),
                CriterionCode.REPORT, new BigDecimal("8.00")), defaultWeights))
                .isEqualByComparingTo("8.01");

        // AT10.3: 30/40/30 -> 8, 9, 7 = 8.10
        assertThat(PublicationPolicy.calculateTotalFromSnapshot(Map.of(
                CriterionCode.PROGRESS, new BigDecimal("8.00"),
                CriterionCode.PRODUCT, new BigDecimal("9.00"),
                CriterionCode.REPORT, new BigDecimal("7.00")),
                Map.of(
                        CriterionCode.PROGRESS, new BigDecimal("30"),
                        CriterionCode.PRODUCT, new BigDecimal("40"),
                        CriterionCode.REPORT, new BigDecimal("30"))))
                .isEqualByComparingTo("8.10");
    }

    @Test
    void verifiesAllSixMandatoryIntegrityChecksAndFlagsFailures() {
        List<SnapshotItem> items = List.of(
                new SnapshotItem(1L, 1L, new BigDecimal("8.00"), new BigDecimal("20"), 99L),
                new SnapshotItem(1L, 2L, new BigDecimal("9.00"), new BigDecimal("50"), 99L),
                new SnapshotItem(1L, 3L, new BigDecimal("7.00"), new BigDecimal("30"), 99L),
                new SnapshotItem(2L, 1L, new BigDecimal("7.50"), new BigDecimal("20"), 99L),
                new SnapshotItem(2L, 2L, new BigDecimal("8.50"), new BigDecimal("50"), 99L),
                new SnapshotItem(2L, 3L, new BigDecimal("8.00"), new BigDecimal("30"), 99L));

        var ok = PublicationPolicy.verifyFinalizationIntegrity(
                ClassStatus.ACTIVE, ProjectStatus.GRADED, GradeSheetStatus.FINALIZED,
                5L, 5L, 5L, 7L, 7L, 11L, 11L, false,
                List.of(S1, S2), RUBRIC, items, VALID_SUB, 100L, CLOSES, STARTED);
        assertThat(ok.passed()).isTrue();
        assertThat(ok.checks()).hasSize(6).allMatch(PublicationPolicy.CheckItem::passed);

        // Missing one item -> MATRIX_COMPLETE fails
        var missing = PublicationPolicy.verifyFinalizationIntegrity(
                ClassStatus.ACTIVE, ProjectStatus.GRADED, GradeSheetStatus.FINALIZED,
                5L, 5L, 5L, 7L, 7L, 11L, 11L, false,
                List.of(S1, S2), RUBRIC, items.subList(0, 5), VALID_SUB, 100L, CLOSES, STARTED);
        assertThat(missing.passed()).isFalse();
        assertThat(missing.checks()).anyMatch(c -> c.code().equals("MATRIX_COMPLETE") && !c.passed());

        // Returned finalization -> FINALIZATION_ACTIVE fails
        var returned = PublicationPolicy.verifyFinalizationIntegrity(
                ClassStatus.ACTIVE, ProjectStatus.GRADED, GradeSheetStatus.FINALIZED,
                5L, 5L, 5L, 7L, 7L, 11L, 11L, true,
                List.of(S1, S2), RUBRIC, items, VALID_SUB, 100L, CLOSES, STARTED);
        assertThat(returned.passed()).isFalse();
        assertThat(returned.checks()).anyMatch(c -> c.code().equals("FINALIZATION_ACTIVE") && !c.passed());

        // Wrong weight in snapshot -> SCORES_AND_WEIGHTS fails
        List<SnapshotItem> badWeight = List.of(
                new SnapshotItem(1L, 1L, new BigDecimal("8.00"), new BigDecimal("25"), 99L),
                new SnapshotItem(1L, 2L, new BigDecimal("9.00"), new BigDecimal("50"), 99L),
                new SnapshotItem(1L, 3L, new BigDecimal("7.00"), new BigDecimal("30"), 99L),
                new SnapshotItem(2L, 1L, new BigDecimal("7.50"), new BigDecimal("20"), 99L),
                new SnapshotItem(2L, 2L, new BigDecimal("8.50"), new BigDecimal("50"), 99L),
                new SnapshotItem(2L, 3L, new BigDecimal("8.00"), new BigDecimal("30"), 99L));
        var badW = PublicationPolicy.verifyFinalizationIntegrity(
                ClassStatus.ACTIVE, ProjectStatus.GRADED, GradeSheetStatus.FINALIZED,
                5L, 5L, 5L, 7L, 7L, 11L, 11L, false,
                List.of(S1, S2), RUBRIC, badWeight, VALID_SUB, 100L, CLOSES, STARTED);
        assertThat(badW.passed()).isFalse();
        assertThat(badW.checks()).anyMatch(c -> c.code().equals("SCORES_AND_WEIGHTS") && !c.passed());

        // Progress submission instead of FINAL -> LOCKED_SUBMISSION fails
        var wrongSub = new LockedSubmissionSnapshot(50L, 100L, 20L, MilestoneType.PROGRESS, CLOSES.minusSeconds(10), false);
        var badSub = PublicationPolicy.verifyFinalizationIntegrity(
                ClassStatus.ACTIVE, ProjectStatus.GRADED, GradeSheetStatus.FINALIZED,
                5L, 5L, 5L, 7L, 7L, 11L, 11L, false,
                List.of(S1, S2), RUBRIC, items, wrongSub, 100L, CLOSES, STARTED);
        assertThat(badSub.passed()).isFalse();
        assertThat(badSub.checks()).anyMatch(c -> c.code().equals("LOCKED_SUBMISSION") && !c.passed());
    }

    @Test
    void detectsAllAnomalyFlagsWithExactTwoPointSpreadBoundary() {
        // 1.99 spread -> NO INTRA_GROUP_SPREAD flag
        var belowBoundary = PublicationPolicy.detectAnomalies(
                List.of(new StudentTotal(S1, new BigDecimal("8.99")), new StudentTotal(S2, new BigDecimal("7.00"))),
                List.of(
                        new SnapshotItem(1L, 1L, new BigDecimal("9.00"), new BigDecimal("20"), 99L),
                        new SnapshotItem(2L, 1L, new BigDecimal("7.00"), new BigDecimal("20"), 99L)),
                List.of(S1, S2), false, 99L, null, false);
        assertThat(belowBoundary).extracting(PublicationPolicy.AnomalyFlag::code)
                .doesNotContain(AnomalyCode.INTRA_GROUP_SPREAD);

        // 2.00 spread + extreme + late + outOfScope + handover + unchanged after return
        List<SnapshotItem> repeated = List.of(
                new SnapshotItem(1L, 1L, new BigDecimal("10.00"), new BigDecimal("20"), 88L),
                new SnapshotItem(2L, 1L, new BigDecimal("8.00"), new BigDecimal("20"), 99L));
        var flags = PublicationPolicy.detectAnomalies(
                List.of(new StudentTotal(S1, new BigDecimal("9.00")), new StudentTotal(S3_OUT, new BigDecimal("7.00"))),
                repeated, List.of(S1, S3_OUT), true, 99L, repeated, true);
        assertThat(flags).extracting(PublicationPolicy.AnomalyFlag::code)
                .contains(
                        AnomalyCode.INTRA_GROUP_SPREAD,
                        AnomalyCode.EXTREME_SCORE,
                        AnomalyCode.LATE_FINAL_SUBMISSION,
                        AnomalyCode.OUT_OF_SCOPE_LOCKED_MEMBER,
                        AnomalyCode.HANDOVER_OR_RETURN_HISTORY,
                        AnomalyCode.UNCHANGED_AFTER_RETURN);

        // Uniform scores on 2-member group
        List<SnapshotItem> uniform = List.of(
                new SnapshotItem(1L, 1L, new BigDecimal("8.50"), new BigDecimal("20"), 99L),
                new SnapshotItem(2L, 1L, new BigDecimal("8.50"), new BigDecimal("20"), 99L));
        var uniformFlags = PublicationPolicy.detectAnomalies(
                List.of(new StudentTotal(S1, new BigDecimal("8.50")), new StudentTotal(S2, new BigDecimal("8.50"))),
                uniform, List.of(S1, S2), false, 99L, null, false);
        assertThat(uniformFlags).extracting(PublicationPolicy.AnomalyFlag::code)
                .containsExactly(AnomalyCode.UNIFORM_SCORES);
    }

    @Test
    void computesPublishedSummaryWithSevenMetricsIncludingOddAndEvenMedian() {
        assertThat(PublicationPolicy.computePublishedSummary(List.of())).satisfies(s -> {
            assertThat(s.projectCount()).isZero();
            assertThat(s.studentCount()).isZero();
            assertThat(s.aggregates()).isEmpty();
        });

        Map<CriterionCode, BigDecimal> w = Map.of(
                CriterionCode.PROGRESS, new BigDecimal("20"),
                CriterionCode.PRODUCT, new BigDecimal("50"),
                CriterionCode.REPORT, new BigDecimal("30"));
        PublishedRow r1 = row(1L, 1L, "SV01", "6.00", "6.00", "6.00", w, "6.00");
        PublishedRow r2 = row(1L, 2L, "SV02", "8.00", "8.00", "8.00", w, "8.00");
        PublishedRow r3 = row(2L, 3L, "SV03", "10.00", "10.00", "10.00", w, "10.00");
        PublishedRow r4 = row(2L, 4L, "SV04", "9.00", "9.00", "9.00", w, "9.00");

        // Odd count (3): totals 6, 8, 10 -> median 8.00, avg 8.00
        var odd = PublicationPolicy.computePublishedSummary(List.of(r1, r2, r3));
        assertThat(odd.projectCount()).isEqualTo(2);
        assertThat(odd.studentCount()).isEqualTo(3);
        assertThat(odd.aggregates())
                .containsOnlyKeys("averageTotal", "medianTotal", "minTotal", "maxTotal",
                        "averageProgress", "averageProduct", "averageReport")
                .containsEntry("averageTotal", new BigDecimal("8.00"))
                .containsEntry("medianTotal", new BigDecimal("8.00"))
                .containsEntry("minTotal", new BigDecimal("6.00"))
                .containsEntry("maxTotal", new BigDecimal("10.00"));

        // Even count (4): totals 6, 8, 9, 10 -> median (8+9)/2 = 8.50, avg 8.25
        var even = PublicationPolicy.computePublishedSummary(List.of(r1, r2, r3, r4));
        assertThat(even.aggregates())
                .containsEntry("medianTotal", new BigDecimal("8.50"))
                .containsEntry("averageTotal", new BigDecimal("8.25"));
    }

    @Test
    void validatesReturnReasonAndPublishedFilterStatus() {
        assertThat(PublicationPolicy.validateReason("  Cần kiểm tra minh chứng\r\n  "))
                .isEqualTo("Cần kiểm tra minh chứng");
        assertThat(PublicationPolicy.validateReason("a".repeat(2000))).hasSize(2000);

        for (String bad : new String[]{"", "   ", "bad\0reason", "a".repeat(2001)}) {
            assertThatThrownBy(() -> PublicationPolicy.validateReason(bad))
                    .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.VALIDATION_FAILED));
        }

        PublicationPolicy.validatePublishedFilterStatus(null);
        PublicationPolicy.validatePublishedFilterStatus("  ");
        PublicationPolicy.validatePublishedFilterStatus("PUBLISHED");
        PublicationPolicy.validatePublishedFilterStatus("COMPLETED");
        for (String badStatus : new String[]{"DRAFT", "FINALIZED", "GRADING", "invalid"}) {
            assertThatThrownBy(() -> PublicationPolicy.validatePublishedFilterStatus(badStatus))
                    .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.VALIDATION_FAILED));
        }
    }

    private static PublishedRow row(long pid, long sid, String code,
                                    String p, String pr, String r,
                                    Map<CriterionCode, BigDecimal> w, String total) {
        return new PublishedRow(pid, 10L, sid, code, "Name " + code,
                Map.of(
                        CriterionCode.PROGRESS, new BigDecimal(p),
                        CriterionCode.PRODUCT, new BigDecimal(pr),
                        CriterionCode.REPORT, new BigDecimal(r)),
                w, new BigDecimal(total), 100L, STARTED);
    }
}
