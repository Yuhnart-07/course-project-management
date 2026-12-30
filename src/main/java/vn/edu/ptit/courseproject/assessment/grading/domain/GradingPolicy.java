package vn.edu.ptit.courseproject.assessment.grading.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.academic.contracts.dto.Criterion;
import vn.edu.ptit.courseproject.academic.contracts.dto.CriterionCode;
import vn.edu.ptit.courseproject.academic.contracts.dto.Rubric;
import vn.edu.ptit.courseproject.assessment.contracts.dto.EffectiveSchedule;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.registration.contracts.dto.StudentSummary;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;

/**
 * Quy tắc nghiệp vụ chấm điểm, rà soát bàn giao và tính tổng điểm theo trọng số (UC-039..041 · BR14–BR17 · §3.2, §3.11–3.12).
 */
public final class GradingPolicy {

    public static final int MAX_TEXT_CODE_POINTS = 2000;
    public static final int MAX_REQUEST_KEY_LENGTH = 100;

    private static final Pattern SCORE_PATTERN = Pattern.compile("^\\d{1,2}(\\.\\d{1,2})?$");
    private static final BigDecimal MIN_SCORE = BigDecimal.ZERO;
    private static final BigDecimal MAX_SCORE = BigDecimal.TEN;
    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);
    private static final Set<CriterionCode> REQUIRED_CODES = EnumSet.of(
            CriterionCode.PROGRESS, CriterionCode.PRODUCT, CriterionCode.REPORT);

    public record CellKey(Long studentId, Long criterionId) {
    }

    public record GradeItemRecord(
            Long studentId,
            Long criterionId,
            BigDecimal score,
            @Nullable String comment,
            Long enteredBy,
            @Nullable Long reviewedAssignmentId) {
    }

    public record MatrixValidation(
            boolean valid,
            List<CellKey> missingCells,
            List<CellKey> invalidCells,
            List<CellKey> unexpectedCells,
            List<CellKey> unreviewedCells) {
    }

    private GradingPolicy() {
    }

    public static BigDecimal parseScore(String raw) {
        if (raw == null) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        String trimmed = raw.trim();
        if (!SCORE_PATTERN.matcher(trimmed).matches()) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        BigDecimal value = new BigDecimal(trimmed);
        if (value.compareTo(MIN_SCORE) < 0 || value.compareTo(MAX_SCORE) > 0) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        return value.setScale(2, RoundingMode.UNNECESSARY);
    }

    public static @Nullable String normalizeComment(@Nullable String raw) {
        if (raw == null) {
            return null;
        }
        if (raw.indexOf('\0') >= 0) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        String normalized = raw.replace("\r\n", "\n").replace('\r', '\n');
        if (normalized.isBlank()) {
            return null;
        }
        if (normalized.codePointCount(0, normalized.length()) > MAX_TEXT_CODE_POINTS) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        return normalized;
    }

    public static String normalizeReason(@Nullable String raw) {
        if (raw == null || raw.indexOf('\0') >= 0) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        String normalized = raw.replace("\r\n", "\n").replace('\r', '\n').trim();
        if (normalized.isEmpty() || normalized.codePointCount(0, normalized.length()) > MAX_TEXT_CODE_POINTS) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        return normalized;
    }

    public static Long validatePositiveId(@Nullable Long id) {
        if (id == null || id <= 0) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        return id;
    }

    public static Integer validateNonNegativeVersion(@Nullable Integer version) {
        if (version == null || version < 0) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        return version;
    }

    public static String validateRequestKey(@Nullable String raw) {
        if (raw == null || raw.isBlank() || raw.length() > MAX_REQUEST_KEY_LENGTH) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        if (!raw.equals(raw.trim())) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        for (int i = 0; i < raw.length(); i++) {
            char ch = raw.charAt(i);
            if (Character.isISOControl(ch) || Character.isWhitespace(ch)) {
                throw new ContractException(ErrorCode.VALIDATION_FAILED);
            }
        }
        return raw;
    }

    public static Rubric validateLockedRubric(@Nullable Rubric rubric) {
        if (rubric == null || rubric.lockedAt() == null) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        List<Criterion> criteria = rubric.criteria();
        if (criteria == null || criteria.size() != REQUIRED_CODES.size()) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        Set<CriterionCode> seenCodes = EnumSet.noneOf(CriterionCode.class);
        Set<Long> seenIds = new HashSet<>();
        BigDecimal totalWeight = BigDecimal.ZERO;
        for (Criterion criterion : criteria) {
            if (criterion == null
                    || criterion.criterionId() == null || criterion.criterionId() <= 0
                    || criterion.code() == null
                    || criterion.weightPercent() == null
                    || criterion.weightPercent().compareTo(BigDecimal.ZERO) <= 0
                    || criterion.weightPercent().compareTo(ONE_HUNDRED) > 0) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
            if (!seenCodes.add(criterion.code()) || !seenIds.add(criterion.criterionId())) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
            totalWeight = totalWeight.add(criterion.weightPercent());
        }
        if (!seenCodes.equals(REQUIRED_CODES) || totalWeight.compareTo(ONE_HUNDRED) != 0) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        return rubric;
    }

    public static void requireStartEligible(ClassStatus classStatus, ProjectStatus projectStatus,
                                            EffectiveSchedule finalSchedule, Instant now) {
        if (classStatus != ClassStatus.ACTIVE
                || projectStatus != ProjectStatus.FINAL_SUBMITTED
                || finalSchedule.gradingLocked()) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        // ck_grade_sheets_3 & AT09.4: bắt buộc qua nghiêm ngặt thời điểm đóng hiệu lực (đúng tại giờ đóng vẫn từ chối).
        if (!now.isAfter(finalSchedule.closesAt())) {
            throw new ContractException(ErrorCode.DEADLINE_VIOLATION);
        }
    }

    public static BigDecimal calculateWeightedTotal(Map<Long, BigDecimal> scoresByCriterionId,
                                                    List<Criterion> criteria) {
        BigDecimal weightedSum = BigDecimal.ZERO;
        for (Criterion criterion : criteria) {
            BigDecimal score = scoresByCriterionId.get(criterion.criterionId());
            if (score == null) {
                throw new ContractException(ErrorCode.VALIDATION_FAILED);
            }
            weightedSum = weightedSum.add(score.multiply(criterion.weightPercent()));
        }
        return weightedSum.divide(ONE_HUNDRED, 2, RoundingMode.HALF_UP);
    }

    public static MatrixValidation inspectFinalizationMatrix(List<StudentSummary> lockedMembers,
                                                             List<Criterion> criteria,
                                                             Collection<GradeItemRecord> items,
                                                             boolean reviewRequired,
                                                             Long currentAssignmentId) {
        if (lockedMembers.isEmpty()) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        Set<CellKey> expected = new HashSet<>();
        for (StudentSummary student : lockedMembers) {
            for (Criterion criterion : criteria) {
                expected.add(new CellKey(student.studentId(), criterion.criterionId()));
            }
        }
        Map<CellKey, GradeItemRecord> byKey = new HashMap<>();
        List<CellKey> unexpected = new ArrayList<>();
        List<CellKey> invalid = new ArrayList<>();
        List<CellKey> unreviewed = new ArrayList<>();
        for (GradeItemRecord item : items) {
            CellKey key = new CellKey(item.studentId(), item.criterionId());
            if (!expected.contains(key)) {
                unexpected.add(key);
                continue;
            }
            if (byKey.putIfAbsent(key, item) != null) {
                invalid.add(key);
                continue;
            }
            if (!isValidScoreValue(item.score())) {
                invalid.add(key);
                continue;
            }
            if (reviewRequired && !currentAssignmentId.equals(item.reviewedAssignmentId())) {
                unreviewed.add(key);
            }
        }
        List<CellKey> missing = new ArrayList<>();
        for (StudentSummary student : lockedMembers) {
            for (Criterion criterion : criteria) {
                CellKey key = new CellKey(student.studentId(), criterion.criterionId());
                if (!byKey.containsKey(key)) {
                    missing.add(key);
                }
            }
        }
        boolean valid = missing.isEmpty() && invalid.isEmpty() && unexpected.isEmpty() && unreviewed.isEmpty();
        return new MatrixValidation(valid, missing, invalid, unexpected, unreviewed);
    }

    public static MatrixValidation requireValidFinalizationMatrix(List<StudentSummary> lockedMembers,
                                                                  List<Criterion> criteria,
                                                                  Collection<GradeItemRecord> items,
                                                                  boolean reviewRequired,
                                                                  Long currentAssignmentId) {
        MatrixValidation result = inspectFinalizationMatrix(
                lockedMembers, criteria, items, reviewRequired, currentAssignmentId);
        if (!result.unexpectedCells().isEmpty()) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        if (!result.missingCells().isEmpty() || !result.invalidCells().isEmpty()) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        if (!result.unreviewedCells().isEmpty()) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        return result;
    }

    public static boolean isValidScoreValue(@Nullable BigDecimal score) {
        return score != null
                && score.compareTo(MIN_SCORE) >= 0
                && score.compareTo(MAX_SCORE) <= 0
                && score.stripTrailingZeros().scale() <= 2;
    }
}
