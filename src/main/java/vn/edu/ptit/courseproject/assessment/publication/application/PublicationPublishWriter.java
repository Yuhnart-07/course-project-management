package vn.edu.ptit.courseproject.assessment.publication.application;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.contracts.command.AuditLogWriter;
import vn.edu.ptit.courseproject.academic.contracts.dto.AuditEvent;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassState;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.academic.contracts.dto.Rubric;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.RubricQuery;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus;
import vn.edu.ptit.courseproject.assessment.milestone.domain.MilestoneEntity;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.AssessmentProjectLock;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.JpaMilestoneRepository;
import vn.edu.ptit.courseproject.assessment.publication.application.PublicationReturnWriter.ConcurrentPublicationRequest;
import vn.edu.ptit.courseproject.assessment.publication.application.dto.PublicationReceipt;
import vn.edu.ptit.courseproject.assessment.publication.domain.PublicationPolicy;
import vn.edu.ptit.courseproject.assessment.publication.domain.PublicationPolicy.IntegrityReport;
import vn.edu.ptit.courseproject.assessment.publication.domain.PublicationPolicy.LockedSubmissionSnapshot;
import vn.edu.ptit.courseproject.assessment.publication.domain.PublicationPolicy.SnapshotItem;
import vn.edu.ptit.courseproject.assessment.publication.infrastructure.persistence.PublicationRepository;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.persistence.SubmissionReadDao;
import vn.edu.ptit.courseproject.registration.contracts.command.ProjectCommand;
import vn.edu.ptit.courseproject.registration.contracts.dto.Assignment;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectContext;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectRef;
import vn.edu.ptit.courseproject.registration.contracts.dto.SheetRef;
import vn.edu.ptit.courseproject.registration.contracts.dto.StudentSummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.Transition;
import vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.GroupQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

/**
 * Giao dịch công bố toàn bộ bảng điểm đồ án (UC-038 · §3.12 mục 5, §3.14, §16.10, luồng 9).
 */
public class PublicationPublishWriter {

    private final PublicationAccess access;
    private final ClassQuery classes;
    private final ProjectQuery projects;
    private final GroupQuery groups;
    private final AssignmentQuery assignments;
    private final RubricQuery rubrics;
    private final JpaMilestoneRepository milestoneRepo;
    private final SubmissionReadDao submissionReadDao;
    private final ProjectCommand projectCommand;
    private final PublicationRepository repository;
    private final AssessmentProjectLock projectLock;
    private final AuditLogWriter audit;
    private final ServerTime clock;

    public PublicationPublishWriter(PublicationAccess access,
                                    ClassQuery classes,
                                    ProjectQuery projects,
                                    GroupQuery groups,
                                    AssignmentQuery assignments,
                                    RubricQuery rubrics,
                                    JpaMilestoneRepository milestoneRepo,
                                    SubmissionReadDao submissionReadDao,
                                    ProjectCommand projectCommand,
                                    PublicationRepository repository,
                                    AssessmentProjectLock projectLock,
                                    AuditLogWriter audit,
                                    ServerTime clock) {
        this.access = access;
        this.classes = classes;
        this.projects = projects;
        this.groups = groups;
        this.assignments = assignments;
        this.rubrics = rubrics;
        this.milestoneRepo = milestoneRepo;
        this.submissionReadDao = submissionReadDao;
        this.projectCommand = projectCommand;
        this.repository = repository;
        this.projectLock = projectLock;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public PublicationReceipt execute(Long actorId,
                                      Long projectId,
                                      Long finalizationId,
                                      Long expectedAssignmentId,
                                      Integer expectedProjectVersion,
                                      Integer expectedSheetVersion,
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
        repository.lockRequest(actorId, PublicationRepository.OP_PUBLISH_GRADE, requestKey);
        if (repository.findRecordedRequest(actorId, PublicationRepository.OP_PUBLISH_GRADE, requestKey).isPresent()) {
            throw new ConcurrentPublicationRequest();
        }
        projectLock.lockProject(projectId);
        var sheet = repository.lockSheetByProjectId(projectId)
                .orElseThrow(() -> new ContractException(ErrorCode.INVALID_STATE));

        // Đọc lại hồ sơ và trạng thái lớp sau khi lấy khóa để không dùng bản chụp trước khi chờ khóa (§16.10).
        ProjectContext freshProject = projects.getProject(projectId);
        ClassState freshClassState = classes.getClassState(freshProject.classId());
        if (freshClassState.status() != ClassStatus.ACTIVE) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }

        PublicationReturnWriter.validateSheetForAction(
                sheet, freshProject, finalizationId, expectedProjectVersion, expectedSheetVersion);

        var finalization = repository.findFinalizationById(finalizationId)
                .filter(row -> sheet.id().equals(row.gradeSheetId()))
                .orElseThrow(() -> new ContractException(ErrorCode.INVALID_STATE));
        boolean hasReturn = repository.hasReturn(finalizationId);
        if (hasReturn) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }

        Assignment activeAssignment = assignments.getCurrentAssignment(projectId)
                .filter(row -> row.endedAt() == null)
                .orElseThrow(() -> new ContractException(ErrorCode.VERSION_CONFLICT));
        if (!activeAssignment.assignmentId().equals(expectedAssignmentId)
                || !activeAssignment.assignmentId().equals(freshProject.currentAssignmentId())
                || !activeAssignment.assignmentId().equals(sheet.gradingAssignmentId())
                || !activeAssignment.assignmentId().equals(finalization.assignmentId())) {
            throw new ContractException(ErrorCode.VERSION_CONFLICT);
        }

        List<StudentSummary> lockedMembers = groups.getLockedMembers(projectId);
        Rubric lockedRubric = rubrics.getLockedRubric(freshProject.classId());
        List<SnapshotItem> snapshotItems = repository.findFinalizationItemsByFinalizationIds(List.of(finalizationId))
                .stream()
                .map(row -> new SnapshotItem(row.studentId(), row.criterionId(), row.score(), row.weightPercent(), row.enteredBy()))
                .toList();

        LockedSubmissionSnapshot lockedSubmission = submissionReadDao
                .version(freshProject.classId(), projectId, sheet.finalSubmissionId())
                .flatMap(sub -> milestoneRepo.findByIdAndClassId(sub.receipt().milestoneId(), freshProject.classId())
                        .map(MilestoneEntity::getType)
                        .map(type -> new LockedSubmissionSnapshot(
                                sub.receipt().submissionId(),
                                sub.receipt().projectId(),
                                sub.receipt().milestoneId(),
                                type,
                                sub.receipt().submittedAt(),
                                sub.receipt().late())))
                .orElse(null);

        IntegrityReport integrity = PublicationPolicy.verifyFinalizationIntegrity(
                freshClassState.status(),
                freshProject.status(),
                sheet.status(),
                activeAssignment.assignmentId(),
                sheet.gradingAssignmentId(),
                finalization.assignmentId(),
                sheet.currentFinalizationId(),
                finalization.id(),
                finalization.gradeSheetId(),
                sheet.id(),
                hasReturn,
                lockedMembers,
                lockedRubric,
                snapshotItems,
                lockedSubmission,
                projectId,
                sheet.finalEffectiveClosesAt(),
                sheet.gradingStartedAt());
        if (!integrity.passed()) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }

        Instant now = clock.now().truncatedTo(ChronoUnit.MICROS);
        repository.markSheetPublished(sheet.id(), finalizationId, actorId, now);

        Transition transition = projectCommand.completeAfterPublication(
                new ProjectRef(projectId, expectedProjectVersion),
                new SheetRef(sheet.id(), expectedSheetVersion),
                finalizationId,
                expectedAssignmentId);

        if (!repository.recordDeduplication(
                actorId, PublicationRepository.OP_PUBLISH_GRADE, requestKey, requestHash, finalizationId, now)) {
            throw new ConcurrentPublicationRequest();
        }

        audit.record(new AuditEvent(
                "PUBLISH_GRADE_SHEET",
                "GRADE_SHEET",
                sheet.id(),
                GradeSheetStatus.FINALIZED.name(),
                GradeSheetStatus.PUBLISHED.name(),
                null,
                "{\"projectId\":%d,\"finalizationId\":%d,\"sequenceNo\":%d,\"endedAssignmentId\":%d,\"studentCount\":%d}"
                        .formatted(projectId, finalizationId, finalization.sequenceNo(),
                                expectedAssignmentId, lockedMembers.size())));

        return new PublicationReceipt(
                projectId,
                sheet.id(),
                finalizationId,
                finalization.sequenceNo(),
                sheet.version() + 1,
                transition.version(),
                expectedAssignmentId,
                lockedMembers.size(),
                now,
                false);
    }
}
