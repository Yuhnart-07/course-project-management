package vn.edu.ptit.courseproject.assessment.milestone.application.dto;

import java.time.Instant;
import vn.edu.ptit.courseproject.assessment.milestone.domain.ExtensionKind;

public record MilestoneExtensionView(Long id, Long milestoneId, Long projectId,
                                     String scopeLabel, ExtensionKind kind,
                                     Instant dueBefore, Instant dueAfter,
                                     Instant closesBefore, Instant closesAfter,
                                     String changedByName, Instant changedAt, String reason) {
}
