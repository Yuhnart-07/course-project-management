package vn.edu.ptit.courseproject.assessment.contracts.dto;

import java.math.BigDecimal;
import java.util.Map;
import org.jspecify.annotations.NullMarked;

/** Chỉ tổng hợp chỉ tiêu được phép từ kết quả đã công bố theo mục 3.16. */
@NullMarked
public record PublishedSummary(
        long projectCount,
        long studentCount,
        Map<String, BigDecimal> aggregates) {

    public PublishedSummary {
        aggregates = Map.copyOf(aggregates);
    }
}
