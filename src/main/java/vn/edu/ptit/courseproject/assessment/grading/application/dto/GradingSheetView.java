package vn.edu.ptit.courseproject.assessment.grading.application.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.academic.contracts.dto.Criterion;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus;
import vn.edu.ptit.courseproject.registration.contracts.dto.Assignment;
import vn.edu.ptit.courseproject.registration.contracts.dto.GroupSummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectContext;

/** Mô hình dữ liệu tổng hợp cho màn hình UI09 (/projects/{projectId}/grading). */
public record GradingSheetView(
        ProjectContext project,
        String classCode,
        ClassStatus classStatus,
        GroupSummary group,
        Assignment assignment,
        String advisorName,
        boolean historicalReadOnly,
        @Nullable SubmissionInfo submissionInfo,
        @Nullable SheetMeta sheet,
        List<Criterion> criteria,
        boolean rubricReady,
        @Nullable String startBlocker,
        boolean canStartGrading,
        boolean canEditDraft,
        boolean canFinalize,
        List<StudentRow> studentRows,
        int enteredCellCount,
        int reviewedCellCount,
        int totalCellCount,
        FinalizationHistoryView.@Nullable ReturnInfo latestReturn,
        @Nullable FinalizationHistoryView latestFinalization,
        List<FinalizationHistoryView> finalizationHistory,
        List<ScoreDiffItem> draftDiffsFromLatestFinalization) {

    public record SubmissionInfo(
            Long submissionId,
            int versionNo,
            String filename,
            String submittedByName,
            Instant submittedAt,
            boolean late,
            Instant effectiveCloseAt,
            boolean locked) {
    }

    public record SheetMeta(
            Long sheetId,
            GradeSheetStatus status,
            Integer version,
            Long gradingAssignmentId,
            Instant gradingStartedAt,
            Instant finalEffectiveClosesAt,
            @Nullable Instant finalizedAt,
            @Nullable Instant publishedAt,
            @Nullable Long currentFinalizationId,
            @Nullable Long publishedFinalizationId,
            boolean reviewRequired) {
    }

    public record CellView(
            Long studentId,
            Long criterionId,
            @Nullable BigDecimal score,
            @Nullable String comment,
            @Nullable Long enteredById,
            @Nullable String enteredByName,
            @Nullable Long reviewedAssignmentId,
            boolean reviewedByCurrent,
            @Nullable BigDecimal previousFinalizedScore,
            @Nullable Integer previousFinalizedSequenceNo) {
    }

    public record StudentRow(
            Long studentId,
            String studentCode,
            String fullName,
            boolean leader,
            boolean inScope,
            Map<Long, CellView> cellsByCriterionId,
            @Nullable BigDecimal weightedTotal) {
    }
}
