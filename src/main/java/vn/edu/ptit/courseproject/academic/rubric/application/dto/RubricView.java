package vn.edu.ptit.courseproject.academic.rubric.application.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import vn.edu.ptit.courseproject.academic.contracts.dto.Criterion;
import vn.edu.ptit.courseproject.academic.contracts.dto.CriterionCode;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassDetail;

@NullMarked
public record RubricView(
        CourseClassDetail courseClass,
        List<Criterion> criteria,
        @Nullable Instant lockedAt,
        boolean editable) {

    public RubricView {
        Objects.requireNonNull(courseClass, "courseClass");
        criteria = List.copyOf(Objects.requireNonNull(criteria, "criteria"));
    }

    public @Nullable BigDecimal weightOf(CriterionCode code) {
        return criteria.stream()
                .filter(c -> c.code() == code)
                .map(Criterion::weightPercent)
                .findFirst()
                .orElse(null);
    }

    public boolean isLocked() {
        return lockedAt != null;
    }
}
