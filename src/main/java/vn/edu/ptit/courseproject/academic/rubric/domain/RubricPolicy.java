package vn.edu.ptit.courseproject.academic.rubric.domain;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import vn.edu.ptit.courseproject.academic.contracts.dto.CriterionCode;

@NullMarked
public final class RubricPolicy {
    public static final BigDecimal REQUIRED_TOTAL = new BigDecimal("100");
    public static final int MAX_NAME_LENGTH = 100;

    private RubricPolicy() {
    }

    public static Map<String, String> validateWeights(
            @Nullable BigDecimal progressWeight,
            @Nullable BigDecimal productWeight,
            @Nullable BigDecimal reportWeight) {
        Map<String, String> errors = new LinkedHashMap<>();
        validateSingle("progressWeight", "Tiến độ", progressWeight, errors);
        validateSingle("productWeight", "Sản phẩm", productWeight, errors);
        validateSingle("reportWeight", "Báo cáo", reportWeight, errors);

        if (errors.isEmpty() && progressWeight != null && productWeight != null && reportWeight != null) {
            BigDecimal sum = progressWeight.add(productWeight).add(reportWeight);
            if (sum.compareTo(REQUIRED_TOTAL) != 0) {
                errors.put("weights", "Tổng trọng số ba tiêu chí phải đúng bằng 100% (hiện tại: "
                        + sum.stripTrailingZeros().toPlainString() + "%).");
            }
        }
        return errors;
    }

    public static boolean isCompleteAndValid(List<RubricCriterionRecord> records) {
        if (records.size() != CriterionCode.values().length) {
            return false;
        }
        Map<CriterionCode, BigDecimal> byCode = new EnumMap<>(CriterionCode.class);
        BigDecimal sum = BigDecimal.ZERO;
        for (RubricCriterionRecord record : records) {
            if (record.weightPercent().compareTo(BigDecimal.ZERO) <= 0
                    || record.weightPercent().compareTo(REQUIRED_TOTAL) > 0) {
                return false;
            }
            if (byCode.put(record.code(), record.weightPercent()) != null) {
                return false;
            }
            sum = sum.add(record.weightPercent());
        }
        return byCode.size() == CriterionCode.values().length
                && sum.compareTo(REQUIRED_TOTAL) == 0;
    }

    public static String defaultName(CriterionCode code) {
        return switch (code) {
            case PROGRESS -> "Tiến độ";
            case PRODUCT -> "Sản phẩm";
            case REPORT -> "Báo cáo";
        };
    }

    private static void validateSingle(
            String field,
            String label,
            @Nullable BigDecimal value,
            Map<String, String> errors) {
        if (value == null) {
            errors.put(field, "Vui lòng nhập trọng số tiêu chí " + label + ".");
        } else if (value.compareTo(BigDecimal.ZERO) <= 0) {
            errors.put(field, "Trọng số tiêu chí " + label + " phải lớn hơn 0%.");
        } else if (value.compareTo(REQUIRED_TOTAL) > 0) {
            errors.put(field, "Trọng số tiêu chí " + label + " không được vượt quá 100%.");
        }
    }
}
