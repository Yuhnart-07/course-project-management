package vn.edu.ptit.courseproject.assessment.grading.application;

import java.util.List;
import org.jspecify.annotations.Nullable;
import vn.edu.ptit.courseproject.academic.contracts.dto.AccountSummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;

/** Cổng đọc tập hồ sơ lớp đã lọc theo quyền người xem phục vụ GradingQuery.getClassGradingSummary. */
public interface GradingProjectScope {

    record Entry(Long projectId, ProjectStatus status, @Nullable Long assignmentId) {
    }

    List<Entry> visibleProjects(Long classId, AccountSummary actor);
}
