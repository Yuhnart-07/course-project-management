package vn.edu.ptit.courseproject.academic.rubric.presentation.form;

import java.math.BigDecimal;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record RubricForm(
        @Nullable BigDecimal progressWeight,
        @Nullable BigDecimal productWeight,
        @Nullable BigDecimal reportWeight) {
}
