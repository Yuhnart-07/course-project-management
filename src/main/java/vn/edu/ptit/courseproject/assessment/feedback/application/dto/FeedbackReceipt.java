package vn.edu.ptit.courseproject.assessment.feedback.application.dto;

import java.time.Instant;

public record FeedbackReceipt(
        Long feedbackId,
        Long projectId,
        Long submissionId,
        Long milestoneId,
        Long lecturerId,
        Instant createdAt,
        boolean replayed) {
}
