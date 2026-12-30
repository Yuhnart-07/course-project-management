package vn.edu.ptit.courseproject.assessment.submission.application.dto;

import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;

public record SubmissionInput(Long projectId, Long milestoneId, MilestoneType milestoneType,
        Long expectedAssignmentId, Integer projectVersion, Integer milestoneVersion, String requestKey, String description,
        String repositoryUrl, String originalFilename, String declaredType) {

    public SubmissionInput {
        if (description == null) {
            description = "";
        }
        if (repositoryUrl != null && repositoryUrl.isBlank()) {
            repositoryUrl = null;
        }
    }
}
