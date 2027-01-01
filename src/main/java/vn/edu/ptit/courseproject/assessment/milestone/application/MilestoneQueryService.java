package vn.edu.ptit.courseproject.assessment.milestone.application;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.contracts.dto.AccountSummary;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassInfo;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.contracts.query.AccountQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.LecturerQuery;
import vn.edu.ptit.courseproject.assessment.contracts.dto.EffectiveSchedule;
import vn.edu.ptit.courseproject.assessment.contracts.dto.Milestone;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.contracts.dto.Opportunity;
import vn.edu.ptit.courseproject.assessment.contracts.dto.ProposedPlan;
import vn.edu.ptit.courseproject.assessment.contracts.dto.ScheduleChange;
import vn.edu.ptit.courseproject.assessment.contracts.dto.ScheduleCheck;
import vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.MilestoneExtensionView;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.MilestoneTrackingView;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.MilestoneTrackingView.ProjectSubmissionRow;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.MilestoneView;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.ProjectBrief;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.ProjectMilestoneView;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.ProjectMilestoneView.ProjectMilestoneRow;
import vn.edu.ptit.courseproject.assessment.milestone.domain.MilestoneEntity;
import vn.edu.ptit.courseproject.assessment.milestone.domain.MilestoneExtensionEntity;
import vn.edu.ptit.courseproject.assessment.milestone.domain.MilestoneSchedulePolicy;
import vn.edu.ptit.courseproject.assessment.milestone.domain.MilestoneSchedulePolicy.GradingLockInfo;
import vn.edu.ptit.courseproject.assessment.milestone.domain.MilestoneSchedulePolicy.ScheduleWindow;
import vn.edu.ptit.courseproject.assessment.milestone.domain.MilestoneSchedulePolicy.SubmissionTiming;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.AssessmentMilestoneReadDao;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.AssessmentMilestoneReadDao.LatestSubmissionInfo;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.JpaMilestoneExtensionRepository;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.JpaMilestoneRepository;
import vn.edu.ptit.courseproject.registration.contracts.dto.Assignment;
import vn.edu.ptit.courseproject.registration.contracts.dto.ExceptionType;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectContext;
import vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.BusinessExceptionQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.GroupQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

/** Thực thi hợp đồng công khai MilestoneQuery và các truy vấn đọc cho UI08 (UC-030) và UI07 (UC-069). */
@Transactional(readOnly = true)
public class MilestoneQueryService implements MilestoneQuery {

    private final JpaMilestoneRepository milestones;
    private final JpaMilestoneExtensionRepository extensions;
    private final AssessmentMilestoneReadDao readDao;
    private final ClassProjectDirectory projectDirectory;
    private final ClassQuery classQuery;
    private final LecturerQuery lecturerQuery;
    private final AccountQuery accountQuery;
    private final ProjectQuery projectQuery;
    private final GroupQuery groupQuery;
    private final AssignmentQuery assignmentQuery;
    private final BusinessExceptionQuery exceptionQuery;
    private final CurrentUser currentUser;
    private final ServerTime serverTime;

    public MilestoneQueryService(JpaMilestoneRepository milestones,
                                 JpaMilestoneExtensionRepository extensions,
                                 AssessmentMilestoneReadDao readDao,
                                 ClassProjectDirectory projectDirectory,
                                 ClassQuery classQuery,
                                 LecturerQuery lecturerQuery,
                                 AccountQuery accountQuery,
                                 ProjectQuery projectQuery,
                                 GroupQuery groupQuery,
                                 AssignmentQuery assignmentQuery,
                                 BusinessExceptionQuery exceptionQuery,
                                 CurrentUser currentUser,
                                 ServerTime serverTime) {
        this.milestones = milestones;
        this.extensions = extensions;
        this.readDao = readDao;
        this.projectDirectory = projectDirectory;
        this.classQuery = classQuery;
        this.lecturerQuery = lecturerQuery;
        this.accountQuery = accountQuery;
        this.projectQuery = projectQuery;
        this.groupQuery = groupQuery;
        this.assignmentQuery = assignmentQuery;
        this.exceptionQuery = exceptionQuery;
        this.currentUser = currentUser;
        this.serverTime = serverTime;
    }

    @Override
    public List<Milestone> getClassMilestones(Long classId) {
        classQuery.getClassInfo(classId);
        List<MilestoneEntity> list = milestones.findByClassIdOrdered(classId);
        Map<Long, List<MilestoneExtensionEntity>> byMilestone = loadExtensionsByMilestone(list);
        return list.stream()
                .map(m -> MilestoneSchedulePolicy.toMilestoneDto(m, byMilestone.getOrDefault(m.getId(), List.of())))
                .toList();
    }

    @Override
    public EffectiveSchedule getEffectiveSchedule(Long projectId, Long milestoneId) {
        ProjectContext project = projectQuery.getProject(projectId);
        MilestoneEntity milestone = milestones.findByIdAndClassId(milestoneId, project.classId())
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
        List<MilestoneExtensionEntity> exts = extensions.findByMilestoneIdOrderByChangedAtDescIdDesc(milestoneId);
        Optional<GradingLockInfo> lock = readDao.findGradingLock(projectId);
        return MilestoneSchedulePolicy.computeEffectiveSchedule(projectId, milestone, exts, lock);
    }

    @Override
    public ScheduleCheck checkScheduleConsistency(Long classId, ProposedPlan proposedPlan) {
        if (!classQuery.isRegistrationOpeningTask(classId) || !proposedPlan.changes().isEmpty()) {
            requireAdminOrCoordinator(classId);
        }
        classQuery.getClassInfo(classId);
        List<MilestoneEntity> list = milestones.findByClassIdOrdered(classId);
        Map<Long, List<MilestoneExtensionEntity>> byMilestone = loadExtensionsByMilestone(list);

        Set<Long> projectIds = new LinkedHashSet<>();
        for (ScheduleChange change : proposedPlan.changes()) {
            if (change.projectId() != null) {
                if (!classId.equals(projectQuery.getProject(change.projectId()).classId())) {
                    throw new ContractException(ErrorCode.RESOURCE_NOT_FOUND);
                }
                projectIds.add(change.projectId());
            }
        }
        for (List<MilestoneExtensionEntity> exts : byMilestone.values()) {
            for (MilestoneExtensionEntity ext : exts) {
                if (ext.getProjectId() != null) {
                    projectIds.add(ext.getProjectId());
                }
            }
        }
        Map<Long, GradingLockInfo> locks = readDao.findGradingLocks(projectIds);
        return MilestoneSchedulePolicy.evaluateConsistency(classId, proposedPlan, list, byMilestone, locks);
    }

    @Override
    public Opportunity getSubmissionOpportunity(Long projectId, Long assignmentId) {
        ProjectContext project = projectQuery.getProject(projectId);
        requireAdminOrCoordinator(project.classId());

        Assignment assignment = assignmentQuery.getCurrentAssignment(projectId)
                .orElseThrow(() -> new ContractException(ErrorCode.INVALID_STATE));
        if (!assignment.assignmentId().equals(assignmentId)) {
            throw new ContractException(ErrorCode.VERSION_CONFLICT);
        }

        List<MilestoneEntity> list = milestones.findByClassIdOrdered(project.classId());
        Map<Long, List<MilestoneExtensionEntity>> byMilestone = loadExtensionsByMilestone(list);
        Optional<GradingLockInfo> lock = readDao.findGradingLock(projectId);
        List<EffectiveSchedule> schedules = list.stream()
                .map(m -> MilestoneSchedulePolicy.computeEffectiveSchedule(
                        projectId, m, byMilestone.getOrDefault(m.getId(), List.of()), lock))
                .toList();

        boolean hasOpenException = exceptionQuery.getOpenExceptions(project.classId())
                .stream()
                .anyMatch(e -> e.exceptionType() == ExceptionType.LATE_ASSIGNMENT_SUBMISSION
                        && projectId.equals(e.scope().projectId()));

        return MilestoneSchedulePolicy.evaluateOpportunity(assignment.startedAt(), schedules, hasOpenException,
                hasOpenException ? serverTime.now() : assignment.startedAt(), readDao.onTimeMilestoneIds(projectId));
    }

    public AccountSummary requireCoordinator(Long classId) {
        Long actorId = currentUser.requireUserId();
        AccountSummary account = accountQuery.getAccount(actorId);
        if (!account.enabled() || !lecturerQuery.isCurrentCoordinator(classId, actorId)) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        return account;
    }

    public AccountSummary requireStudentActor() {
        Long actorId = currentUser.requireUserId();
        AccountSummary account = accountQuery.getAccount(actorId);
        if (!account.enabled() || account.userType() != UserType.STUDENT) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        return account;
    }

    public AccountSummary requireOfficialMember(Long projectId) {
        Long actorId = currentUser.requireUserId();
        AccountSummary account = accountQuery.getAccount(actorId);
        if (!account.enabled() || !groupQuery.isOfficialMember(projectId, actorId)) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        return account;
    }

    public void requireAdminOrCoordinator(Long classId) {
        Long actorId = currentUser.requireUserId();
        AccountSummary account = accountQuery.getAccount(actorId);
        if (!account.enabled()) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        if (account.userType() == UserType.ADMIN) {
            return;
        }
        if (!lecturerQuery.isCurrentCoordinator(classId, actorId)) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
    }

    public List<MilestoneView> listClassMilestonesForCoordinator(Long classId) {
        requireCoordinator(classId);
        List<MilestoneEntity> list = milestones.findByClassIdOrdered(classId);
        Map<Long, List<MilestoneExtensionEntity>> byMilestone = loadExtensionsByMilestone(list);
        Set<Long> withSubmissions = readDao.milestoneIdsWithSubmissions(
                list.stream().map(MilestoneEntity::getId).toList());
        return list.stream()
                .map(m -> toView(m, byMilestone.getOrDefault(m.getId(), List.of()), withSubmissions.contains(m.getId())))
                .toList();
    }

    public MilestoneView getMilestoneViewForCoordinator(Long classId, Long milestoneId) {
        requireCoordinator(classId);
        MilestoneEntity m = milestones.findByIdAndClassId(milestoneId, classId)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
        List<MilestoneExtensionEntity> exts = extensions.findByMilestoneIdOrderByChangedAtDescIdDesc(milestoneId);
        boolean hasSub = readDao.hasSubmissions(milestoneId);
        return toView(m, exts, hasSub);
    }

    public List<ProjectBrief> listClassProjectsForCoordinator(Long classId) {
        requireCoordinator(classId);
        return projectDirectory.findByClassId(classId);
    }

    public MilestoneTrackingView getMilestoneDetailForCoordinator(Long classId, Long milestoneId) {
        requireCoordinator(classId);
        MilestoneEntity m = milestones.findByIdAndClassId(milestoneId, classId)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
        List<MilestoneExtensionEntity> exts = extensions.findByMilestoneIdOrderByChangedAtDescIdDesc(milestoneId);
        boolean hasSub = readDao.hasSubmissions(milestoneId);
        MilestoneView view = toView(m, exts, hasSub);

        List<ProjectBrief> projects = projectDirectory.findByClassId(classId);
        List<Long> projectIds = projects.stream().map(ProjectBrief::projectId).toList();
        Map<Long, GradingLockInfo> locks = readDao.findGradingLocks(projectIds);
        Map<Long, LatestSubmissionInfo> latestSubs = readDao.findLatestSubmissionsByMilestone(milestoneId);

        Set<Long> openOpportunityProjectIds = exceptionQuery.getOpenExceptions(classId).stream()
                .filter(e -> e.exceptionType() == ExceptionType.LATE_ASSIGNMENT_SUBMISSION && e.scope().projectId() != null)
                .map(e -> e.scope().projectId())
                .collect(Collectors.toSet());

        Map<Long, String> groupNames = new LinkedHashMap<>();
        for (ProjectBrief p : projects) {
            groupNames.put(p.projectId(), p.groupName());
        }

        Set<Long> userIds = new LinkedHashSet<>();
        for (MilestoneExtensionEntity ext : exts) {
            userIds.add(ext.getChangedBy());
        }
        for (LatestSubmissionInfo sub : latestSubs.values()) {
            userIds.add(sub.submittedBy());
        }
        Map<Long, String> userNames = loadUserNames(userIds);

        long onTime = 0;
        long late = 0;
        long missing = 0;
        List<ProjectSubmissionRow> rows = new ArrayList<>();
        for (ProjectBrief p : projects) {
            Optional<GradingLockInfo> lock = Optional.ofNullable(locks.get(p.projectId()));
            EffectiveSchedule effective = MilestoneSchedulePolicy.computeEffectiveSchedule(
                    p.projectId(), m, exts, lock);
            LatestSubmissionInfo sub = latestSubs.get(p.projectId());
            String statusLabel;
            String statusTone;
            if (sub == null) {
                missing++;
                statusLabel = "Chưa nộp";
                statusTone = "neutral";
            } else if (sub.late()) {
                late++;
                statusLabel = "Nộp trễ";
                statusTone = "warning";
            } else {
                onTime++;
                statusLabel = "Đúng hạn";
                statusTone = "success";
            }
            rows.add(new ProjectSubmissionRow(
                    p.projectId(),
                    p.groupName(),
                    p.status(),
                    effective,
                    sub == null ? null : sub.versionNo(),
                    sub == null ? null : sub.submittedAt(),
                    sub == null ? null : sub.late(),
                    sub == null ? null : userNames.getOrDefault(sub.submittedBy(), "Không xác định"),
                    sub == null ? null : sub.originalFilename(),
                    lock.isPresent(),
                    openOpportunityProjectIds.contains(p.projectId()),
                    statusLabel,
                    statusTone));
        }

        List<MilestoneExtensionView> extViews = exts.stream()
                .map(e -> toExtensionView(e, groupNames, userNames))
                .toList();

        return new MilestoneTrackingView(view, onTime, late, missing, rows, extViews);
    }

    public ProjectMilestoneView getProjectMilestonesForStudent(Long projectId) {
        requireOfficialMember(projectId);
        ProjectContext project = projectQuery.getProject(projectId);
        ClassInfo classInfo = classQuery.getClassInfo(project.classId());

        List<MilestoneEntity> list = milestones.findByClassIdOrdered(project.classId());
        Map<Long, List<MilestoneExtensionEntity>> byMilestone = loadExtensionsByMilestone(list);
        Optional<GradingLockInfo> lock = readDao.findGradingLock(projectId);
        Map<Long, LatestSubmissionInfo> latestSubs = readDao.findLatestSubmissionsByProject(projectId);
        Instant now = serverTime.now();

        List<ProjectMilestoneRow> rows = new ArrayList<>();
        List<MilestoneExtensionEntity> applicableExts = new ArrayList<>();
        for (MilestoneEntity m : list) {
            List<MilestoneExtensionEntity> exts = byMilestone.getOrDefault(m.getId(), List.of());
            EffectiveSchedule eff = MilestoneSchedulePolicy.computeEffectiveSchedule(projectId, m, exts, lock);
            boolean extended = !eff.dueAt().equals(m.getDueAt()) || !eff.closesAt().equals(m.getClosesAt());
            LatestSubmissionInfo sub = latestSubs.get(m.getId());
            String[] window = describeWindow(now, eff);
            rows.add(new ProjectMilestoneRow(
                    m.getId(), m.getName(), m.getType(), eff, extended,
                    sub == null ? null : sub.versionNo(),
                    sub == null ? null : sub.submittedAt(),
                    sub == null ? null : sub.late(),
                    window[0], window[1]));
            for (MilestoneExtensionEntity ext : exts) {
                if (ext.getProjectId() == null || projectId.equals(ext.getProjectId())) {
                    if (lock.isEmpty() || !ext.getChangedAt().isAfter(lock.get().gradingStartedAt())) {
                        applicableExts.add(ext);
                    }
                }
            }
        }
        applicableExts.sort((a, b) -> {
            int cmp = b.getChangedAt().compareTo(a.getChangedAt());
            return cmp != 0 ? cmp : b.getId().compareTo(a.getId());
        });

        Set<Long> userIds = applicableExts.stream()
                .map(MilestoneExtensionEntity::getChangedBy)
                .collect(Collectors.toSet());
        Map<Long, String> userNames = loadUserNames(userIds);
        Map<Long, String> groupNames = Map.of(projectId, "Nhóm của bạn");

        List<MilestoneExtensionView> extViews = applicableExts.stream()
                .map(e -> toExtensionView(e, groupNames, userNames))
                .toList();

        return new ProjectMilestoneView(projectId, project.classId(), classInfo.code(), rows, extViews);
    }

    private Map<Long, List<MilestoneExtensionEntity>> loadExtensionsByMilestone(List<MilestoneEntity> list) {
        if (list.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = list.stream().map(MilestoneEntity::getId).toList();
        return MilestoneSchedulePolicy.groupByMilestone(
                extensions.findByMilestoneIdInOrderByChangedAtAscIdAsc(ids));
    }

    private Map<Long, String> loadUserNames(Collection<Long> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        Set<Long> ids = new LinkedHashSet<>(userIds);
        return accountQuery.getAccounts(ids).stream()
                .collect(Collectors.toMap(AccountSummary::userId, AccountSummary::fullName, (a, b) -> a));
    }

    private static MilestoneView toView(MilestoneEntity m, List<MilestoneExtensionEntity> exts, boolean hasSub) {
        ScheduleWindow effective = MilestoneSchedulePolicy.computeClassEffective(m, exts);
        return new MilestoneView(
                m.getId(), m.getClassId(), m.getName(), m.getType(),
                m.getOpensAt(), m.getDueAt(), m.getClosesAt(),
                effective.dueAt(), effective.closesAt(),
                effective.closesAt().isAfter(effective.dueAt()),
                hasSub, !exts.isEmpty());
    }

    private static MilestoneExtensionView toExtensionView(MilestoneExtensionEntity ext,
                                                          Map<Long, String> groupNames,
                                                          Map<Long, String> userNames) {
        String scope = ext.getProjectId() == null
                ? "Toàn lớp"
                : groupNames.getOrDefault(ext.getProjectId(), "Nhóm #" + ext.getProjectId());
        return new MilestoneExtensionView(
                ext.getId(), ext.getMilestoneId(), ext.getProjectId(), scope, ext.getKind(),
                ext.getDueBefore(), ext.getDueAfter(),
                ext.getClosesBefore(), ext.getClosesAfter(),
                userNames.getOrDefault(ext.getChangedBy(), "Không xác định"),
                ext.getChangedAt(), ext.getReason());
    }

    private static String[] describeWindow(Instant now, EffectiveSchedule schedule) {
        if (schedule.gradingLocked()) {
            return new String[]{"Đã khóa chấm", "neutral"};
        }
        SubmissionTiming timing = MilestoneSchedulePolicy.classifySubmissionTime(now, schedule);
        return switch (timing) {
            case BEFORE_OPEN -> new String[]{"Chưa mở nộp", "neutral"};
            case ON_TIME -> new String[]{"Đang mở (đúng hạn)", "success"};
            case LATE -> new String[]{"Đang nhận trễ", "warning"};
            case CLOSED -> new String[]{"Đã đóng nhận bài", "danger"};
        };
    }

    public boolean hasMissingStructureWarning(List<MilestoneView> list) {
        long progress = list.stream().filter(m -> m.type() == MilestoneType.PROGRESS).count();
        long fin = list.stream().filter(m -> m.type() == MilestoneType.FINAL).count();
        return progress < 1 || fin != 1;
    }
}
