package vn.edu.ptit.courseproject.assessment.grading.application;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.contracts.command.AuditLogWriter;
import vn.edu.ptit.courseproject.academic.contracts.dto.AuditEvent;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassState;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.assessment.contracts.command.GradingAssignmentCommand;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradingContext;
import vn.edu.ptit.courseproject.assessment.grading.domain.GradingPolicy;
import vn.edu.ptit.courseproject.assessment.grading.infrastructure.persistence.GradingRepository;
import vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

/**
 * Triển khai {@link GradingAssignmentCommand} phục vụ giao dịch thay GVHD đặc biệt của M2 (luồng 6 · AT06.3, AT06.7–9).
 */
public class GradingAssignmentService implements GradingAssignmentCommand {

    private final GradingAccess access;
    private final ClassQuery classes;
    private final AssignmentQuery assignments;
    private final GradingRepository repository;
    private final AuditLogWriter audit;
    private final ServerTime clock;

    public GradingAssignmentService(GradingAccess access,
                                    ClassQuery classes,
                                    AssignmentQuery assignments,
                                    GradingRepository repository,
                                    AuditLogWriter audit,
                                    ServerTime clock) {
        this.access = access;
        this.classes = classes;
        this.assignments = assignments;
        this.repository = repository;
        this.audit = audit;
        this.clock = clock;
    }

    @Override
    @Transactional
    public GradingContext transferGradingResponsibility(Long projectId,
                                                        Long previousAssignmentId,
                                                        Long newAssignmentId,
                                                        Integer expectedGradeSheetVersion,
                                                        String reason) {
        Long validProjectId = GradingPolicy.validatePositiveId(projectId);
        var ctx = access.requireCoordinatorForTransfer(validProjectId);
        Long validPrev = GradingPolicy.validatePositiveId(previousAssignmentId);
        Long validNew = GradingPolicy.validatePositiveId(newAssignmentId);
        Integer validVersion = GradingPolicy.validateNonNegativeVersion(expectedGradeSheetVersion);
        String normalizedReason = GradingPolicy.normalizeReason(reason);
        if (validPrev.equals(validNew)) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }

        ClassState classState = classes.getClassState(ctx.project().classId());
        if (classState.status() != ClassStatus.ACTIVE) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }

        var sheet = repository.lockSheetByProjectId(validProjectId)
                .orElseThrow(() -> new ContractException(ErrorCode.INVALID_STATE));
        if (sheet.status() != GradeSheetStatus.DRAFT) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        if (!sheet.version().equals(validVersion) || !sheet.gradingAssignmentId().equals(validPrev)) {
            throw new ContractException(ErrorCode.VERSION_CONFLICT);
        }

        assignments.getCurrentAssignment(validProjectId)
                .filter(row -> row.endedAt() == null && row.assignmentId().equals(validNew))
                .orElseThrow(() -> new ContractException(ErrorCode.VERSION_CONFLICT));

        Instant now = clock.now().truncatedTo(ChronoUnit.MICROS);
        repository.transferSheetResponsibility(sheet.id(), validNew, now);

        audit.record(new AuditEvent(
                "TRANSFER_GRADING_RESPONSIBILITY",
                "GRADE_SHEET",
                sheet.id(),
                GradeSheetStatus.DRAFT.name(),
                GradeSheetStatus.DRAFT.name(),
                normalizedReason,
                "{\"projectId\":%d,\"previousAssignmentId\":%d,\"newAssignmentId\":%d,\"version\":%d}"
                        .formatted(validProjectId, validPrev, validNew, sheet.version() + 1)));

        return new GradingContext(
                sheet.id(),
                sheet.version() + 1,
                validNew,
                sheet.finalSubmissionId(),
                GradeSheetStatus.DRAFT,
                true);
    }
}
