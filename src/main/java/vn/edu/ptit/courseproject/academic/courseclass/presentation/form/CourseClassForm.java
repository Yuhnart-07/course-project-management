package vn.edu.ptit.courseproject.academic.courseclass.presentation.form;

import org.jspecify.annotations.Nullable;

public record CourseClassForm(
        @Nullable String code,
        @Nullable Long courseId,
        @Nullable Long semesterId) {
}
