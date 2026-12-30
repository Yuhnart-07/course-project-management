package vn.edu.ptit.courseproject.assessment.milestone.application.dto;

import java.time.Instant;
import java.util.List;
import vn.edu.ptit.courseproject.assessment.contracts.dto.EffectiveSchedule;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;

public record MilestoneTrackingView(MilestoneView milestone,
                                    long submittedOnTimeCount,
                                    long submittedLateCount,
                                    long missingCount,
                                    List<ProjectSubmissionRow> rows,
                                    List<MilestoneExtensionView> extensions) {

    public record ProjectSubmissionRow(Long projectId, String groupName, ProjectStatus projectStatus,
                                       EffectiveSchedule effectiveSchedule,
                                       Integer latestVersionNo, Instant latestSubmittedAt,
                                       Boolean latestIsLate, String latestSubmittedByName,
                                       String latestFilename, boolean gradingLocked,
                                       boolean hasOpenOpportunityException,
                                       String statusLabel, String statusTone) {
    }
}
