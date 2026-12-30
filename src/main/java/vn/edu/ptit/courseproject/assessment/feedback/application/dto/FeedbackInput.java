package vn.edu.ptit.courseproject.assessment.feedback.application.dto;

public record FeedbackInput(
        Long projectId,
        Long submissionId,
        Long assignmentId,
        String requestKey,
        String content) {
}
