package vn.edu.ptit.courseproject.assessment.publication.application;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.contracts.command.AuditLogWriter;
import vn.edu.ptit.courseproject.academic.contracts.dto.AuditEvent;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassState;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.AssessmentProjectLock;
import vn.edu.ptit.courseproject.assessment.publication.application.dto.ReturnReceipt;
import vn.edu.ptit.courseproject.assessment.publication.infrastructure.persistence.PublicationRepository;
import vn.edu.ptit.courseproject.registration.contracts.command.ProjectCommand;
import vn.edu.ptit.courseproject.registration.contracts.dto.Assignment;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectContext;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectRef;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.registration.contracts.dto.SheetRef;
import vn.edu.ptit.courseproject.registration.contracts.dto.Transition;
import vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

/**
 * Giao dịch trả lại bảng điểm trước công bố (UC-056 · §3.12 mục 4, §16.10, luồng 9).
 */
public class PublicationReturnWriter {

    public static final class ConcurrentPublicationRequest extends RuntimeException {
    }

    private final PublicationAccess access;
    private final ClassQuery classes;
    private final ProjectQuery projects;
    private final AssignmentQuery assignments;
    private final ProjectCommand projectCommand;
    private final PublicationRepository repository;
    private final AssessmentProjectLock projectLock;
    private final AuditLogWriter audit;
    private final ServerTime clock;

    public PublicationReturnWriter(PublicationAccess access,
                                   ClassQuery classes,
                                   ProjectQuery projects,
                                   AssignmentQuery assignments,
                                   ProjectCommand projectCommand,
                                   PublicationRepository repository,
                                   AssessmentProjectLock projectLock,
                                   AuditLogWriter audit,
                                   ServerTime clock) {
        this.access = access;
        this.classes = classes;
        this.projects = projects;
        this.assignments = assignments;
        this.projectCommand = projectCommand;
        this.repository = repository;
        this.projectLock = projectLock;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public ReturnReceipt execute(Long actorId,
                                 Long projectId,
                                 Long finalizationId,
                                 Integer expectedProjectVersion,
                                 Integer expectedSheetVersion,
                                 String normalizedReason,
                                 String requestKey,
                                 String requestHash) {
        var actor = access.requireAdmin();
        if (!actorId.equals(actor.userId())) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }

        ProjectContext project = projects.getProject(projectId);
        ClassState classState = classes.getClassState(project.classId());
        if (classState.status() != ClassStatus.ACTIVE) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }

        // Thứ tự khóa toàn cục: (0) request lock → (2) projects → (6) grade_sheets.
        repository.lockRequest(actorId, PublicationRepository.OP_RETURN_GRADE, requestKey);
        if (repository.findRecordedRequest(actorId, PublicationRepository.OP_RETURN_GRADE, requestKey).isPresent()) {
            throw new ConcurrentPublicationRequest();
        }
        projectLock.lockProject(projectId);
        var sheet = repository.lockSheetByProjectId(projectId)
                .orElseThrow(() -> new ContractException(ErrorCode.INVALID_STATE));

        // Đọc lại hồ sơ và trạng thái lớp sau khi lấy khóa để không dùng bản chụp trước khi chờ khóa (§16.10).
        project = projects.getProject(projectId);
        classState = classes.getClassState(project.classId());
        if (classState.status() != ClassStatus.ACTIVE) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }

        validateSheetForAction(sheet, project, finalizationId, expectedProjectVersion, expectedSheetVersion);

        var finalization = repository.findFinalizationById(finalizationId)
                .filter(row -> sheet.id().equals(row.gradeSheetId()))
                .orElseThrow(() -> new ContractException(ErrorCode.INVALID_STATE));
        if (repository.hasReturn(finalizationId)) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }

        Assignment activeAssignment = assignments.getCurrentAssignment(projectId)
                .filter(row -> row.endedAt() == null)
                .orElseThrow(() -> new ContractException(ErrorCode.VERSION_CONFLICT));
        if (!activeAssignment.assignmentId().equals(project.currentAssignmentId())
                || !activeAssignment.assignmentId().equals(sheet.gradingAssignmentId())) {
            throw new ContractException(ErrorCode.VERSION_CONFLICT);
        }

        Instant now = clock.now().truncatedTo(ChronoUnit.MICROS);
        repository.insertGradeReturn(finalizationId, actorId, now, normalizedReason);
        repository.markSheetReturnedToDraft(sheet.id(), now);

        Transition transition = projectCommand.recordGradeReturn(
                new ProjectRef(projectId, expectedProjectVersion),
                new SheetRef(sheet.id(), expectedSheetVersion),
                finalizationId,
                normalizedReason);

        if (!repository.recordDeduplication(
                actorId, PublicationRepository.OP_RETURN_GRADE, requestKey, requestHash, finalizationId, now)) {
            throw new ConcurrentPublicationRequest();
        }

        audit.record(new AuditEvent(
                "RETURN_GRADE_SHEET",
                "GRADE_SHEET",
                sheet.id(),
                GradeSheetStatus.FINALIZED.name(),
                GradeSheetStatus.DRAFT.name(),
                normalizedReason,
                "{\"projectId\":%d,\"finalizationId\":%d,\"sequenceNo\":%d,\"assignmentId\":%d}"
                        .formatted(projectId, finalizationId, finalization.sequenceNo(), activeAssignment.assignmentId())));

        return new ReturnReceipt(
                projectId,
                sheet.id(),
                finalizationId,
                finalization.sequenceNo(),
                sheet.version() + 1,
                transition.version(),
                normalizedReason,
                now,
                false);
    }

    static void validateSheetForAction(PublicationRepository.SheetRow sheet,
                                       ProjectContext project,
                                       Long finalizationId,
                                       Integer expectedProjectVersion,
                                       Integer expectedSheetVersion) {
        if (sheet.status() == GradeSheetStatus.PUBLISHED) {
            if (sheet.version().equals(expectedSheetVersion)) {
                // AT12.10: cấm trả lại hoặc công bố lại bảng đã công bố.
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
            // AT12.8: thua cuộc đua cạnh tranh với yêu cầu công bố trước đó.
            throw new ContractException(ErrorCode.VERSION_CONFLICT);
        }
        if (sheet.status() == GradeSheetStatus.DRAFT) {
            if (!sheet.version().equals(expectedSheetVersion)) {
                // AT12.8: thua cuộc đua cạnh tranh với yêu cầu trả lại trước đó.
                throw new ContractException(ErrorCode.VERSION_CONFLICT);
            }
            // AT12.6: cấm trả lại hoặc công bố bảng Nháp.
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        if (project.status() != ProjectStatus.GRADED) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        // AT12.9: phải khớp chính xác lần chốt hiện hành và cả hai phiên bản dự kiến.
        if (!finalizationId.equals(sheet.currentFinalizationId())
                || !sheet.version().equals(expectedSheetVersion)
                || !project.version().equals(expectedProjectVersion)) {
            throw new ContractException(ErrorCode.VERSION_CONFLICT);
        }
    }
}
