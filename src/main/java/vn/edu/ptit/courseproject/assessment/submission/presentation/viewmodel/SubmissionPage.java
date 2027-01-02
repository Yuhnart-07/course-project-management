package vn.edu.ptit.courseproject.assessment.submission.presentation.viewmodel;

import java.util.List;
import java.util.Map;
import vn.edu.ptit.courseproject.assessment.submission.application.SubmissionHistoryService.History;
import vn.edu.ptit.courseproject.assessment.submission.application.SubmissionHistoryService.MilestoneHistory;
import vn.edu.ptit.courseproject.assessment.submission.application.SubmissionHistoryService.SubmittedVersion;

public record SubmissionPage(History history, List<MilestoneRow> milestones, SubmittedVersion received,
        boolean student, String statusLabel, boolean feedbackAvailable, Map<Long, Long> feedbackCounts) {
    public SubmissionPage(History history, List<MilestoneRow> milestones, SubmittedVersion received,
            boolean student, String statusLabel) {
        this(history, milestones, received, student, statusLabel, false, Map.of());
    }

    public long feedbackCount(Long submissionId) {
        return feedbackCounts.getOrDefault(submissionId, 0L);
    }

    public record MilestoneRow(MilestoneHistory history, String window, String requestKey) {
        public List<SubmittedVersion> latest() {
            return history.versions().stream().limit(1).toList();
        }

        public List<SubmittedVersion> previous() {
            return history.versions().stream().skip(1).toList();
        }
    }
}
