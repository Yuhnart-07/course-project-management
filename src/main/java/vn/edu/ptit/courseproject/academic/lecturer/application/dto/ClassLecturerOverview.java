package vn.edu.ptit.courseproject.academic.lecturer.application.dto;

import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.NullMarked;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassSummary;
import vn.edu.ptit.courseproject.academic.lecturer.domain.ClassLecturerRecord;
import vn.edu.ptit.courseproject.academic.lecturer.domain.CoordinatorAssignmentRecord;
import vn.edu.ptit.courseproject.academic.lecturer.domain.LecturerOption;
import vn.edu.ptit.courseproject.registration.contracts.dto.CapacitySummary;

@NullMarked
public record ClassLecturerOverview(
        CourseClassSummary courseClass,
        List<ClassLecturerRecord> lecturers,
        List<CoordinatorAssignmentRecord> coordinatorHistory,
        List<LecturerOption> availableLecturers,
        int activeLecturerCount,
        int totalMaxCapacity,
        Optional<CapacitySummary> capacitySummary) {
}
