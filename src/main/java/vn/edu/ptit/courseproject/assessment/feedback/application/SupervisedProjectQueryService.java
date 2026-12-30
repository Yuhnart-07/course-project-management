package vn.edu.ptit.courseproject.assessment.feedback.application;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.contracts.dto.AccountSummary;
import vn.edu.ptit.courseproject.academic.contracts.query.AccountQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.assessment.contracts.dto.EffectiveSchedule;
import vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery;
import vn.edu.ptit.courseproject.assessment.feedback.application.dto.SupervisedProjectView;
import vn.edu.ptit.courseproject.assessment.feedback.application.dto.SupervisedProjectView.GradingLockSummary;
import vn.edu.ptit.courseproject.assessment.feedback.application.dto.SupervisedProjectView.MemberRow;
import vn.edu.ptit.courseproject.assessment.feedback.application.dto.SupervisedProjectView.MilestoneSummaryRow;
import vn.edu.ptit.courseproject.assessment.feedback.infrastructure.persistence.FeedbackRepository;
import vn.edu.ptit.courseproject.assessment.milestone.domain.MilestoneEntity;
import vn.edu.ptit.courseproject.assessment.milestone.domain.MilestoneExtensionEntity;
import vn.edu.ptit.courseproject.assessment.milestone.domain.MilestoneSchedulePolicy;
import vn.edu.ptit.courseproject.assessment.milestone.domain.MilestoneSchedulePolicy.GradingLockInfo;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.AssessmentMilestoneReadDao;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.JpaMilestoneExtensionRepository;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.JpaMilestoneRepository;
import vn.edu.ptit.courseproject.assessment.submission.application.SubmissionHistoryService;
import vn.edu.ptit.courseproject.registration.contracts.dto.HistoryItem;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.registration.contracts.dto.StudentSummary;
import vn.edu.ptit.courseproject.registration.contracts.query.GroupQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.pagination.PageRequest;
import vn.edu.ptit.courseproject.shared.pagination.PageResult;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

/**
 * Dịch vụ đọc chi tiết nhóm và hồ sơ đồ án được hướng dẫn (UC-048 · FR12 · UI07 · §3.3, §3.14).
 * Chỉ trả dữ liệu trong phạm vi phân công hiện hành hoặc phân công cuối cùng; không trả điểm nháp.
 */
@Transactional(readOnly = true)
public class SupervisedProjectQueryService {

    public static final int HISTORY_PAGE_SIZE = 10;

    private final FeedbackAccess access;
    private final AccountQuery accounts;
    private final ClassQuery classes;
    private final GroupQuery groups;
    private final ProjectQuery projects;
    private final MilestoneQuery schedules;
    private final JpaMilestoneRepository milestoneRepo;
    private final JpaMilestoneExtensionRepository extensionRepo;
    private final AssessmentMilestoneReadDao milestoneReadDao;
    private final FeedbackRepository feedbackRepository;
    private final ServerTime clock;

    public SupervisedProjectQueryService(FeedbackAccess access,
                                         AccountQuery accounts,
                                         ClassQuery classes,
                                         GroupQuery groups,
                                         ProjectQuery projects,
                                         MilestoneQuery schedules,
                                         JpaMilestoneRepository milestoneRepo,
                                         JpaMilestoneExtensionRepository extensionRepo,
                                         AssessmentMilestoneReadDao milestoneReadDao,
                                         FeedbackRepository feedbackRepository,
                                         ServerTime clock) {
        this.access = access;
        this.accounts = accounts;
        this.classes = classes;
        this.groups = groups;
        this.projects = projects;
        this.schedules = schedules;
        this.milestoneRepo = milestoneRepo;
        this.extensionRepo = extensionRepo;
        this.milestoneReadDao = milestoneReadDao;
        this.feedbackRepository = feedbackRepository;
        this.clock = clock;
    }

    public SupervisedProjectView viewProject(Long projectId, int page) {
        var ctx = access.requireSupervisorForDetail(projectId);
        if (page < 0) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        var project = ctx.project();
        var classInfo = classes.getClassInfo(project.classId());
        var group = groups.getGroup(project.groupId());
        if (!group.classId().equals(project.classId())) {
            throw new ContractException(ErrorCode.RESOURCE_NOT_FOUND);
        }

        List<StudentSummary> lockedMembers = loadLockedMembers(projectId, group.lockedAt());
        List<MemberRow> members = lockedMembers.stream()
                .map(s -> new MemberRow(
                        s.studentId(),
                        s.studentCode(),
                        s.fullName(),
                        s.studentId().equals(group.leaderId()),
                        s.inScope()))
                .toList();

        PageResult<HistoryItem> registrationHistory = projects.getProjectHistory(
                projectId, new PageRequest(page, HISTORY_PAGE_SIZE, null, false));
        HistoryItem latestRegistration = null;
        if (!registrationHistory.items().isEmpty() && page == 0) {
            latestRegistration = registrationHistory.items().get(0);
        } else if (registrationHistory.total() > 0) {
            PageResult<HistoryItem> firstPage = projects.getProjectHistory(
                    projectId, new PageRequest(0, 1, null, false));
            latestRegistration = firstPage.items().isEmpty() ? null : firstPage.items().get(0);
        }

        List<MilestoneEntity> milestoneRows = milestoneRepo.findByClassIdOrdered(project.classId());
        Map<Long, String> milestoneNames = milestoneRows.stream()
                .collect(Collectors.toMap(MilestoneEntity::getId, MilestoneEntity::getName));
        Optional<GradingLockInfo> rawLock = project.status() == ProjectStatus.NOT_COMPLETED
                ? Optional.empty()
                : milestoneReadDao.findGradingLock(projectId);
        Instant cutoff = rawLock.map(GradingLockInfo::gradingStartedAt).orElse(null);

        List<MilestoneExtensionEntity> extensionRows = milestoneNames.isEmpty()
                ? List.of()
                : extensionRepo.findByMilestoneIdInOrderByChangedAtAscIdAsc(milestoneNames.keySet()).stream()
                        .filter(ext -> ext.getProjectId() == null || projectId.equals(ext.getProjectId()))
                        .filter(ext -> cutoff == null || !ext.getChangedAt().isAfter(cutoff))
                        .toList();

        var latestByMilestone = milestoneReadDao.findLatestSubmissionsByProject(projectId);
        Map<Long, Long> feedbackCounts = feedbackRepository.countByMilestoneIdsForProject(
                projectId, milestoneNames.keySet());
        Set<Long> latestSubmissionIds = latestByMilestone.values().stream()
                .map(AssessmentMilestoneReadDao.LatestSubmissionInfo::submissionId)
                .collect(Collectors.toSet());
        Map<Long, Long> latestFeedbackCounts = feedbackRepository.countBySubmissionIds(latestSubmissionIds);

        Set<Long> userIds = new HashSet<>();
        userIds.add(ctx.assignment().lecturerId());
        extensionRows.forEach(ext -> userIds.add(ext.getChangedBy()));
        Map<Long, String> displayNames = accounts.getAccounts(userIds).stream()
                .collect(Collectors.toMap(AccountSummary::userId, AccountSummary::fullName, (a, b) -> a));

        Instant now = clock.now().truncatedTo(ChronoUnit.MICROS);
        List<MilestoneSummaryRow> milestones = milestoneRows.stream().map(row -> {
            EffectiveSchedule schedule = schedules.getEffectiveSchedule(projectId, row.getId());
            String windowLabel;
            String windowTone;
            if (schedule.gradingLocked()) {
                windowLabel = "Đã khóa chấm";
                windowTone = "neutral";
            } else {
                var timing = MilestoneSchedulePolicy.classifySubmissionTime(now, schedule);
                windowLabel = switch (timing) {
                    case BEFORE_OPEN -> "Chưa mở nộp";
                    case ON_TIME -> "Đang nhận đúng hạn";
                    case LATE -> "Đang nhận trễ";
                    case CLOSED -> "Đã đóng nhận bài";
                };
                windowTone = switch (timing) {
                    case BEFORE_OPEN -> "neutral";
                    case ON_TIME -> "success";
                    case LATE -> "warning";
                    case CLOSED -> "neutral";
                };
            }
            var latest = latestByMilestone.get(row.getId());
            return new MilestoneSummaryRow(
                    row.getId(),
                    row.getName(),
                    schedule,
                    windowLabel,
                    windowTone,
                    latest == null ? null : latest.versionNo(),
                    latest == null ? null : latest.submissionId(),
                    latest != null && latest.late(),
                    latest == null ? 0L : latestFeedbackCounts.getOrDefault(latest.submissionId(), 0L),
                    feedbackCounts.getOrDefault(row.getId(), 0L));
        }).toList();

        List<SubmissionHistoryService.Extension> extensions = extensionRows.stream()
                .map(ext -> new SubmissionHistoryService.Extension(
                        ext.getMilestoneId(),
                        milestoneNames.get(ext.getMilestoneId()),
                        ext.getProjectId() == null,
                        displayNames.getOrDefault(ext.getChangedBy(), "Không xác định"),
                        ext.getChangedAt(),
                        ext.getDueBefore(),
                        ext.getDueAfter(),
                        ext.getClosesBefore(),
                        ext.getClosesAfter(),
                        ext.getReason()))
                .toList();

        GradingLockSummary lockSummary = rawLock.map(lock -> new GradingLockSummary(
                lock.sheetId(),
                lock.gradingStartedAt(),
                lock.finalEffectiveClosesAt(),
                lock.status())).orElse(null);

        return new SupervisedProjectView(
                project,
                classInfo.code(),
                classInfo.status(),
                group,
                members,
                ctx.assignment(),
                displayNames.getOrDefault(ctx.assignment().lecturerId(), "Không xác định"),
                ctx.historicalReadOnly(),
                latestRegistration,
                registrationHistory,
                milestones,
                extensions,
                lockSummary);
    }

    private List<StudentSummary> loadLockedMembers(Long projectId, Instant lockedAt) {
        if (lockedAt == null) {
            return List.of();
        }
        try {
            return groups.getLockedMembers(projectId);
        } catch (ContractException ex) {
            if (ex.code() == ErrorCode.INVALID_STATE) {
                return List.of();
            }
            throw ex;
        }
    }
}
