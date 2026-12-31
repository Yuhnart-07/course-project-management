package vn.edu.ptit.courseproject.academic.courseclass.application.dto;

import org.jspecify.annotations.Nullable;

public record CourseClassCommand(
        @Nullable String code,
        @Nullable Long courseId,
        @Nullable Long semesterId) {
}
