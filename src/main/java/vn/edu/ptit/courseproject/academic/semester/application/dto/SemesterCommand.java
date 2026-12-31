package vn.edu.ptit.courseproject.academic.semester.application.dto;

import java.time.LocalDate;
import org.jspecify.annotations.Nullable;

public record SemesterCommand(
        @Nullable String code,
        @Nullable String name,
        @Nullable LocalDate startsOn,
        @Nullable LocalDate endsOn) {
}
