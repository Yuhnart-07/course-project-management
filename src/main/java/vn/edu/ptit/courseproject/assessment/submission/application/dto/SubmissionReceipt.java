package vn.edu.ptit.courseproject.assessment.submission.application.dto;

import java.time.Instant;

public record SubmissionReceipt(Long projectId, Long milestoneId, Long submissionId, int version,
        Instant submittedAt, boolean late) {}
