package vn.edu.ptit.courseproject.academic.course.application.dto;

import org.jspecify.annotations.Nullable;

public record CourseCommand(
        @Nullable String code,
        @Nullable String name) {
}
