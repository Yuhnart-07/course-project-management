package vn.edu.ptit.courseproject.assessment.submission.presentation.form;

public record SubmissionForm(String milestoneId, String milestoneType, String expectedAssignmentId, String projectVersion,
        String milestoneVersion, String requestKey, String description, String repositoryUrl) {}
