package vn.edu.ptit.courseproject.assessment.feedback.application;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.contracts.command.AuditLogWriter;
import vn.edu.ptit.courseproject.academic.contracts.dto.AuditEvent;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassState;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.assessment.contracts.dto.EffectiveSchedule;
import vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery;
import vn.edu.ptit.courseproject.assessment.feedback.application.dto.FeedbackInput;
import vn.edu.ptit.courseproject.assessment.feedback.application.dto.FeedbackReceipt;
import vn.edu.ptit.courseproject.assessment.feedback.domain.FeedbackPolicy;
import vn.edu.ptit.courseproject.assessment.feedback.infrastructure.persistence.FeedbackRepository;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.AssessmentProjectLock;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.JpaMilestoneRepository;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

/**
 * Giao dịch ghi phản hồi phiên bản bài nộp (BM10 · UC-035 · §3.18, §16.8).
 * Thứ tự khóa đồng bộ với MilestoneService và SubmissionWriter để tránh deadlock:
 * lớp -> hồ sơ/phân công -> mốc nộp (ID tăng dần) -> khóa chống gửi lặp -> hàng submissions.
 */
public class FeedbackWriter {

    private final FeedbackAccess access;
    private final ClassQuery classes;
    private final JpaMilestoneRepository milestoneRepo;
    private final MilestoneQuery schedules;
    private final FeedbackRepository repository;
    private final AssessmentProjectLock projectLock;
    private final AuditLogWriter audit;
    private final ServerTime clock;

    public FeedbackWriter(FeedbackAccess access,
                          ClassQuery classes,
                          JpaMilestoneRepository milestoneRepo,
                          MilestoneQuery schedules,
                          FeedbackRepository repository,
                          AssessmentProjectLock projectLock,
                          AuditLogWriter audit,
                          ServerTime clock) {
        this.access = access;
        this.classes = classes;
        this.milestoneRepo = milestoneRepo;
        this.schedules = schedules;
        this.repository = repository;
        this.projectLock = projectLock;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public FeedbackReceipt write(FeedbackInput input, Long classId, Long actorId, String requestHash) {
        ClassState state = classes.getClassState(classId);
        var ctx = access.requireSupervisorForWrite(input.projectId());
        if (!classId.equals(ctx.project().classId()) || !actorId.equals(ctx.actor().userId())) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }

        // Thứ tự khóa toàn cục: (0) request lock → (2) projects → (4) milestones → (5) submissions.
        repository.lockRequest(actorId, input.requestKey());
        if (repository.findRecordedRequest(actorId, input.requestKey()).isPresent()) {
            throw new ConcurrentFeedbackRequest();
        }
        projectLock.lockProject(input.projectId());
        state = classes.getClassState(classId);
        ctx = access.requireSupervisorForWrite(input.projectId());
        if (!classId.equals(ctx.project().classId()) || !actorId.equals(ctx.actor().userId())) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        var classMilestones = milestoneRepo.lockByClassIdOrderById(classId);
        if (!ctx.assignment().assignmentId().equals(input.assignmentId())) {
            throw new ContractException(ErrorCode.VERSION_CONFLICT);
        }

        var lockedSub = repository.lockSubmission(classId, input.projectId(), input.submissionId())
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
        boolean milestoneInClass = classMilestones.stream()
                .anyMatch(row -> row.getId().equals(lockedSub.milestoneId()));
        if (!milestoneInClass) {
            throw new ContractException(ErrorCode.RESOURCE_NOT_FOUND);
        }

        EffectiveSchedule schedule = schedules.getEffectiveSchedule(input.projectId(), lockedSub.milestoneId());
        Instant now = clock.now().truncatedTo(ChronoUnit.MICROS);
        FeedbackPolicy.requireWritableWindow(state.status(), ctx.project().status(), schedule, now);

        Long feedbackId = repository.insertFeedback(lockedSub.submissionId(), actorId, input.content(), now);
        if (!repository.recordDeduplication(actorId, input.requestKey(), requestHash, feedbackId, now)) {
            throw new ConcurrentFeedbackRequest();
        }
        audit.record(new AuditEvent(
                "FEEDBACK",
                "FEEDBACK",
                feedbackId,
                null,
                null,
                null,
                "{\"projectId\":%d,\"milestoneId\":%d,\"submissionId\":%d,\"assignmentId\":%d}"
                        .formatted(input.projectId(), lockedSub.milestoneId(),
                                lockedSub.submissionId(), ctx.assignment().assignmentId())));
        return new FeedbackReceipt(feedbackId, input.projectId(), lockedSub.submissionId(),
                lockedSub.milestoneId(), actorId, now, false);
    }

    static final class ConcurrentFeedbackRequest extends RuntimeException {
    }
}
