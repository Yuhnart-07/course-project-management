package vn.edu.ptit.courseproject.assessment.feedback.application.dto;

import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.assessment.contracts.dto.EffectiveSchedule;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus;
import vn.edu.ptit.courseproject.assessment.submission.application.SubmissionHistoryService;
import vn.edu.ptit.courseproject.registration.contracts.dto.Assignment;
import vn.edu.ptit.courseproject.registration.contracts.dto.GroupSummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.HistoryItem;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectContext;
import vn.edu.ptit.courseproject.shared.pagination.PageResult;

public record SupervisedProjectView(
        ProjectContext project,
        String classCode,
        ClassStatus classStatus,
        GroupSummary group,
        List<MemberRow> members,
        Assignment assignment,
        String advisorName,
        boolean historicalReadOnly,
        @Nullable HistoryItem latestRegistration,
        PageResult<HistoryItem> registrationHistory,
        List<MilestoneSummaryRow> milestones,
        List<SubmissionHistoryService.Extension> extensions,
        @Nullable GradingLockSummary gradingLock) {

    public record MemberRow(
            Long studentId,
            String studentCode,
            String fullName,
            boolean leader,
            boolean inScope) {
    }

    public record MilestoneSummaryRow(
            Long milestoneId,
            String name,
            EffectiveSchedule schedule,
            String windowLabel,
            String windowTone,
            @Nullable Integer latestVersionNo,
            @Nullable Long latestSubmissionId,
            boolean latestLate,
            long latestFeedbackCount,
            long feedbackCount) {
    }

    public record GradingLockSummary(
            Long gradeSheetId,
            Instant gradingStartedAt,
            Instant finalEffectiveClosesAt,
            GradeSheetStatus status) {
    }
}
