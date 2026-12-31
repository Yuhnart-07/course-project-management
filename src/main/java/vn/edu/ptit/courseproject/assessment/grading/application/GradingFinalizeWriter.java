package vn.edu.ptit.courseproject.assessment.grading.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.contracts.command.AuditLogWriter;
import vn.edu.ptit.courseproject.academic.contracts.dto.AuditEvent;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassState;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.academic.contracts.dto.Criterion;
import vn.edu.ptit.courseproject.academic.contracts.dto.Rubric;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.RubricQuery;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.FinalizationReceipt;
import vn.edu.ptit.courseproject.assessment.grading.domain.GradingPolicy;
import vn.edu.ptit.courseproject.assessment.grading.infrastructure.persistence.GradingRepository;
import vn.edu.ptit.courseproject.assessment.grading.infrastructure.persistence.GradingRepository.ItemRow;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.AssessmentProjectLock;
import vn.edu.ptit.courseproject.registration.contracts.command.ProjectCommand;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectRef;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.registration.contracts.dto.SheetRef;
import vn.edu.ptit.courseproject.registration.contracts.dto.StudentSummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.Transition;
import vn.edu.ptit.courseproject.registration.contracts.query.GroupQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

/**
 * Giao dịch chốt hoặc chốt lại bảng điểm (UC-041 · §3.11–3.12, §16.9, luồng 8).
 */
public class GradingFinalizeWriter {

    private final GradingAccess access;
    private final ClassQuery classes;
    private final GroupQuery groups;
    private final RubricQuery rubrics;
    private final ProjectCommand projectCommand;
    private final GradingRepository repository;
    private final AssessmentProjectLock projectLock;
    private final AuditLogWriter audit;
    private final ServerTime clock;

    public GradingFinalizeWriter(GradingAccess access,
                                 ClassQuery classes,
                                 GroupQuery groups,
                                 RubricQuery rubrics,
                                 ProjectCommand projectCommand,
                                 GradingRepository repository,
                                 AssessmentProjectLock projectLock,
                                 AuditLogWriter audit,
                                 ServerTime clock) {
        this.access = access;
        this.classes = classes;
        this.groups = groups;
        this.rubrics = rubrics;
        this.projectCommand = projectCommand;
        this.repository = repository;
        this.projectLock = projectLock;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public FinalizationReceipt finalizeSheet(Long classId, Long actorId, Long projectId,
                                             Long assignmentId, Integer expectedProjectVersion,
                                             Integer expectedSheetVersion, String requestKey,
                                             String requestHash) {
        ClassState classState = classes.getClassState(classId);
        var ctx = access.requireActiveSupervisor(projectId);
        if (!classId.equals(ctx.project().classId()) || !actorId.equals(ctx.actor().userId())) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }

        // Thứ tự khóa toàn cục: (0) request lock → (2) projects → (6) grade_sheets.
        repository.lockRequest(actorId, GradingRepository.OP_FINALIZE_GRADE, requestKey);
        if (repository.findRecordedRequest(actorId, GradingRepository.OP_FINALIZE_GRADE, requestKey).isPresent()) {
            throw new GradingStartWriter.ConcurrentGradingRequest();
        }
        projectLock.lockProject(projectId);
        classState = classes.getClassState(classId);
        ctx = access.requireActiveSupervisor(projectId);
        if (!classId.equals(ctx.project().classId()) || !actorId.equals(ctx.actor().userId())) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        if (classState.status() != ClassStatus.ACTIVE || ctx.project().status() != ProjectStatus.GRADING) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        if (!ctx.assignment().assignmentId().equals(assignmentId)
                || !ctx.project().version().equals(expectedProjectVersion)) {
            throw new ContractException(ErrorCode.VERSION_CONFLICT);
        }

        var sheet = repository.lockSheetByProjectId(projectId)
                .orElseThrow(() -> new ContractException(ErrorCode.INVALID_STATE));
        if (sheet.status() != GradeSheetStatus.DRAFT) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        if (!sheet.gradingAssignmentId().equals(assignmentId)
                || !sheet.version().equals(expectedSheetVersion)) {
            throw new ContractException(ErrorCode.VERSION_CONFLICT);
        }

        List<StudentSummary> lockedMembers = groups.getLockedMembers(projectId);
        Rubric lockedRubric = GradingPolicy.validateLockedRubric(rubrics.getLockedRubric(classId));
        List<ItemRow> items = repository.findItemsBySheetId(sheet.id());

        GradingPolicy.requireValidFinalizationMatrix(
                lockedMembers,
                lockedRubric.criteria(),
                items.stream().map(ItemRow::toPolicyRecord).toList(),
                sheet.reviewRequired(),
                assignmentId);

        Map<Long, Criterion> criteriaById = lockedRubric.criteria().stream()
                .collect(Collectors.toMap(Criterion::criterionId, c -> c));
        // Chứng thực tính tổng điểm cho từng Sinh viên bằng BigDecimal HALF_UP đúng 1 lần sau khi cộng (§3.11).
        Map<Long, Map<Long, BigDecimal>> scoresByStudent = new HashMap<>();
        for (ItemRow item : items) {
            scoresByStudent.computeIfAbsent(item.studentId(), k -> new HashMap<>())
                    .put(item.criterionId(), item.score());
        }
        for (StudentSummary student : lockedMembers) {
            GradingPolicy.calculateWeightedTotal(
                    scoresByStudent.getOrDefault(student.studentId(), Map.of()),
                    lockedRubric.criteria());
        }

        Instant now = clock.now().truncatedTo(ChronoUnit.MICROS);
        int sequenceNo = repository.nextSequenceNo(sheet.id());
        // V012–V014: chèn grade_finalizations + grade_finalization_items trước khi cập nhật current_finalization_id.
        Long finalizationId = repository.insertFinalization(sheet.id(), sequenceNo, actorId, assignmentId, now);
        for (ItemRow item : items) {
            Criterion criterion = criteriaById.get(item.criterionId());
            repository.insertFinalizationItem(
                    finalizationId,
                    item.studentId(),
                    item.criterionId(),
                    item.score(),
                    criterion.weightPercent(),
                    item.enteredBy(),
                    now);
        }

        repository.markSheetFinalized(sheet.id(), finalizationId, now);
        Transition transition = projectCommand.recordGradeFinalization(
                new ProjectRef(projectId, expectedProjectVersion),
                assignmentId,
                new SheetRef(sheet.id(), expectedSheetVersion),
                finalizationId);

        if (!repository.recordDeduplication(
                actorId, GradingRepository.OP_FINALIZE_GRADE, requestKey, requestHash, finalizationId, now)) {
            throw new GradingStartWriter.ConcurrentGradingRequest();
        }

        audit.record(new AuditEvent(
                "FINALIZE_GRADE_SHEET",
                "GRADE_SHEET",
                sheet.id(),
                GradeSheetStatus.DRAFT.name(),
                GradeSheetStatus.FINALIZED.name(),
                null,
                "{\"projectId\":%d,\"finalizationId\":%d,\"sequenceNo\":%d,\"assignmentId\":%d,\"itemCount\":%d}"
                        .formatted(projectId, finalizationId, sequenceNo, assignmentId, items.size())));

        return new FinalizationReceipt(
                finalizationId,
                sheet.id(),
                projectId,
                sequenceNo,
                sheet.version() + 1,
                transition.version(),
                now,
                false);
    }
}
