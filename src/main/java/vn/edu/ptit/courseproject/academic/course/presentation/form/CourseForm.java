package vn.edu.ptit.courseproject.academic.course.presentation.form;

import org.jspecify.annotations.Nullable;

public record CourseForm(
        @Nullable String code,
        @Nullable String name) {
}
