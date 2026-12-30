package vn.edu.ptit.courseproject.assessment.feedback.application.dto;

import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;
import vn.edu.ptit.courseproject.assessment.contracts.dto.EffectiveSchedule;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectContext;

public record SubmissionFeedbackView(
        ProjectContext project,
        String classCode,
        String groupName,
        String milestoneName,
        EffectiveSchedule schedule,
        Long submissionId,
        int versionNo,
        String submittedByName,
        Instant submittedAt,
        boolean late,
        String description,
        @Nullable String repositoryUrl,
        String originalFilename,
        Instant recordedOpensAt,
        Instant recordedDueAt,
        Instant recordedClosesAt,
        List<VersionLink> milestoneVersions,
        boolean newerVersionExists,
        int latestVersionNo,
        Long latestSubmissionId,
        List<FeedbackItem> feedbacks,
        boolean student,
        boolean canAddFeedback,
        @Nullable String readOnlyReason,
        @Nullable Long currentAssignmentId,
        boolean historicalReadOnly) {

    public record VersionLink(
            Long submissionId,
            int versionNo,
            Instant submittedAt,
            boolean late,
            boolean current) {
    }
}
