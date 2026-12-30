package vn.edu.ptit.courseproject.assessment.milestone.application.dto;

import java.time.Instant;
import vn.edu.ptit.courseproject.assessment.milestone.domain.ExtensionKind;

public record MilestoneExtensionInput(Long projectId, ExtensionKind kind,
                                      Instant dueAfter, Instant closesAfter,
                                      String reason, boolean resolveOpportunityException, String reviewRevision) {
    public MilestoneExtensionInput(Long projectId, ExtensionKind kind, Instant dueAfter, Instant closesAfter,
                                   String reason, boolean resolveOpportunityException) {
        this(projectId, kind, dueAfter, closesAfter, reason, resolveOpportunityException, null);
    }
}
