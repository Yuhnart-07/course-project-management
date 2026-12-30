package vn.edu.ptit.courseproject.assessment.milestone.application.dto;

import java.time.Instant;
import java.util.List;
import vn.edu.ptit.courseproject.assessment.contracts.dto.EffectiveSchedule;

public record OpportunityReview(Long projectId, Integer projectVersion, Long assignmentId, Long exceptionId,
                                Instant assignmentStartedAt, List<EffectiveSchedule> schedules,
                                List<String> evidence, boolean canResolve, String revision) {
}
