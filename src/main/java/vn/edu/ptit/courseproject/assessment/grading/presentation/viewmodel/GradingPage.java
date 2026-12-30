package vn.edu.ptit.courseproject.assessment.grading.presentation.viewmodel;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.GradingSheetView;
import vn.edu.ptit.courseproject.shared.web.PageShell;
import vn.edu.ptit.courseproject.shared.web.StatusBadge;

/** View model cho màn hình UI09 (/projects/{projectId}/grading). */
public record GradingPage(
        GradingSheetView view,
        StatusBadge projectBadge,
        @Nullable StatusBadge sheetBadge,
        String classStatusLabel,
        Map<String, String> projectDetails,
        List<PageShell.Link> tabs,
        boolean submissionAvailable,
        boolean supervisionAvailable,
        @Nullable String startRequestKey,
        @Nullable String finalizeRequestKey,
        @Nullable String successMessage,
        @Nullable String errorBanner,
        Map<String, String> fieldErrors,
        Map<String, String> enteredScores,
        Map<String, String> enteredComments,
        Set<String> enteredConfirms,
        Set<String> invalidCellIds) {

    public String cellKey(Long studentId, Long criterionId) {
        return studentId + "_" + criterionId;
    }

    public String scoreValue(Long studentId, Long criterionId, @Nullable String fallback) {
        String key = cellKey(studentId, criterionId);
        if (enteredScores.containsKey(key)) {
            return enteredScores.get(key);
        }
        return fallback == null ? "" : fallback;
    }

    public String commentValue(Long studentId, Long criterionId, @Nullable String fallback) {
        String key = cellKey(studentId, criterionId);
        if (enteredComments.containsKey(key)) {
            return enteredComments.get(key);
        }
        return fallback == null ? "" : fallback;
    }

    public boolean confirmChecked(Long studentId, Long criterionId, boolean defaultValue) {
        String key = cellKey(studentId, criterionId);
        if (!enteredConfirms.isEmpty() || !enteredScores.isEmpty()) {
            return enteredConfirms.contains(key);
        }
        return defaultValue;
    }

    public boolean isCellInvalid(Long studentId, Long criterionId) {
        return invalidCellIds.contains("score_" + cellKey(studentId, criterionId));
    }

    public @Nullable String cellError(Long studentId, Long criterionId) {
        return fieldErrors.get("score_" + cellKey(studentId, criterionId));
    }
}
