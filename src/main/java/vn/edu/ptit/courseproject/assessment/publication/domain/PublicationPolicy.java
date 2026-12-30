package vn.edu.ptit.courseproject.assessment.publication.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.academic.contracts.dto.Criterion;
import vn.edu.ptit.courseproject.academic.contracts.dto.CriterionCode;
import vn.edu.ptit.courseproject.academic.contracts.dto.Rubric;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.contracts.dto.PublishedRow;
import vn.edu.ptit.courseproject.assessment.contracts.dto.PublishedSummary;
import vn.edu.ptit.courseproject.assessment.grading.domain.GradingPolicy;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.registration.contracts.dto.StudentSummary;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;

/**
 * Quy tắc miền kiểm tra toàn vẹn, phát hiện bất thường, trả lại, công bố và tổng hợp kết quả công bố
 * (UC-038, UC-055, UC-056 · FR11–FR12 · §3.11–3.12, §3.16–3.17 · quyết định P1–P4).
 */
public final class PublicationPolicy {

    public static final BigDecimal SPREAD_WARNING_THRESHOLD = new BigDecimal("2.00");
    public static final Set<String> ALLOWED_PUBLISHED_SORTS = Set.of(
            "studentCode", "fullName", "total", "publishedAt", "projectId");

    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal TWO = BigDecimal.valueOf(2);
    private static final BigDecimal TEN = BigDecimal.TEN.setScale(2, RoundingMode.UNNECESSARY);
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY);
    private static final Set<CriterionCode> REQUIRED_CODES = EnumSet.of(
            CriterionCode.PROGRESS, CriterionCode.PRODUCT, CriterionCode.REPORT);

    public record CellKey(Long studentId, Long criterionId) {
    }

    public record SnapshotItem(
            Long studentId,
            Long criterionId,
            BigDecimal score,
            BigDecimal weightPercent,
            Long enteredBy) {
    }

    public record LockedSubmissionSnapshot(
            Long submissionId,
            Long projectId,
            Long milestoneId,
            MilestoneType milestoneType,
            Instant submittedAt,
            boolean late) {
    }

    public record CheckItem(
            String code,
            String label,
            boolean passed,
            String detail) {
    }

    public record IntegrityReport(
            boolean passed,
            List<CheckItem> checks) {
    }

    public enum AnomalyCode {
        INTRA_GROUP_SPREAD,
        EXTREME_SCORE,
        UNIFORM_SCORES,
        LATE_FINAL_SUBMISSION,
        OUT_OF_SCOPE_LOCKED_MEMBER,
        HANDOVER_OR_RETURN_HISTORY,
        UNCHANGED_AFTER_RETURN
    }

    public record AnomalyFlag(
            AnomalyCode code,
            String title,
            String detail) {
    }

    public record StudentTotal(
            StudentSummary student,
            BigDecimal total) {
    }

    private PublicationPolicy() {
    }

    public static String validateReason(@Nullable String raw) {
        return GradingPolicy.normalizeReason(raw);
    }

    public static Long validatePositiveId(@Nullable Long id) {
        return GradingPolicy.validatePositiveId(id);
    }

    public static Integer validateNonNegativeVersion(@Nullable Integer version) {
        return GradingPolicy.validateNonNegativeVersion(version);
    }

    public static String validateRequestKey(@Nullable String raw) {
        return GradingPolicy.validateRequestKey(raw);
    }

    public static void validatePublishedFilterStatus(@Nullable String status) {
        if (status == null || status.isBlank()) {
            return;
        }
        String trimmed = status.trim();
        if (!"PUBLISHED".equals(trimmed) && !"COMPLETED".equals(trimmed)) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
    }

    public static BigDecimal calculateTotalFromSnapshot(Map<CriterionCode, BigDecimal> scores,
                                                        Map<CriterionCode, BigDecimal> weights) {
        if (scores == null || weights == null) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        BigDecimal weightedSum = BigDecimal.ZERO;
        BigDecimal totalWeight = BigDecimal.ZERO;
        for (CriterionCode code : REQUIRED_CODES) {
            BigDecimal score = scores.get(code);
            BigDecimal weight = weights.get(code);
            if (!GradingPolicy.isValidScoreValue(score)
                    || weight == null
                    || weight.compareTo(BigDecimal.ZERO) <= 0
                    || weight.compareTo(ONE_HUNDRED) > 0) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
            weightedSum = weightedSum.add(score.multiply(weight));
            totalWeight = totalWeight.add(weight);
        }
        if (totalWeight.compareTo(ONE_HUNDRED) != 0) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        return weightedSum.divide(ONE_HUNDRED, 2, RoundingMode.HALF_UP);
    }

    /**
     * Sáu kiểm tra toàn vẹn bắt buộc trước công bố (P1 — blocking).
     */
    public static IntegrityReport verifyFinalizationIntegrity(
            ClassStatus classStatus,
            ProjectStatus projectStatus,
            GradeSheetStatus sheetStatus,
            @Nullable Long activeAssignmentId,
            Long sheetAssignmentId,
            @Nullable Long finalizationAssignmentId,
            @Nullable Long currentFinalizationId,
            @Nullable Long targetFinalizationId,
            @Nullable Long targetFinalizationSheetId,
            Long sheetId,
            boolean targetHasReturn,
            List<StudentSummary> lockedMembers,
            @Nullable Rubric lockedRubric,
            Collection<SnapshotItem> finalizationItems,
            @Nullable LockedSubmissionSnapshot lockedSubmission,
            Long expectedProjectId,
            Instant finalEffectiveClosesAt,
            Instant gradingStartedAt) {

        List<CheckItem> checks = new ArrayList<>(6);

        // 1. Trạng thái lớp, hồ sơ, bảng điểm và phân công hướng dẫn khớp nhau.
        boolean stateAndAssignmentOk = classStatus == ClassStatus.ACTIVE
                && projectStatus == ProjectStatus.GRADED
                && sheetStatus == GradeSheetStatus.FINALIZED
                && activeAssignmentId != null
                && activeAssignmentId.equals(sheetAssignmentId)
                && activeAssignmentId.equals(finalizationAssignmentId);
        checks.add(new CheckItem(
                "STATE_AND_ASSIGNMENT",
                "Trạng thái lớp, hồ sơ, bảng điểm và phân công",
                stateAndAssignmentOk,
                stateAndAssignmentOk
                        ? "Lớp Đang hoạt động, hồ sơ Đã chốt điểm, bảng Đã chốt và phân công hiện hành khớp nhau."
                        : "Không khớp điều kiện lớp ACTIVE / hồ sơ GRADED / bảng FINALIZED / phân công hiện hành."));

        // 2. Lần chốt hiện hành tồn tại, thuộc đúng bảng và chưa bị trả lại.
        boolean finalizationOk = currentFinalizationId != null
                && targetFinalizationId != null
                && currentFinalizationId.equals(targetFinalizationId)
                && sheetId.equals(targetFinalizationSheetId)
                && !targetHasReturn;
        checks.add(new CheckItem(
                "FINALIZATION_ACTIVE",
                "Lần chốt hiện hành hợp lệ và chưa bị trả lại",
                finalizationOk,
                finalizationOk
                        ? "Lần chốt #" + targetFinalizationId + " đang là bản chốt hiện hành và chưa có bản ghi trả lại."
                        : "Lần chốt không khớp bản hiện hành của bảng điểm hoặc đã được trả lại trước đó."));

        // 3. Danh sách thành viên đã khóa (> 0) và bộ tiêu chí đã khóa hợp lệ (tổng 100%).
        boolean rubricAndMembersOk = false;
        String rubricDetail;
        List<Criterion> criteria = List.of();
        if (lockedMembers == null || lockedMembers.isEmpty()) {
            rubricDetail = "Danh sách thành viên đã khóa trống.";
        } else {
            try {
                Rubric valid = GradingPolicy.validateLockedRubric(lockedRubric);
                criteria = valid.criteria();
                rubricAndMembersOk = true;
                rubricDetail = lockedMembers.size() + " thành viên đã khóa và bộ 3 tiêu chí đã khóa (tổng trọng số 100%).";
            } catch (ContractException ex) {
                rubricDetail = "Bộ tiêu chí chưa khóa hoặc không đủ 3 tiêu chí hợp lệ có tổng trọng số 100%.";
            }
        }
        checks.add(new CheckItem(
                "MEMBERS_AND_RUBRIC",
                "Danh sách thành viên và bộ tiêu chí đã khóa",
                rubricAndMembersOk,
                rubricDetail));

        // 4. Đủ đúng mọi cặp (lockedMembers × lockedRubric) — không thiếu, thừa, trùng.
        Set<CellKey> expected = new HashSet<>();
        Map<Long, BigDecimal> expectedWeights = new HashMap<>();
        if (rubricAndMembersOk) {
            for (Criterion c : criteria) {
                expectedWeights.put(c.criterionId(), c.weightPercent());
                for (StudentSummary s : lockedMembers) {
                    expected.add(new CellKey(s.studentId(), c.criterionId()));
                }
            }
        }
        Set<CellKey> seen = new HashSet<>();
        int missingCount = 0;
        int unexpectedCount = 0;
        int duplicateCount = 0;
        int invalidScoreCount = 0;
        int weightMismatchCount = 0;
        if (finalizationItems != null) {
            for (SnapshotItem item : finalizationItems) {
                CellKey key = new CellKey(item.studentId(), item.criterionId());
                if (rubricAndMembersOk && !expected.contains(key)) {
                    unexpectedCount++;
                    continue;
                }
                if (!seen.add(key)) {
                    duplicateCount++;
                    continue;
                }
                if (!GradingPolicy.isValidScoreValue(item.score())) {
                    invalidScoreCount++;
                }
                BigDecimal expectedWeight = expectedWeights.get(item.criterionId());
                if (rubricAndMembersOk
                        && (item.weightPercent() == null
                        || expectedWeight == null
                        || item.weightPercent().compareTo(expectedWeight) != 0)) {
                    weightMismatchCount++;
                }
            }
        }
        if (rubricAndMembersOk) {
            for (CellKey key : expected) {
                if (!seen.contains(key)) {
                    missingCount++;
                }
            }
        }
        boolean matrixOk = rubricAndMembersOk
                && missingCount == 0
                && unexpectedCount == 0
                && duplicateCount == 0
                && !expected.isEmpty();
        checks.add(new CheckItem(
                "MATRIX_COMPLETE",
                "Độ đầy đủ ma trận Sinh viên × Tiêu chí",
                matrixOk,
                matrixOk
                        ? "Đủ " + expected.size() + "/" + expected.size() + " cặp điểm hợp lệ, không thiếu/thừa/trùng."
                        : "Lỗi ma trận: thiếu=" + missingCount + ", thừa=" + unexpectedCount + ", trùng=" + duplicateCount + "."));

        // 5. Điểm trong [0, 10] tối đa 2 chữ số thập phân & trọng số snapshot khớp rubric khóa.
        boolean scoresAndWeightsOk = matrixOk && invalidScoreCount == 0 && weightMismatchCount == 0;
        checks.add(new CheckItem(
                "SCORES_AND_WEIGHTS",
                "Phạm vi điểm [0, 10] và trọng số bản chốt",
                scoresAndWeightsOk,
                scoresAndWeightsOk
                        ? "Tất cả điểm trong đoạn [0, 10] (tối đa 2 chữ số thập phân) và trọng số khớp bộ tiêu chí đã khóa."
                        : "Điểm không hợp lệ: " + invalidScoreCount + ", lệch trọng số: " + weightMismatchCount + "."));

        // 6. Phiên bản bài cuối kỳ khóa hợp lệ đúng mốc FINAL và thỏa thứ tự giờ đóng / bắt đầu chấm.
        boolean submissionOk = lockedSubmission != null
                && expectedProjectId.equals(lockedSubmission.projectId())
                && lockedSubmission.milestoneType() == MilestoneType.FINAL
                && !lockedSubmission.submittedAt().isAfter(finalEffectiveClosesAt)
                && gradingStartedAt.isAfter(finalEffectiveClosesAt);
        checks.add(new CheckItem(
                "LOCKED_SUBMISSION",
                "Phiên bản báo cáo cuối kỳ đã khóa làm căn cứ chấm",
                submissionOk,
                submissionOk
                        ? "Bài cuối kỳ #" + lockedSubmission.submissionId() + " nộp trước hoặc đúng giờ đóng hiệu lực, bắt đầu chấm sau giờ đóng."
                        : "Bài cuối kỳ khóa không tồn tại, sai mốc FINAL hoặc vi phạm mốc giờ đóng/bắt đầu chấm."));

        boolean allPassed = checks.stream().allMatch(CheckItem::passed);
        return new IntegrityReport(allPassed, List.copyOf(checks));
    }

    /**
     * Sáu nhóm dấu hiệu bất thường cảnh báo (P1 — advisory, không tự chặn công bố).
     */
    public static List<AnomalyFlag> detectAnomalies(
            List<StudentTotal> studentTotals,
            Collection<SnapshotItem> finalizationItems,
            List<StudentSummary> lockedMembers,
            boolean lockedSubmissionIsLate,
            Long finalizedById,
            @Nullable Collection<SnapshotItem> previousReturnedItems,
            boolean hasReturnHistory) {

        List<AnomalyFlag> flags = new ArrayList<>();

        // 1. Chênh lệch điểm tổng trong cùng nhóm >= 2,00 điểm (PTIT/HCMUT/HUST/UIT & Manchester/Westminster).
        if (studentTotals != null && studentTotals.size() >= 2) {
            StudentTotal minRow = studentTotals.stream()
                    .min(Comparator.comparing(StudentTotal::total))
                    .orElseThrow();
            StudentTotal maxRow = studentTotals.stream()
                    .max(Comparator.comparing(StudentTotal::total))
                    .orElseThrow();
            BigDecimal spread = maxRow.total().subtract(minRow.total()).setScale(2, RoundingMode.HALF_UP);
            if (spread.compareTo(SPREAD_WARNING_THRESHOLD) >= 0) {
                flags.add(new AnomalyFlag(
                        AnomalyCode.INTRA_GROUP_SPREAD,
                        "Chênh lệch điểm trong nhóm từ 2,00 điểm trở lên",
                        "Biên độ " + spread.toPlainString() + " điểm (cao nhất: "
                                + maxRow.student().studentCode() + " " + maxRow.total().toPlainString()
                                + ", thấp nhất: " + minRow.student().studentCode() + " " + minRow.total().toPlainString() + ")."));
            }
        }

        // 2. Điểm biên tuyệt đối 0,00 hoặc 10,00 (ô thành phần hoặc điểm tổng).
        List<String> extremeDetails = new ArrayList<>();
        if (finalizationItems != null) {
            long zeroItems = finalizationItems.stream().filter(i -> i.score().compareTo(ZERO) == 0).count();
            long tenItems = finalizationItems.stream().filter(i -> i.score().compareTo(TEN) == 0).count();
            if (zeroItems > 0) {
                extremeDetails.add(zeroItems + " ô điểm 0,00");
            }
            if (tenItems > 0) {
                extremeDetails.add(tenItems + " ô điểm 10,00");
            }
        }
        if (studentTotals != null) {
            long zeroTotals = studentTotals.stream().filter(s -> s.total().compareTo(ZERO) == 0).count();
            long tenTotals = studentTotals.stream().filter(s -> s.total().compareTo(TEN) == 0).count();
            if (zeroTotals > 0) {
                extremeDetails.add(zeroTotals + " sinh viên tổng 0,00");
            }
            if (tenTotals > 0) {
                extremeDetails.add(tenTotals + " sinh viên tổng 10,00");
            }
        }
        if (!extremeDetails.isEmpty()) {
            flags.add(new AnomalyFlag(
                    AnomalyCode.EXTREME_SCORE,
                    "Có điểm biên tuyệt đối (0,00 hoặc 10,00)",
                    "Phát hiện: " + String.join(", ", extremeDetails) + "."));
        }

        // 3. Mọi điểm giống hệt nhau tuyệt đối trên nhóm >= 2 sinh viên.
        if (lockedMembers != null && lockedMembers.size() >= 2
                && finalizationItems != null && !finalizationItems.isEmpty()) {
            BigDecimal first = finalizationItems.iterator().next().score();
            boolean allEqual = finalizationItems.stream().allMatch(i -> i.score().compareTo(first) == 0);
            if (allEqual) {
                flags.add(new AnomalyFlag(
                        AnomalyCode.UNIFORM_SCORES,
                        "Tất cả điểm thành phần giống hệt nhau",
                        "Toàn bộ " + finalizationItems.size() + " ô điểm của nhóm "
                                + lockedMembers.size() + " sinh viên đều là "
                                + first.setScale(2, RoundingMode.HALF_UP).toPlainString() + "."));
            }
        }

        // 4. Bài cuối kỳ khóa nộp trễ (chỉ lưu ý, không trừ điểm theo §3.10).
        if (lockedSubmissionIsLate) {
            flags.add(new AnomalyFlag(
                    AnomalyCode.LATE_FINAL_SUBMISSION,
                    "Bài báo cáo cuối kỳ nộp trễ",
                    "Phiên bản được khóa làm căn cứ chấm được ghi nhận nộp sau hạn (hệ thống không tự động trừ điểm)."));
        }

        // 5. Thành viên đã khóa có inScope = false (biến động học vụ sau khóa theo §3.17).
        if (lockedMembers != null) {
            List<String> outOfScope = lockedMembers.stream()
                    .filter(s -> !s.inScope())
                    .map(StudentSummary::studentCode)
                    .toList();
            if (!outOfScope.isEmpty()) {
                flags.add(new AnomalyFlag(
                        AnomalyCode.OUT_OF_SCOPE_LOCKED_MEMBER,
                        "Thành viên đã khóa có biến động học vụ",
                        "Sinh viên ngoài phạm vi hiện hành (giữ nguyên để đối chiếu theo §3.17): "
                                + String.join(", ", outOfScope) + "."));
            }
        }

        // 6. Nhiều tác giả nhập điểm (bàn giao GVHD) hoặc từng bị trả lại (+ cảnh báo chốt lại không đổi điểm).
        Set<Long> authors = new HashSet<>();
        if (finalizationItems != null) {
            for (SnapshotItem item : finalizationItems) {
                authors.add(item.enteredBy());
            }
        }
        boolean multipleAuthors = authors.size() > 1
                || (authors.size() == 1 && !authors.contains(finalizedById));
        if (multipleAuthors || hasReturnHistory) {
            List<String> notes = new ArrayList<>();
            if (multipleAuthors) {
                notes.add("điểm do " + authors.size() + " tài khoản nhập/xác nhận (có bàn giao chấm)");
            }
            if (hasReturnHistory) {
                notes.add("bảng điểm đã từng bị Phòng Giáo vụ trả lại trước đó");
            }
            flags.add(new AnomalyFlag(
                    AnomalyCode.HANDOVER_OR_RETURN_HISTORY,
                    "Lịch sử bàn giao chấm hoặc trả lại bảng điểm",
                    "Lưu ý xác minh: " + String.join("; ", notes) + "."));
        }

        if (previousReturnedItems != null && !previousReturnedItems.isEmpty()
                && finalizationItems != null && !finalizationItems.isEmpty()) {
            Map<CellKey, BigDecimal> prevMap = new HashMap<>();
            for (SnapshotItem item : previousReturnedItems) {
                prevMap.put(new CellKey(item.studentId(), item.criterionId()), item.score());
            }
            boolean unchanged = prevMap.size() == finalizationItems.size();
            if (unchanged) {
                for (SnapshotItem item : finalizationItems) {
                    BigDecimal prev = prevMap.get(new CellKey(item.studentId(), item.criterionId()));
                    if (prev == null || prev.compareTo(item.score()) != 0) {
                        unchanged = false;
                        break;
                    }
                }
            }
            if (unchanged) {
                flags.add(new AnomalyFlag(
                        AnomalyCode.UNCHANGED_AFTER_RETURN,
                        "Chốt lại không thay đổi điểm so với lần bị trả",
                        "Mọi ô điểm của lần chốt hiện hành trùng khớp hoàn toàn với lần chốt bị trả lại gần nhất."));
            }
        }

        return List.copyOf(flags);
    }

    /**
     * Tính tổng hợp 7 chỉ tiêu thống kê mô tả từ duy nhất kết quả đã công bố (v1.1 · P4).
     */
    public static PublishedSummary computePublishedSummary(List<PublishedRow> rows) {
        if (rows == null || rows.isEmpty()) {
            return new PublishedSummary(0L, 0L, Map.of());
        }
        long projectCount = rows.stream().map(PublishedRow::projectId).distinct().count();
        long studentCount = rows.size();

        List<BigDecimal> sortedTotals = rows.stream()
                .map(PublishedRow::total)
                .sorted()
                .toList();

        BigDecimal sumTotal = BigDecimal.ZERO;
        Map<CriterionCode, BigDecimal> sumByCriterion = new EnumMap<>(CriterionCode.class);
        Map<CriterionCode, Long> countByCriterion = new EnumMap<>(CriterionCode.class);
        for (CriterionCode code : REQUIRED_CODES) {
            sumByCriterion.put(code, BigDecimal.ZERO);
            countByCriterion.put(code, 0L);
        }
        for (PublishedRow row : rows) {
            sumTotal = sumTotal.add(row.total());
            for (CriterionCode code : REQUIRED_CODES) {
                BigDecimal score = row.scores().get(code);
                if (score != null) {
                    sumByCriterion.put(code, sumByCriterion.get(code).add(score));
                    countByCriterion.put(code, countByCriterion.get(code) + 1L);
                }
            }
        }

        BigDecimal countDecimal = BigDecimal.valueOf(studentCount);
        BigDecimal averageTotal = sumTotal.divide(countDecimal, 2, RoundingMode.HALF_UP);
        BigDecimal medianTotal;
        int n = sortedTotals.size();
        if (n % 2 == 1) {
            medianTotal = sortedTotals.get(n / 2).setScale(2, RoundingMode.HALF_UP);
        } else {
            medianTotal = sortedTotals.get(n / 2 - 1)
                    .add(sortedTotals.get(n / 2))
                    .divide(TWO, 2, RoundingMode.HALF_UP);
        }
        BigDecimal minTotal = sortedTotals.get(0).setScale(2, RoundingMode.HALF_UP);
        BigDecimal maxTotal = sortedTotals.get(n - 1).setScale(2, RoundingMode.HALF_UP);

        Map<String, BigDecimal> aggregates = new LinkedHashMap<>();
        aggregates.put("averageTotal", averageTotal);
        aggregates.put("medianTotal", medianTotal);
        aggregates.put("minTotal", minTotal);
        aggregates.put("maxTotal", maxTotal);
        aggregates.put("averageProgress", averageFor(sumByCriterion, countByCriterion, CriterionCode.PROGRESS));
        aggregates.put("averageProduct", averageFor(sumByCriterion, countByCriterion, CriterionCode.PRODUCT));
        aggregates.put("averageReport", averageFor(sumByCriterion, countByCriterion, CriterionCode.REPORT));

        return new PublishedSummary(projectCount, studentCount, aggregates);
    }

    private static BigDecimal averageFor(Map<CriterionCode, BigDecimal> sums,
                                         Map<CriterionCode, Long> counts,
                                         CriterionCode code) {
        long count = counts.getOrDefault(code, 0L);
        if (count == 0L) {
            return ZERO;
        }
        return sums.get(code).divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);
    }
}
