package vn.edu.ptit.courseproject.assessment.feedback.application;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.contracts.dto.AccountSummary;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassInfo;
import vn.edu.ptit.courseproject.academic.contracts.query.AccountQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.assessment.contracts.dto.EffectiveSchedule;
import vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery;
import vn.edu.ptit.courseproject.assessment.feedback.application.dto.FeedbackItem;
import vn.edu.ptit.courseproject.assessment.feedback.application.dto.SubmissionFeedbackView;
import vn.edu.ptit.courseproject.assessment.feedback.domain.FeedbackPolicy;
import vn.edu.ptit.courseproject.assessment.feedback.infrastructure.persistence.FeedbackRepository;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.JpaMilestoneRepository;
import vn.edu.ptit.courseproject.assessment.submission.application.SubmissionFeedbackCounter;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.persistence.SubmissionReadDao;
import vn.edu.ptit.courseproject.registration.contracts.query.GroupQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

/**
 * Truy vấn phản hồi theo từng phiên bản bài nộp (UC-036, điểm mở BM10 · §3.3, §3.10, §3.14)
 * và triển khai đếm gộp một chiều {@link SubmissionFeedbackCounter} cho trang Bài nộp.
 */
@Transactional(readOnly = true)
public class FeedbackQueryService implements SubmissionFeedbackCounter {

    private final FeedbackAccess access;
    private final AccountQuery accounts;
    private final ClassQuery classes;
    private final GroupQuery groups;
    private final MilestoneQuery schedules;
    private final JpaMilestoneRepository milestoneRepo;
    private final SubmissionReadDao submissionReadDao;
    private final FeedbackRepository feedbackRepository;
    private final ServerTime clock;

    public FeedbackQueryService(FeedbackAccess access,
                                AccountQuery accounts,
                                ClassQuery classes,
                                GroupQuery groups,
                                MilestoneQuery schedules,
                                JpaMilestoneRepository milestoneRepo,
                                SubmissionReadDao submissionReadDao,
                                FeedbackRepository feedbackRepository,
                                ServerTime clock) {
        this.access = access;
        this.accounts = accounts;
        this.classes = classes;
        this.groups = groups;
        this.schedules = schedules;
        this.milestoneRepo = milestoneRepo;
        this.submissionReadDao = submissionReadDao;
        this.feedbackRepository = feedbackRepository;
        this.clock = clock;
    }

    public SubmissionFeedbackView viewSubmissionFeedbacks(Long projectId, Long submissionId) {
        var reader = access.requireFeedbackReader(projectId);
        var project = reader.project();
        var target = submissionReadDao.version(project.classId(), projectId, submissionId)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));

        Long milestoneId = target.receipt().milestoneId();
        var classInfo = classes.getClassInfo(project.classId());
        var group = groups.getGroup(project.groupId());
        if (!group.classId().equals(project.classId())) {
            throw new ContractException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        String milestoneName = milestoneRepo.findById(milestoneId)
                .map(row -> row.getName())
                .orElse("Mốc nộp");
        EffectiveSchedule schedule = schedules.getEffectiveSchedule(projectId, milestoneId);

        List<SubmissionReadDao.Version> sameMilestone = submissionReadDao.history(project.classId(), projectId).stream()
                .filter(row -> row.receipt().milestoneId().equals(milestoneId))
                .toList();
        var milestoneVersions = sameMilestone.stream()
                .map(row -> new SubmissionFeedbackView.VersionLink(
                        row.receipt().submissionId(),
                        row.receipt().version(),
                        row.receipt().submittedAt(),
                        row.receipt().late(),
                        row.receipt().submissionId().equals(submissionId)))
                .toList();
        int latestVersionNo = sameMilestone.isEmpty() ? target.receipt().version()
                : sameMilestone.get(0).receipt().version();
        Long latestSubmissionId = sameMilestone.isEmpty() ? submissionId
                : sameMilestone.get(0).receipt().submissionId();
        boolean newerVersionExists = latestVersionNo > target.receipt().version();

        var rows = feedbackRepository.findBySubmissionId(submissionId);
        Set<Long> userIds = new HashSet<>();
        userIds.add(target.authorId());
        rows.forEach(row -> userIds.add(row.lecturerId()));
        Map<Long, String> displayNames = accounts.getAccounts(userIds).stream()
                .collect(Collectors.toMap(AccountSummary::userId, AccountSummary::fullName, (a, b) -> a));

        Long activeOrFinalLecturerId = reader.assignment() == null ? null : reader.assignment().lecturerId();
        List<FeedbackItem> items = rows.stream()
                .map(row -> new FeedbackItem(
                        row.id(),
                        row.submissionId(),
                        row.lecturerId(),
                        displayNames.getOrDefault(row.lecturerId(), "Không xác định"),
                        activeOrFinalLecturerId != null && !activeOrFinalLecturerId.equals(row.lecturerId()),
                        row.content(),
                        row.createdAt()))
                .toList();

        boolean canAddFeedback = false;
        String readOnlyReason = null;
        Long currentAssignmentId = null;
        if (!reader.student()) {
            Instant now = clock.now().truncatedTo(ChronoUnit.MICROS);
            readOnlyReason = FeedbackPolicy.readOnlyReason(
                    classInfo.status(), project.status(), schedule, now, reader.historicalReadOnly());
            if (readOnlyReason == null && reader.assignment() != null && reader.assignment().endedAt() == null
                    && reader.assignment().assignmentId().equals(project.currentAssignmentId())) {
                canAddFeedback = true;
                currentAssignmentId = reader.assignment().assignmentId();
            }
        }

        return new SubmissionFeedbackView(
                project,
                classInfo.code(),
                group.name(),
                milestoneName,
                schedule,
                submissionId,
                target.receipt().version(),
                displayNames.getOrDefault(target.authorId(), "Không xác định"),
                target.receipt().submittedAt(),
                target.receipt().late(),
                target.description(),
                target.repositoryUrl(),
                target.filename(),
                target.opensAt(),
                target.dueAt(),
                target.closesAt(),
                milestoneVersions,
                newerVersionExists,
                latestVersionNo,
                latestSubmissionId,
                items,
                reader.student(),
                canAddFeedback,
                readOnlyReason,
                currentAssignmentId,
                reader.historicalReadOnly());
    }

    @Override
    public Map<Long, Long> countBySubmissionIds(Collection<Long> submissionIds) {
        return feedbackRepository.countBySubmissionIds(submissionIds);
    }
}
