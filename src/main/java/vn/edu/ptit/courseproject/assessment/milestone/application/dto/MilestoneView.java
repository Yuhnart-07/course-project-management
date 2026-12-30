package vn.edu.ptit.courseproject.assessment.milestone.application.dto;

import java.time.Instant;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;

public record MilestoneView(Long id, Long classId, String name, MilestoneType type,
                            Instant opensAt, Instant baseDueAt, Instant baseClosesAt,
                            Instant effectiveDueAt, Instant effectiveClosesAt,
                            boolean allowLate, boolean hasSubmissions, boolean hasExtensions) {
}
