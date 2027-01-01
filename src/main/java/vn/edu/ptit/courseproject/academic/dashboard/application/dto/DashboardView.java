package vn.edu.ptit.courseproject.academic.dashboard.application.dto;

import java.util.List;
import vn.edu.ptit.courseproject.registration.contracts.dto.StudentProject;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassDetail;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassSummary;
import vn.edu.ptit.courseproject.assessment.contracts.dto.ClassSubmissionSummary;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradingSummary;
import vn.edu.ptit.courseproject.assessment.contracts.dto.PublishedSummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.CapacitySummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.EnrollmentSummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.ExceptionSummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectSummary;

@NullMarked
public record DashboardView(
        UserType role,
        boolean coordinatorOfSelectedClass,
        boolean canViewRubric,
        List<CourseClassSummary> classes,
        @Nullable CourseClassDetail selectedClass,
        @Nullable EnrollmentSummary enrollmentSummary,
        @Nullable ProjectSummary projectSummary,
        @Nullable CapacitySummary capacitySummary,
        @Nullable ClassSubmissionSummary submissionSummary,
        @Nullable GradingSummary gradingSummary,
        @Nullable PublishedSummary publishedSummary,
        List<ExceptionSummary> openExceptions,
        @Nullable StudentProject studentProject,
        boolean officialMember) {

    public DashboardView {
        Objects.requireNonNull(role, "role");
        classes = List.copyOf(Objects.requireNonNull(classes, "classes"));
        openExceptions = List.copyOf(Objects.requireNonNull(openExceptions, "openExceptions"));
    }
}
