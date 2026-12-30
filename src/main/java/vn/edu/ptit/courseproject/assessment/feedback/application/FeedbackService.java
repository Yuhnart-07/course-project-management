package vn.edu.ptit.courseproject.assessment.feedback.application;

import java.util.Optional;
import vn.edu.ptit.courseproject.assessment.feedback.application.dto.FeedbackInput;
import vn.edu.ptit.courseproject.assessment.feedback.application.dto.FeedbackReceipt;
import vn.edu.ptit.courseproject.assessment.feedback.domain.FeedbackPolicy;
import vn.edu.ptit.courseproject.assessment.feedback.infrastructure.persistence.FeedbackRepository;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.persistence.SubmissionReadDao;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;

/**
 * Điều phối ghi phản hồi phiên bản bài nộp ngoài giao dịch để xử lý đối chiếu gửi lặp sau rollback.
 */
public class FeedbackService {

    private final FeedbackAccess access;
    private final SubmissionReadDao submissionReadDao;
    private final FeedbackRepository repository;
    private final FeedbackWriter writer;

    public FeedbackService(FeedbackAccess access,
                           SubmissionReadDao submissionReadDao,
                           FeedbackRepository repository,
                           FeedbackWriter writer) {
        this.access = access;
        this.submissionReadDao = submissionReadDao;
        this.repository = repository;
        this.writer = writer;
    }

    public FeedbackReceipt addFeedback(FeedbackInput input) {
        var ctx = access.requireSupervisorForWrite(input.projectId());
        submissionReadDao.version(ctx.project().classId(), input.projectId(), input.submissionId())
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));

        Long assignmentId = FeedbackPolicy.validateAssignmentId(input.assignmentId());
        String requestKey = FeedbackPolicy.validateRequestKey(input.requestKey());
        String normalizedContent = FeedbackPolicy.normalizeAndValidateContent(input.content());
        String requestHash = FeedbackFingerprint.hash(input.projectId(), input.submissionId(),
                assignmentId, normalizedContent);

        Optional<FeedbackReceipt> replayed = replayIfRecorded(ctx.actor().userId(), input.projectId(),
                input.submissionId(), requestKey, requestHash);
        if (replayed.isPresent()) {
            return replayed.get();
        }
        if (!ctx.assignment().assignmentId().equals(assignmentId)) {
            throw new ContractException(ErrorCode.VERSION_CONFLICT);
        }

        FeedbackInput normalizedInput = new FeedbackInput(input.projectId(), input.submissionId(),
                assignmentId, requestKey, normalizedContent);
        try {
            return writer.write(normalizedInput, ctx.project().classId(), ctx.actor().userId(), requestHash);
        } catch (FeedbackWriter.ConcurrentFeedbackRequest race) {
            var currentCtx = access.requireSupervisorForWrite(input.projectId());
            return replayIfRecorded(currentCtx.actor().userId(), input.projectId(),
                    input.submissionId(), requestKey, requestHash)
                    .orElseThrow(() -> new ContractException(ErrorCode.DUPLICATE_REQUEST_CONFLICT));
        }
    }

    private Optional<FeedbackReceipt> replayIfRecorded(long actorId, Long projectId, Long submissionId,
                                                       String requestKey, String requestHash) {
        Optional<FeedbackRepository.RecordedFeedback> existing = repository.findRecordedRequest(actorId, requestKey);
        if (existing.isEmpty()) {
            return Optional.empty();
        }
        FeedbackRepository.RecordedFeedback recorded = existing.get();
        if (!requestHash.equals(recorded.hash())
                || recorded.feedbackId() == null
                || !projectId.equals(recorded.projectId())
                || !submissionId.equals(recorded.submissionId())) {
            throw new ContractException(ErrorCode.DUPLICATE_REQUEST_CONFLICT);
        }
        return Optional.of(new FeedbackReceipt(
                recorded.feedbackId(),
                recorded.projectId(),
                recorded.submissionId(),
                recorded.milestoneId(),
                recorded.lecturerId(),
                recorded.createdAt(),
                true));
    }
}
