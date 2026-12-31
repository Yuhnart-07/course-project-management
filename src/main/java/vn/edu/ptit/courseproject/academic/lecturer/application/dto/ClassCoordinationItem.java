package vn.edu.ptit.courseproject.academic.lecturer.application.dto;

import java.util.Optional;
import org.jspecify.annotations.NullMarked;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassSummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.CapacitySummary;

@NullMarked
public record ClassCoordinationItem(
        CourseClassSummary courseClass,
        int activeLecturerCount,
        int totalMaxCapacity,
        Optional<CapacitySummary> capacitySummary) {
}
