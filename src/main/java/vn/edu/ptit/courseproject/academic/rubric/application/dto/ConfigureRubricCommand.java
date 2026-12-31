package vn.edu.ptit.courseproject.academic.rubric.application.dto;

import java.math.BigDecimal;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record ConfigureRubricCommand(
        @Nullable BigDecimal progressWeight,
        @Nullable BigDecimal productWeight,
        @Nullable BigDecimal reportWeight) {
}
