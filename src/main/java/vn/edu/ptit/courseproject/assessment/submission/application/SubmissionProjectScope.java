package vn.edu.ptit.courseproject.assessment.submission.application;

import java.util.List;
import vn.edu.ptit.courseproject.academic.contracts.dto.AccountSummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;

/** The adapter must return only projects visible to the actor in the selected class. */
public interface SubmissionProjectScope {
    record Entry(Long projectId, ProjectStatus status, Long assignmentId, boolean enteredExecution) {}
    List<Entry> visibleProjects(Long classId, AccountSummary actor);
}
