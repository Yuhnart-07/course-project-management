package vn.edu.ptit.courseproject.assessment.grading.application;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.contracts.command.AuditLogWriter;
import vn.edu.ptit.courseproject.academic.contracts.dto.AuditEvent;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassState;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.RubricQuery;
import vn.edu.ptit.courseproject.assessment.contracts.dto.EffectiveSchedule;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.GradingStartReceipt;
import vn.edu.ptit.courseproject.assessment.grading.domain.GradingPolicy;
import vn.edu.ptit.courseproject.assessment.grading.infrastructure.persistence.GradingRepository;
import vn.edu.ptit.courseproject.assessment.milestone.domain.MilestoneEntity;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.AssessmentProjectLock;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.JpaMilestoneRepository;
import vn.edu.ptit.courseproject.registration.contracts.command.ProjectCommand;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectRef;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.registration.contracts.dto.StudentSummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.Transition;
import vn.edu.ptit.courseproject.registration.contracts.query.GroupQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

/**
 * Giao dịch bắt đầu chấm và khóa phiên bản cuối kỳ mới nhất (UC-039 · §3.12, §16.9, luồng 8).
 * Thứ tự khóa đồng bộ với MilestoneService, SubmissionWriter và FeedbackWriter để tránh deadlock.
 */
public class GradingStartWriter {

    private final GradingAccess access;
    private final ClassQuery classes;
    private final JpaMilestoneRepository milestoneRepo;
    private final MilestoneQuery schedules;
    private final GroupQuery groups;
    private final RubricQuery rubrics;
    private final ProjectCommand projectCommand;
    private final GradingRepository repository;
    private final AssessmentProjectLock projectLock;
    private final AuditLogWriter audit;
    private final ServerTime clock;

    public GradingStartWriter(GradingAccess access,
                              ClassQuery classes,
                              JpaMilestoneRepository milestoneRepo,
                              MilestoneQuery schedules,
                              GroupQuery groups,
                              RubricQuery rubrics,
                              ProjectCommand projectCommand,
                              GradingRepository repository,
                              AssessmentProjectLock projectLock,
                              AuditLogWriter audit,
                              ServerTime clock) {
        this.access = access;
        this.classes = classes;
        this.milestoneRepo = milestoneRepo;
        this.schedules = schedules;
        this.groups = groups;
        this.rubrics = rubrics;
        this.projectCommand = projectCommand;
        this.repository = repository;
        this.projectLock = projectLock;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public GradingStartReceipt start(Long classId, Long actorId, Long projectId,
                                     Long assignmentId, Integer expectedProjectVersion,
                                     String requestKey, String requestHash) {
        ClassState classState = classes.getClassState(classId);
        var ctx = access.requireActiveSupervisor(projectId);
        if (!classId.equals(ctx.project().classId()) || !actorId.equals(ctx.actor().userId())) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }

        // Thứ tự khóa toàn cục: (0) request lock → (2) projects → (4) milestones → (6) grade_sheets.
        repository.lockRequest(actorId, GradingRepository.OP_BEGIN_GRADING, requestKey);
        if (repository.findRecordedRequest(actorId, GradingRepository.OP_BEGIN_GRADING, requestKey).isPresent()) {
            throw new ConcurrentGradingRequest();
        }
        projectLock.lockProject(projectId);
        classState = classes.getClassState(classId);
        ctx = access.requireActiveSupervisor(projectId);
        if (!classId.equals(ctx.project().classId()) || !actorId.equals(ctx.actor().userId())) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        List<MilestoneEntity> milestones = milestoneRepo.lockByClassIdOrderById(classId);
        if (!ctx.assignment().assignmentId().equals(assignmentId)) {
            throw new ContractException(ErrorCode.VERSION_CONFLICT);
        }

        // Mở lại hồ sơ đang chấm trả về đúng bảng điểm Nháp hiện có (§3.12).
        var existingSheet = repository.lockSheetByProjectId(projectId);
        if (existingSheet.isPresent()) {
            var sheet = existingSheet.get();
            if (ctx.project().status() == ProjectStatus.GRADING
                    && sheet.status() == GradeSheetStatus.DRAFT
                    && sheet.gradingAssignmentId().equals(ctx.assignment().assignmentId())) {
                return new GradingStartReceipt(
                        sheet.id(),
                        projectId,
                        sheet.finalSubmissionId(),
                        sheet.gradingAssignmentId(),
                        sheet.version(),
                        ctx.project().version(),
                        sheet.gradingStartedAt(),
                        sheet.finalEffectiveClosesAt(),
                        true,
                        false);
            }
            throw new ContractException(ErrorCode.INVALID_STATE);
        }

        if (classState.status() != ClassStatus.ACTIVE) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        if (!ctx.project().version().equals(expectedProjectVersion)) {
            throw new ContractException(ErrorCode.VERSION_CONFLICT);
        }

        List<MilestoneEntity> finalMilestones = milestones.stream()
                .filter(m -> m.getType() == MilestoneType.FINAL)
                .toList();
        if (finalMilestones.size() != 1) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        Long finalMilestoneId = finalMilestones.get(0).getId();
        EffectiveSchedule finalSchedule = schedules.getEffectiveSchedule(projectId, finalMilestoneId);
        Instant now = clock.now().truncatedTo(ChronoUnit.MICROS);
        GradingPolicy.requireStartEligible(classState.status(), ctx.project().status(), finalSchedule, now);

        var latestSubmission = repository.lockLatestEligibleFinalSubmission(
                        projectId, finalMilestoneId, finalSchedule.closesAt())
                .orElseThrow(() -> new ContractException(ErrorCode.INVALID_STATE));

        List<StudentSummary> lockedMembers = groups.getLockedMembers(projectId);
        if (lockedMembers.isEmpty()) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        GradingPolicy.validateLockedRubric(rubrics.getLockedRubric(classId));

        Long sheetId = repository.insertGradeSheet(
                projectId, latestSubmission.id(), assignmentId, finalSchedule.closesAt(), now);

        Transition transition = projectCommand.beginGrading(
                new ProjectRef(projectId, expectedProjectVersion), assignmentId, latestSubmission.id(), sheetId);

        if (!repository.recordDeduplication(
                actorId, GradingRepository.OP_BEGIN_GRADING, requestKey, requestHash, sheetId, now)) {
            throw new ConcurrentGradingRequest();
        }

        audit.record(new AuditEvent(
                "BEGIN_GRADING",
                "GRADE_SHEET",
                sheetId,
                ProjectStatus.FINAL_SUBMITTED.name(),
                GradeSheetStatus.DRAFT.name(),
                null,
                "{\"projectId\":%d,\"finalSubmissionId\":%d,\"assignmentId\":%d,\"effectiveClose\":\"%s\"}"
                        .formatted(projectId, latestSubmission.id(), assignmentId, finalSchedule.closesAt())));

        return new GradingStartReceipt(
                sheetId,
                projectId,
                latestSubmission.id(),
                assignmentId,
                0,
                transition.version(),
                now,
                finalSchedule.closesAt(),
                false,
                false);
    }

    static final class ConcurrentGradingRequest extends RuntimeException {
    }
}
