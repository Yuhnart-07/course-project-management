package vn.edu.ptit.courseproject.assessment.milestone.application;

import java.time.Instant;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.ptit.courseproject.academic.contracts.command.AuditLogWriter;
import vn.edu.ptit.courseproject.academic.contracts.dto.AccountSummary;
import vn.edu.ptit.courseproject.academic.contracts.dto.AuditEvent;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassPlan;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassState;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.academic.contracts.dto.RegistrationPolicy;
import vn.edu.ptit.courseproject.academic.contracts.query.AccountQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.LecturerQuery;
import vn.edu.ptit.courseproject.assessment.contracts.dto.EffectiveSchedule;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.InvalidMilestoneFields;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.MilestoneExtensionInput;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.MilestoneInput;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.ProjectBrief;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.OpportunityReview;
import vn.edu.ptit.courseproject.assessment.milestone.domain.ExtensionKind;
import vn.edu.ptit.courseproject.assessment.milestone.domain.MilestoneEntity;
import vn.edu.ptit.courseproject.assessment.milestone.domain.MilestoneExtensionEntity;
import vn.edu.ptit.courseproject.assessment.milestone.domain.MilestoneSchedulePolicy;
import vn.edu.ptit.courseproject.assessment.milestone.domain.MilestoneSchedulePolicy.GradingLockInfo;
import vn.edu.ptit.courseproject.assessment.milestone.domain.MilestoneSchedulePolicy.ScheduleWindow;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.AssessmentMilestoneReadDao;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.AssessmentProjectLock;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.JpaMilestoneExtensionRepository;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.JpaMilestoneRepository;
import vn.edu.ptit.courseproject.registration.contracts.command.BusinessExceptionCommand;
import vn.edu.ptit.courseproject.registration.contracts.dto.Assignment;
import vn.edu.ptit.courseproject.registration.contracts.dto.Evidence;
import vn.edu.ptit.courseproject.registration.contracts.dto.ExceptionType;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectContext;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.BusinessExceptionQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

/** Giao dịch ghi cho UC-028, UC-029, UC-064 và xác minh cơ hội nộp sau phân công muộn (QĐ03). */
public class MilestoneService {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final Set<ProjectStatus> EXTENDABLE_PROJECT_STATUSES = EnumSet.of(
            ProjectStatus.APPROVED, ProjectStatus.IN_PROGRESS, ProjectStatus.FINAL_SUBMITTED);

    private final JpaMilestoneRepository milestones;
    private final JpaMilestoneExtensionRepository extensions;
    private final AssessmentMilestoneReadDao readDao;
    private final AssessmentProjectLock projectLock;
    private final ClassProjectDirectory projectDirectory;
    private final ClassQuery classQuery;
    private final LecturerQuery lecturerQuery;
    private final AccountQuery accountQuery;
    private final AuditLogWriter auditLogWriter;
    private final ProjectQuery projectQuery;
    private final AssignmentQuery assignmentQuery;
    private final BusinessExceptionQuery exceptionQuery;
    private final BusinessExceptionCommand exceptionCommand;
    private final CurrentUser currentUser;
    private final ServerTime serverTime;

    public MilestoneService(JpaMilestoneRepository milestones,
                            JpaMilestoneExtensionRepository extensions,
                            AssessmentMilestoneReadDao readDao,
                            AssessmentProjectLock projectLock,
                            ClassProjectDirectory projectDirectory,
                            ClassQuery classQuery,
                            LecturerQuery lecturerQuery,
                            AccountQuery accountQuery,
                            AuditLogWriter auditLogWriter,
                            ProjectQuery projectQuery,
                            AssignmentQuery assignmentQuery,
                            BusinessExceptionQuery exceptionQuery,
                            BusinessExceptionCommand exceptionCommand,
                            CurrentUser currentUser,
                            ServerTime serverTime) {
        this.milestones = milestones;
        this.extensions = extensions;
        this.readDao = readDao;
        this.projectLock = projectLock;
        this.projectDirectory = projectDirectory;
        this.classQuery = classQuery;
        this.lecturerQuery = lecturerQuery;
        this.accountQuery = accountQuery;
        this.auditLogWriter = auditLogWriter;
        this.projectQuery = projectQuery;
        this.assignmentQuery = assignmentQuery;
        this.exceptionQuery = exceptionQuery;
        this.exceptionCommand = exceptionCommand;
        this.currentUser = currentUser;
        this.serverTime = serverTime;
    }

    public AccountSummary requireLecturerActor() {
        Long actorId = currentUser.requireUserId();
        AccountSummary account = accountQuery.getAccount(actorId);
        if (!account.enabled()
                || account.userType() != vn.edu.ptit.courseproject.academic.contracts.dto.UserType.LECTURER) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        return account;
    }

    public AccountSummary requireCoordinator(Long classId) {
        Long actorId = currentUser.requireUserId();
        AccountSummary account = accountQuery.getAccount(actorId);
        if (!account.enabled() || !lecturerQuery.isCurrentCoordinator(classId, actorId)) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        return account;
    }

    private ClassState requireCoordinatorForWrite(Long classId) {
        Long actorId = currentUser.requireUserId();
        if (!accountQuery.isAccountEnabled(actorId) || !lecturerQuery.isCurrentCoordinator(classId, actorId)) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        ClassState state = classQuery.getClassState(classId);
        if (state.status() == ClassStatus.CLOSED) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        return state;
    }

    @Transactional
    public Long createMilestone(Long classId, MilestoneInput input) {
        requireCoordinatorForWrite(classId);
        List<MilestoneEntity> existing = milestones.lockByClassIdOrderById(classId);
        ClassPlan plan = classQuery.getClassPlan(classId);
        RegistrationPolicy policy = classQuery.getRegistrationPolicy(classId);

        Instant closesAt = normalizeClosesAt(input);
        String name = trimOrNull(input.name());

        Map<String, String> errors = MilestoneSchedulePolicy.validateMilestoneFields(
                name, input.type(), input.opensAt(), input.dueAt(), closesAt,
                plan, policy.reviewDueAt(), existing, false);
        if (!errors.isEmpty()) {
            throw new InvalidMilestoneFields(errors);
        }
        validateEffectiveChange(classId, existing, loadExtensionsByMilestone(existing), null, input.type(),
                new ScheduleWindow(input.opensAt(), input.dueAt(), closesAt), null, false, "dueAt", "closesAt");

        Instant now = serverTime.now();
        MilestoneEntity saved;
        try {
            saved = milestones.saveAndFlush(new MilestoneEntity(
                    classId, name, input.type(), input.opensAt(), input.dueAt(), closesAt, now));
        } catch (DataIntegrityViolationException failure) {
            if (hasConstraint(failure, "uq_milestones_active")) {
                throw new InvalidMilestoneFields(Map.of(
                        "type", "Lớp đã có mốc nộp cuối kỳ. Mỗi lớp chỉ có tối đa một mốc cuối kỳ."));
            }
            throw failure;
        }

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("after", milestoneSnapshot(saved));
        auditLogWriter.record(new AuditEvent(
                "CREATE_MILESTONE", "MILESTONE", saved.getId(),
                null, null, null, toJson(details)));
        return saved.getId();
    }

    @Transactional
    public void updateMilestone(Long classId, Long milestoneId, MilestoneInput input) {
        requireCoordinatorForWrite(classId);
        List<MilestoneEntity> allMilestones = milestones.lockByClassIdOrderById(classId);
        ClassState state = requireCoordinatorForWrite(classId);
        MilestoneEntity target = findInList(allMilestones, milestoneId)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));

        boolean hasSub = readDao.hasSubmissions(milestoneId);
        boolean hasExt = extensions.existsByMilestoneId(milestoneId);
        Instant closesAt = normalizeClosesAt(input);
        String name = trimOrNull(input.name());

        if (hasSub) {
            boolean changedType = input.type() != target.getType();
            boolean changedOpens = input.opensAt() != null && !input.opensAt().equals(target.getOpensAt());
            boolean changedDue = input.dueAt() != null && !input.dueAt().equals(target.getDueAt());
            boolean changedCloses = closesAt != null && !closesAt.equals(target.getClosesAt());
            if (changedType || changedOpens || changedDue || changedCloses) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
            if (name == null || name.isBlank()) {
                throw new InvalidMilestoneFields(Map.of("name", "Tên mốc nộp là bắt buộc."));
            }
            if (name.codePointCount(0, name.length()) > MilestoneSchedulePolicy.MAX_NAME_LENGTH) {
                throw new InvalidMilestoneFields(Map.of("name",
                        "Tên mốc nộp không vượt quá " + MilestoneSchedulePolicy.MAX_NAME_LENGTH + " ký tự."));
            }
            Map<String, Object> before = milestoneSnapshot(target);
            target.update(name, target.getType(), target.getOpensAt(), target.getDueAt(),
                    target.getClosesAt(), serverTime.now());
            milestones.flush();
            recordUpdateAudit(target, before);
            return;
        }

        if (hasExt) {
            Map<String, String> extErrors = new LinkedHashMap<>();
            if (input.type() != target.getType()) {
                extErrors.put("type", "Mốc đã có lịch sử gia hạn nên không thể đổi loại mốc.");
            }
            if (input.dueAt() != null && input.dueAt().isBefore(target.getDueAt())) {
                extErrors.put("dueAt", "Không thể rút ngắn hạn nộp của mốc đã có lịch sử gia hạn.");
            }
            if (closesAt != null && closesAt.isBefore(target.getClosesAt())) {
                extErrors.put("closesAt", "Không thể rút ngắn thời điểm đóng của mốc đã có lịch sử gia hạn.");
            }
            if (!extErrors.isEmpty()) {
                throw new InvalidMilestoneFields(extErrors);
            }
        }

        ClassPlan plan = classQuery.getClassPlan(classId);
        RegistrationPolicy policy = classQuery.getRegistrationPolicy(classId);
        List<MilestoneEntity> others = allMilestones.stream()
                .filter(m -> !m.getId().equals(milestoneId))
                .toList();

        Map<String, String> errors = MilestoneSchedulePolicy.validateMilestoneFields(
                name, input.type(), input.opensAt(), input.dueAt(), closesAt,
                plan, policy.reviewDueAt(), others, false);
        if (!errors.isEmpty()) {
            throw new InvalidMilestoneFields(errors);
        }

        if (state.status() == ClassStatus.ACTIVE && state.actualOpenAt() != null
                && target.getType() != input.type()
                && (target.getType() == MilestoneType.FINAL
                    || others.stream().noneMatch(m -> m.getType() == MilestoneType.PROGRESS))) {
            throw new InvalidMilestoneFields(Map.of("type", "Lớp đã mở đăng ký phải giữ đủ loại mốc nộp."));
        }
        validateEffectiveChange(classId, allMilestones, loadExtensionsByMilestone(allMilestones), target, input.type(),
                new ScheduleWindow(input.opensAt(), input.dueAt(), closesAt), null, false, "dueAt", "closesAt");

        Map<String, Object> before = milestoneSnapshot(target);
        try {
            target.update(name, input.type(), input.opensAt(), input.dueAt(), closesAt, serverTime.now());
            milestones.flush();
        } catch (DataIntegrityViolationException failure) {
            if (hasConstraint(failure, "uq_milestones_active")) {
                throw new InvalidMilestoneFields(Map.of(
                        "type", "Lớp đã có mốc nộp cuối kỳ. Mỗi lớp chỉ có tối đa một mốc cuối kỳ."));
            }
            throw failure;
        }
        recordUpdateAudit(target, before);
    }

    @Transactional
    public void deleteMilestone(Long classId, Long milestoneId) {
        requireCoordinatorForWrite(classId);
        List<MilestoneEntity> allMilestones = milestones.lockByClassIdOrderById(classId);
        ClassState classState = requireCoordinatorForWrite(classId);
        MilestoneEntity target = findInList(allMilestones, milestoneId)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));

        if (readDao.hasSubmissions(milestoneId) || extensions.existsByMilestoneId(milestoneId)) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        if (classState.status() == ClassStatus.ACTIVE && classState.actualOpenAt() != null) {
            if (target.getType() == MilestoneType.FINAL) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
            long progressCount = allMilestones.stream()
                    .filter(m -> m.getType() == MilestoneType.PROGRESS)
                    .count();
            if (progressCount <= 1) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
        }

        Map<String, Object> before = milestoneSnapshot(target);
        milestones.delete(target);
        milestones.flush();

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("before", before);
        auditLogWriter.record(new AuditEvent(
                "DELETE_MILESTONE", "MILESTONE", milestoneId,
                null, null, null, toJson(details)));
    }

    @Transactional
    public Long extendMilestone(Long classId, Long milestoneId, MilestoneExtensionInput input) {
        requireCoordinatorForWrite(classId);
        Long projectId = input.projectId();
        boolean confirm = projectId != null && input.kind() == ExtensionKind.ON_TIME
                && input.resolveOpportunityException();
        if (projectId != null) {
            requireProjectInClass(classId, projectId);
            // Thứ tự khóa toàn cục: (1) khóa tư vấn cấp lớp (nếu xử lý ngoại lệ) → (2) projects → (4) milestones.
            if (confirm) {
                projectLock.lockClassScope(classId);
            }
            projectLock.lockProject(projectId);
        } else {
            // Tuần tự hóa gia hạn toàn lớp với ClosureService.confirm trên tập hồ sơ của lớp (AT07.4).
            projectLock.lockClassProjects(classId);
        }
        List<MilestoneEntity> allMilestones = milestones.lockByClassIdOrderById(classId);
        requireCoordinatorForWrite(classId);
        if (confirm) {
            assignmentQuery.getCurrentAssignment(projectId);
        }
        MilestoneEntity target = findInList(allMilestones, milestoneId)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));

        ClassPlan plan = classQuery.getClassPlan(classId);
        Map<Long, List<MilestoneExtensionEntity>> byMilestone = loadExtensionsByMilestone(allMilestones);
        List<MilestoneExtensionEntity> targetExts = byMilestone.getOrDefault(milestoneId, List.of());
        Optional<MilestoneEntity> finalMilestoneOpt = allMilestones.stream()
                .filter(m -> m.getType() == MilestoneType.FINAL)
                .findFirst();

        Instant dueBefore;
        Instant closesBefore;
        ScheduleWindow effectiveFinalForScope = null;

        if (projectId != null) {
            ProjectContext project = requireProjectInClass(classId, projectId);
            if (readDao.findGradingLock(projectId).isPresent()
                    || !EXTENDABLE_PROJECT_STATUSES.contains(project.status())) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
            EffectiveSchedule currentEff = MilestoneSchedulePolicy.computeEffectiveSchedule(
                    projectId, target, targetExts, Optional.empty());
            dueBefore = currentEff.dueAt();
            closesBefore = currentEff.closesAt();

            if (target.getType() == MilestoneType.PROGRESS && finalMilestoneOpt.isPresent()) {
                MilestoneEntity fin = finalMilestoneOpt.get();
                EffectiveSchedule finEff = MilestoneSchedulePolicy.computeEffectiveSchedule(
                        projectId, fin, byMilestone.getOrDefault(fin.getId(), List.of()), Optional.empty());
                effectiveFinalForScope = new ScheduleWindow(finEff.opensAt(), finEff.dueAt(), finEff.closesAt());
            }
        } else {
            ScheduleWindow currentClass = MilestoneSchedulePolicy.computeClassEffective(target, targetExts);
            dueBefore = currentClass.dueAt();
            closesBefore = currentClass.closesAt();

            if (target.getType() == MilestoneType.PROGRESS && finalMilestoneOpt.isPresent()) {
                MilestoneEntity fin = finalMilestoneOpt.get();
                effectiveFinalForScope = MilestoneSchedulePolicy.computeClassEffective(
                        fin, byMilestone.getOrDefault(fin.getId(), List.of()));
            }
        }

        Instant dueAfter;
        Instant closesAfter;
        if (input.kind() == ExtensionKind.LATE_WINDOW) {
            dueAfter = dueBefore;
            closesAfter = input.closesAfter();
        } else if (input.kind() == ExtensionKind.ON_TIME) {
            dueAfter = input.dueAfter();
            if (input.closesAfter() == null && dueAfter != null) {
                closesAfter = MilestoneSchedulePolicy.max(closesBefore, dueAfter);
            } else {
                closesAfter = input.closesAfter();
            }
        } else {
            dueAfter = input.dueAfter();
            closesAfter = input.closesAfter();
        }

        String reason = trimOrNull(input.reason());
        Map<String, String> errors = MilestoneSchedulePolicy.validateExtension(
                input.kind(), dueBefore, closesBefore, dueAfter, closesAfter,
                reason, plan, target.getType(), effectiveFinalForScope);
        if (!errors.isEmpty()) {
            throw new InvalidMilestoneFields(errors);
        }

        List<Map<String, Object>> affectedProjects = validateEffectiveChange(classId, allMilestones, byMilestone,
                target, target.getType(), new ScheduleWindow(target.getOpensAt(), dueAfter, closesAfter),
                projectId, true, "dueAfter", "closesAfter");

        Instant now = serverTime.now();
        OpportunityReview prior = null;
        if (confirm) {
            prior = buildReview(classId, projectId, allMilestones, byMilestone, now)
                    .orElseThrow(() -> new InvalidMilestoneFields(Map.of("reason", "Ngoại lệ đã thay đổi. Hãy xem lại lịch.")));
            checkReviewRevision(prior, input.reviewRevision());
        }
        Long actorId = currentUser.requireUserId();
        MilestoneExtensionEntity saved = extensions.saveAndFlush(new MilestoneExtensionEntity(
                milestoneId, projectId, input.kind(),
                dueBefore, dueAfter, closesBefore, closesAfter,
                actorId, now, reason, now));

        boolean resolvedException = false;
        if (prior != null) {
            var adjusted = buildReview(classId, projectId, allMilestones, loadExtensionsByMilestone(allMilestones), now)
                    .orElseThrow(() -> new ContractException(ErrorCode.VERSION_CONFLICT));
            if (!prior.assignmentId().equals(adjusted.assignmentId())
                    || !prior.exceptionId().equals(adjusted.exceptionId())
                    || !prior.projectVersion().equals(adjusted.projectVersion())) {
                throw new ContractException(ErrorCode.VERSION_CONFLICT);
            }
            if (adjusted.canResolve()) {
                exceptionCommand.resolveSubmissionOpportunityIssue(projectId, adjusted.exceptionId(),
                        new Evidence(reason, now, "MILESTONE_EXTENSION", saved.getId(),
                                evidenceJson(prior), evidenceJson(adjusted)));
                resolvedException = true;
            }
        }

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("milestoneId", milestoneId);
        details.put("projectId", projectId);
        details.put("kind", input.kind().name());
        details.put("dueBefore", dueBefore.toString());
        details.put("dueAfter", dueAfter.toString());
        details.put("closesBefore", closesBefore.toString());
        details.put("closesAfter", closesAfter.toString());
        details.put("resolvedOpportunityException", resolvedException);
        details.put("affectedProjects", affectedProjects);
        if (resolvedException) {
            details.put("opportunityExceptionId", prior.exceptionId());
        }

        auditLogWriter.record(new AuditEvent(
                "EXTEND_MILESTONE", "MILESTONE_EXTENSION", saved.getId(),
                null, null, reason, toJson(details)));
        return saved.getId();
    }

    private List<Map<String, Object>> validateEffectiveChange(Long classId, List<MilestoneEntity> all,
            Map<Long, List<MilestoneExtensionEntity>> extensionsByMilestone, MilestoneEntity target,
            MilestoneType candidateType, ScheduleWindow candidate, Long projectId, boolean extension,
            String dueField, String closesField) {
        List<ProjectBrief> projects = projectId == null ? projectDirectory.findByClassId(classId) : List.of();
        Map<Long, GradingLockInfo> locks = readDao.findGradingLocks(projects.stream().map(ProjectBrief::projectId).toList());
        if (projectId == null) {
            validateMilestoneOrder(all, extensionsByMilestone, target, candidateType, candidate,
                    null, "lớp", dueField, closesField);
        } else {
            validateMilestoneOrder(all, extensionsByMilestone, target, candidateType, candidate,
                    projectId, "hồ sơ " + projectId, dueField, closesField);
        }
        List<Map<String, Object>> affected = new ArrayList<>();
        for (ProjectBrief project : projects) {
            Long id = project.projectId();
            var saved = target == null ? List.<MilestoneExtensionEntity>of()
                    : extensionsByMilestone.getOrDefault(target.getId(), List.of());
            if (locks.containsKey(id)) {
                if (!extension && target != null && (target.getType() != candidateType
                        || !new ScheduleWindow(target.getOpensAt(), target.getDueAt(), target.getClosesAt()).equals(candidate))) {
                    var previous = effectiveWindow(target, saved, id, Optional.of(locks.get(id)));
                    var frozen = saved.stream()
                            .filter(e -> !e.getChangedAt().isAfter(locks.get(id).gradingStartedAt())).toList();
                    if (target.getType() != candidateType
                            || !previous.equals(MilestoneSchedulePolicy.withExtensions(candidate, frozen, id))) {
                        throw new InvalidMilestoneFields(Map.of(dueField, "Thay đổi ảnh hưởng lịch đã khóa chấm."));
                    }
                }
                continue;
            }
            validateMilestoneOrder(all, extensionsByMilestone, target, candidateType, candidate, id,
                    project.groupName(), dueField, closesField);
            if (extension && target != null) {
                var before = effectiveWindow(target, saved, id, Optional.empty());
                var after = MilestoneSchedulePolicy.withExtensions(candidate, saved, id);
                if (!before.equals(after)) {
                    affected.add(Map.of("projectId", id,
                            "dueBefore", before.dueAt().toString(), "closesBefore", before.closesAt().toString(),
                            "dueAfter", after.dueAt().toString(), "closesAfter", after.closesAt().toString()));
                }
            }
        }
        return affected;
    }

    private static void validateMilestoneOrder(List<MilestoneEntity> all,
            Map<Long, List<MilestoneExtensionEntity>> extensionsByMilestone, MilestoneEntity target,
            MilestoneType candidateType, ScheduleWindow candidate, Long projectId, String scope,
            String dueField, String closesField) {
        var candidateEffective = MilestoneSchedulePolicy.withExtensions(candidate, target == null ? List.of()
                : extensionsByMilestone.getOrDefault(target.getId(), List.of()), projectId);
        for (MilestoneEntity other : all) {
            if (other == target || other.getType() == candidateType) {
                continue;
            }
            var otherEffective = effectiveWindow(other, extensionsByMilestone.getOrDefault(other.getId(), List.of()),
                    projectId, Optional.empty());
            var progress = candidateType == MilestoneType.PROGRESS ? candidateEffective : otherEffective;
            var fin = candidateType == MilestoneType.FINAL ? candidateEffective : otherEffective;
            if (progress.dueAt().isAfter(fin.dueAt())) {
                throw new InvalidMilestoneFields(Map.of(dueField, "Hạn tiến độ vượt hạn cuối kỳ của " + scope + "."));
            }
            if (progress.closesAt().isAfter(fin.closesAt())) {
                throw new InvalidMilestoneFields(Map.of(closesField, "Đóng tiến độ sau đóng cuối kỳ của " + scope + "."));
            }
        }
    }

    private static ScheduleWindow effectiveWindow(MilestoneEntity milestone, List<MilestoneExtensionEntity> saved,
                                                   Long projectId, Optional<GradingLockInfo> lock) {
        if (projectId == null) {
            return MilestoneSchedulePolicy.computeClassEffective(milestone, saved);
        }
        var schedule = MilestoneSchedulePolicy.computeEffectiveSchedule(projectId, milestone, saved, lock);
        return new ScheduleWindow(schedule.opensAt(), schedule.dueAt(), schedule.closesAt());
    }

    @Transactional
    public void verifySubmissionOpportunity(Long classId, Long projectId, String reason, String revision) {
        requireCoordinatorForWrite(classId);
        requireProjectInClass(classId, projectId);
        // Thứ tự khóa toàn cục: (1) khóa tư vấn cấp lớp → (2) projects → (4) milestones.
        projectLock.lockClassScope(classId);
        projectLock.lockProject(projectId);
        List<MilestoneEntity> all = milestones.lockByClassIdOrderById(classId);
        requireCoordinatorForWrite(classId);
        assignmentQuery.getCurrentAssignment(projectId);

        String basis = trimOrNull(reason);
        if (basis == null || basis.isBlank()) {
            throw new InvalidMilestoneFields(Map.of("reason", "Vui lòng nhập căn cứ xác minh cơ hội nộp."));
        }
        if (basis.codePointCount(0, basis.length()) > MilestoneSchedulePolicy.MAX_REASON_LENGTH) {
            throw new InvalidMilestoneFields(Map.of("reason", "Căn cứ không được vượt quá 2.000 ký tự."));
        }

        Instant now = serverTime.now();
        OpportunityReview review = buildReview(classId, projectId, all, loadExtensionsByMilestone(all), now)
                .orElseThrow(() -> new ContractException(ErrorCode.VERSION_CONFLICT));
        checkReviewRevision(review, revision);
        if (!review.canResolve()) {
            throw new InvalidMilestoneFields(Map.of("reason", "Lịch hiện hành chưa đủ căn cứ để giải quyết ngoại lệ."));
        }
        String details = evidenceJson(review);
        exceptionCommand.resolveSubmissionOpportunityIssue(projectId, review.exceptionId(),
                new Evidence(basis, now, "BUSINESS_EXCEPTION", review.exceptionId(), null, details));
        auditLogWriter.record(new AuditEvent("VERIFY_SUBMISSION_OPPORTUNITY", "BUSINESS_EXCEPTION",
                review.exceptionId(), null, null, basis, details));
    }

    @Transactional(readOnly = true)
    public Optional<OpportunityReview> reviewSubmissionOpportunity(Long classId, Long projectId) {
        requireCoordinator(classId);
        var all = milestones.findByClassIdOrdered(classId);
        return buildReview(classId, projectId, all, loadExtensionsByMilestone(all), serverTime.now());
    }

    private Optional<OpportunityReview> buildReview(Long classId, Long projectId, List<MilestoneEntity> all,
            Map<Long, List<MilestoneExtensionEntity>> byMilestone, Instant now) {
        ProjectContext project = requireProjectInClass(classId, projectId);
        if (!EXTENDABLE_PROJECT_STATUSES.contains(project.status()) || readDao.findGradingLock(projectId).isPresent()) {
            return Optional.empty();
        }
        var issue = exceptionQuery.getOpenExceptions(classId).stream()
                .filter(e -> e.exceptionType() == ExceptionType.LATE_ASSIGNMENT_SUBMISSION
                        && projectId.equals(e.scope().projectId()))
                .findFirst();
        var assignment = assignmentQuery.getCurrentAssignment(projectId);
        if (issue.isEmpty() || assignment.isEmpty()) {
            return Optional.empty();
        }
        Assignment current = assignment.get();
        if (!current.assignmentId().equals(project.currentAssignmentId())) {
            throw new ContractException(ErrorCode.VERSION_CONFLICT);
        }
        List<EffectiveSchedule> schedules = all.stream().sorted(Comparator.comparing(MilestoneEntity::getId))
                .map(m -> MilestoneSchedulePolicy.computeEffectiveSchedule(projectId, m,
                        byMilestone.getOrDefault(m.getId(), List.of()), Optional.empty())).toList();
        var onTime = readDao.onTimeMilestoneIds(projectId);
        var opportunity = MilestoneSchedulePolicy.evaluateOpportunity(current.startedAt(), schedules, false, now, onTime);
        Long exceptionId = issue.get().exceptionId();
        String snapshot = projectId + ":" + project.version() + ":" + current.assignmentId() + ":"
                + current.startedAt() + ":" + exceptionId + ":" + schedules + ":" + onTime.stream().sorted().toList();
        return Optional.of(new OpportunityReview(projectId, project.version(), current.assignmentId(), exceptionId,
                current.startedAt(), schedules, opportunity.evidence(), !opportunity.unresolved(), reviewRevision(snapshot)));
    }

    private ProjectContext requireProjectInClass(Long classId, Long projectId) {
        ProjectContext project = projectQuery.getProject(projectId);
        if (!project.classId().equals(classId)) {
            throw new ContractException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        return project;
    }

    private static void checkReviewRevision(OpportunityReview review, String revision) {
        if (!review.revision().equals(revision)) {
            throw new InvalidMilestoneFields(Map.of("reason", "Căn cứ đã thay đổi. Hãy xem lại lịch trước khi xác nhận."));
        }
    }

    private static String reviewRevision(String snapshot) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(snapshot.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException failure) {
            throw new IllegalStateException("SHA-256 unavailable", failure);
        }
    }

    private static String evidenceJson(OpportunityReview review) {
        return toJson(Map.of("assignmentId", review.assignmentId(), "exceptionId", review.exceptionId(),
                "assignmentStartedAt", review.assignmentStartedAt().toString(), "schedules", review.schedules().stream()
                        .map(s -> Map.of("milestoneId", s.milestoneId(), "opensAt", s.opensAt().toString(),
                                "dueAt", s.dueAt().toString(), "closesAt", s.closesAt().toString())).toList(),
                "evidence", review.evidence()));
    }

    private Map<Long, List<MilestoneExtensionEntity>> loadExtensionsByMilestone(List<MilestoneEntity> list) {
        if (list.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = list.stream().map(MilestoneEntity::getId).toList();
        return MilestoneSchedulePolicy.groupByMilestone(
                extensions.findByMilestoneIdInOrderByChangedAtAscIdAsc(ids));
    }

    private void recordUpdateAudit(MilestoneEntity target, Map<String, Object> before) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("before", before);
        details.put("after", milestoneSnapshot(target));
        auditLogWriter.record(new AuditEvent(
                "UPDATE_MILESTONE", "MILESTONE", target.getId(),
                null, null, null, toJson(details)));
    }

    private static Instant normalizeClosesAt(MilestoneInput input) {
        if (!input.allowLate() && input.dueAt() != null) {
            return input.dueAt();
        }
        return input.closesAt();
    }

    private static String trimOrNull(String value) {
        return value == null ? null : value.trim();
    }

    private static Optional<MilestoneEntity> findInList(List<MilestoneEntity> list, Long id) {
        return list.stream().filter(m -> m.getId().equals(id)).findFirst();
    }

    private static Map<String, Object> milestoneSnapshot(MilestoneEntity m) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", m.getId());
        map.put("classId", m.getClassId());
        map.put("name", m.getName());
        map.put("type", m.getType().name());
        map.put("opensAt", m.getOpensAt().toString());
        map.put("dueAt", m.getDueAt().toString());
        map.put("closesAt", m.getClosesAt().toString());
        return map;
    }

    private static String toJson(Object value) {
        return JSON.writeValueAsString(value);
    }

    private static boolean hasConstraint(Throwable failure, String constraintName) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof org.hibernate.exception.ConstraintViolationException cve
                    && constraintName.equals(cve.getConstraintName())) {
                return true;
            }
        }
        return false;
    }
}
