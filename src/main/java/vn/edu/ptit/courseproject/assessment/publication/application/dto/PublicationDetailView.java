package vn.edu.ptit.courseproject.assessment.publication.application.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassInfo;
import vn.edu.ptit.courseproject.academic.contracts.dto.Criterion;
import vn.edu.ptit.courseproject.academic.contracts.dto.CriterionCode;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus;
import vn.edu.ptit.courseproject.assessment.publication.domain.PublicationPolicy.AnomalyFlag;
import vn.edu.ptit.courseproject.assessment.publication.domain.PublicationPolicy.IntegrityReport;
import vn.edu.ptit.courseproject.registration.contracts.dto.Assignment;
import vn.edu.ptit.courseproject.registration.contracts.dto.GroupSummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectContext;
import vn.edu.ptit.courseproject.registration.contracts.dto.StudentSummary;

/**
 * Chi tiết kiểm tra trước công bố, lịch sử trả lại và kết quả đã công bố (UI10 · UC-055, UC-056, UC-038).
 * Tuyệt đối không chứa dữ liệu điểm nháp từ {@code grade_items}.
 */
public record PublicationDetailView(
        ClassInfo classInfo,
        ProjectContext project,
        GroupSummary group,
        List<StudentSummary> lockedMembers,
        @Nullable Assignment assignment,
        @Nullable String supervisorName,
        Long sheetId,
        GradeSheetStatus sheetStatus,
        Integer sheetVersion,
        Instant finalEffectiveClosesAt,
        Instant gradingStartedAt,
        @Nullable Instant finalizedAt,
        @Nullable Instant publishedAt,
        @Nullable String publishedByName,
        @Nullable Long activeFinalizationId,
        @Nullable Integer activeSequenceNo,
        @Nullable LockedSubmissionInfo lockedSubmission,
        List<Criterion> criteria,
        List<MatrixRow> activeRows,
        @Nullable IntegrityReport integrityReport,
        List<AnomalyFlag> anomalies,
        List<FinalizationHistoryEntry> history,
        boolean returnedDraftOnly,
        boolean publishedReadOnly,
        boolean canDecide,
        @Nullable String actionBlocker) {

    public record LockedSubmissionInfo(
            Long submissionId,
            int versionNo,
            Instant submittedAt,
            Instant effectiveClosesAt,
            boolean late,
            String submittedByName,
            String originalFilename,
            String mediaType,
            long sizeBytes,
            String checksumShort,
            String description,
            @Nullable String repositoryUrl) {
    }

    public record MatrixRow(
            Long studentId,
            String studentCode,
            String fullName,
            boolean inScope,
            Map<Long, BigDecimal> scoresByCriterionId,
            Map<Long, String> enteredByNames,
            @Nullable BigDecimal weightedTotal) {
    }

    public record ReturnInfo(
            Long returnedById,
            String returnedByName,
            Instant returnedAt,
            String reason) {
    }

    public record ScoreDiff(
            Long studentId,
            String studentCode,
            String studentName,
            Long criterionId,
            CriterionCode criterionCode,
            String criterionName,
            @Nullable BigDecimal previousScore,
            BigDecimal currentScore,
            @Nullable String previousEnteredByName,
            String currentEnteredByName) {
    }

    public record FinalizationHistoryEntry(
            Long finalizationId,
            int sequenceNo,
            Long finalizedById,
            String finalizedByName,
            Long assignmentId,
            Instant finalizedAt,
            boolean current,
            boolean published,
            @Nullable ReturnInfo returnInfo,
            List<MatrixRow> rows,
            List<ScoreDiff> diffsFromPrevious) {
    }
}
