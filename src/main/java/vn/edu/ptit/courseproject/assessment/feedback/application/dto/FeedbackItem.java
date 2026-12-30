package vn.edu.ptit.courseproject.assessment.feedback.application.dto;

import java.time.Instant;

public record FeedbackItem(
        Long feedbackId,
        Long submissionId,
        Long lecturerId,
        String lecturerName,
        boolean formerSupervisor,
        String content,
        Instant createdAt) {
}
