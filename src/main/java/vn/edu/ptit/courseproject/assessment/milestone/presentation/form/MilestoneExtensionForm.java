package vn.edu.ptit.courseproject.assessment.milestone.presentation.form;

import java.time.Instant;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.MilestoneExtensionInput;
import vn.edu.ptit.courseproject.assessment.milestone.domain.ExtensionKind;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

public record MilestoneExtensionForm(
        Long projectId,
        ExtensionKind kind,
        @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm") LocalDateTime dueAfter,
        @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm") LocalDateTime closesAfter,
        String reason,
        Boolean resolveOpportunityException,
        String reviewRevision) {

    public boolean isResolveOpportunityException() {
        return Boolean.TRUE.equals(resolveOpportunityException);
    }

    public static MilestoneExtensionForm defaults(Long projectId) {
        return new MilestoneExtensionForm(projectId, ExtensionKind.ON_TIME, null, null, "", false, null);
    }

    public MilestoneExtensionInput toInput() {
        return new MilestoneExtensionInput(
                projectId, kind, toInstant(dueAfter), toInstant(closesAfter), reason, isResolveOpportunityException(),
                reviewRevision);
    }

    private static Instant toInstant(LocalDateTime local) {
        return local == null ? null : local.atZone(ServerTime.DISPLAY_ZONE).toInstant();
    }
}
