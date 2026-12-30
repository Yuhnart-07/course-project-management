package vn.edu.ptit.courseproject.assessment.milestone.application.dto;

import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;

public record ProjectBrief(Long projectId, String groupName, ProjectStatus status) {
}
