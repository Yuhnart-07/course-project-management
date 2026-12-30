package vn.edu.ptit.courseproject.assessment.submission.domain;

import java.time.Instant;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.assessment.contracts.dto.EffectiveSchedule;
import vn.edu.ptit.courseproject.assessment.milestone.domain.MilestoneSchedulePolicy;
import vn.edu.ptit.courseproject.assessment.submission.application.dto.SubmissionInput;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;

public final class SubmissionPolicy {
    private SubmissionPolicy() {}

    public static void validate(SubmissionInput input) {
        if (input.projectId() == null || input.projectId() <= 0 || input.milestoneId() == null
                || input.milestoneId() <= 0 || input.milestoneType() == null
                || input.projectVersion() == null || input.projectVersion() < 0
                || input.milestoneVersion() == null || input.milestoneVersion() < 0
                || input.requestKey() == null || !(input.requestKey().matches("[A-Za-z0-9_-]{1,100}")
                || (input.requestKey().matches("v2[.][0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}")
                && input.expectedAssignmentId() != null && input.expectedAssignmentId() > 0))
                || !textFits(input.description(), 5000) || !textFits(input.repositoryUrl(), 2048)) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
    }

    private static boolean textFits(String value, int limit) {
        return value == null || (value.indexOf(0) < 0 && value.codePointCount(0, value.length()) <= limit);
    }

    public static boolean maySubmit(ProjectStatus status) {
        return status == ProjectStatus.IN_PROGRESS || status == ProjectStatus.FINAL_SUBMITTED;
    }

    public static boolean classify(ClassStatus classStatus, ProjectStatus status, EffectiveSchedule schedule,
            Instant recordedAt) {
        if (classStatus != ClassStatus.ACTIVE || !maySubmit(status) || schedule.gradingLocked()) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        return switch (MilestoneSchedulePolicy.classifySubmissionTime(recordedAt, schedule)) {
            case ON_TIME -> false;
            case LATE -> true;
            case BEFORE_OPEN, CLOSED -> throw new ContractException(ErrorCode.DEADLINE_VIOLATION);
        };
    }
}
