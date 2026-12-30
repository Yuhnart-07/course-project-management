package vn.edu.ptit.courseproject.assessment.milestone.application.dto;

import java.time.Instant;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;

public record MilestoneInput(String name, MilestoneType type,
                             Instant opensAt, Instant dueAt,
                             boolean allowLate, Instant closesAt) {
}
