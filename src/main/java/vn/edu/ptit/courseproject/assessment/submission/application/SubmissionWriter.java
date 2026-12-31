package vn.edu.ptit.courseproject.assessment.submission.application;

import java.time.temporal.ChronoUnit;
import java.util.Objects;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.contracts.command.AuditLogWriter;
import vn.edu.ptit.courseproject.academic.contracts.dto.AuditEvent;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.AssessmentProjectLock;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.JpaMilestoneRepository;
import vn.edu.ptit.courseproject.assessment.submission.application.dto.SubmissionInput;
import vn.edu.ptit.courseproject.assessment.submission.application.dto.SubmissionReceipt;
import vn.edu.ptit.courseproject.assessment.submission.domain.SubmissionPolicy;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.persistence.SubmissionRepository;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.storage.LocalSubmissionStorage.StagedFile;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.storage.SubmissionPublication;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.storage.SubmissionPublication.Request;
import vn.edu.ptit.courseproject.registration.contracts.command.ProjectCommand;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectRef;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery;
import vn.edu.ptit.courseproject.shared.exception.*;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

public class SubmissionWriter {
    private final SubmissionAccess access;
    private final ClassQuery classes;
    private final AssignmentQuery assignments;
    private final JpaMilestoneRepository milestoneRows;
    private final MilestoneQuery schedules;
    private final SubmissionRepository repository;
    private final AssessmentProjectLock projectLock;
    private final ObjectProvider<SubmissionPublication> publications;
    private final ObjectProvider<ProjectCommand> projectCommands;
    private final AuditLogWriter audit;
    private final ServerTime clock;

    public SubmissionWriter(SubmissionAccess access, ClassQuery classes, AssignmentQuery assignments,
            JpaMilestoneRepository milestoneRows, MilestoneQuery schedules, SubmissionRepository repository,
            AssessmentProjectLock projectLock, ObjectProvider<SubmissionPublication> publications,
            ObjectProvider<ProjectCommand> projectCommands, AuditLogWriter audit, ServerTime clock) {
        this.access = access;
        this.classes = classes;
        this.assignments = assignments;
        this.milestoneRows = milestoneRows;
        this.schedules = schedules;
        this.repository = repository;
        this.projectLock = projectLock;
        this.publications = publications;
        this.projectCommands = projectCommands;
        this.audit = audit;
        this.clock = clock;
    }

    public boolean isAvailable() {
        return projectCommands.getIfAvailable() != null;
    }

    @Transactional
    public SubmissionReceipt write(SubmissionInput input, Long classId, Request request, StagedFile staged) {
        var projects = projectCommands.getObject();
        var publication = publications.getObject();
        var state = classes.getClassState(classId);
        var initialProject = access.requireMember(input.projectId());
        if (!classId.equals(initialProject.classId()) || !Objects.equals(request.actor(), access.requireAccount().userId())) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }

        // Thứ tự khóa toàn cục: (0) request lock → (2) projects → (4) milestones → (5) submissions.
        repository.lockRequest(request);
        if (repository.request(request.actor(), request.operation(), request.idempotencyKey()).isPresent()) {
            throw new ConcurrentRequest();
        }
        publication.requireResolved(request);
        projectLock.lockProject(input.projectId());
        state = classes.getClassState(classId);
        var project = access.requireMember(input.projectId());
        if (!classId.equals(project.classId())) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        var assignment = assignments.getCurrentAssignment(project.projectId());
        var milestone = milestoneRows.lockByClassIdOrderById(classId).stream()
                .filter(row -> row.getId().equals(input.milestoneId())).findFirst()
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));

        int current = repository.lockLatestVersion(project.projectId(), milestone.getId());
        var schedule = schedules.getEffectiveSchedule(project.projectId(), milestone.getId());
        if (!Objects.equals(project.currentAssignmentId(), input.expectedAssignmentId())
                || !project.version().equals(input.projectVersion()) || current != input.milestoneVersion()
                || milestone.getType() != input.milestoneType()) {
            throw new ContractException(ErrorCode.VERSION_CONFLICT);
        }
        if (assignment.filter(row -> row.endedAt() == null
                && row.assignmentId().equals(project.currentAssignmentId())).isEmpty()) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        var now = clock.now().truncatedTo(ChronoUnit.MICROS);
        boolean late = SubmissionPolicy.classify(state.status(), project.status(), schedule, now);
        var file = publication.promote(staged, request);
        int next = current + 1;
        Long id = repository.insert(input, next, schedule, file, request.actor(), now, late)
                .orElseThrow(ConcurrentRequest::new);

        ProjectStatus result = project.status();
        if (milestone.getType() == MilestoneType.FINAL) {
            var transition = projects.recordFinalSubmission(new ProjectRef(project.projectId(), input.projectVersion()), id);
            if (!project.projectId().equals(transition.projectId()) || transition.fromStatus() != project.status()
                    || transition.toStatus() != ProjectStatus.FINAL_SUBMITTED) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
            result = transition.toStatus();
        }
        if (!repository.record(request, id, now)) {
            throw new ConcurrentRequest();
        }
        audit.record(new AuditEvent("SUBMIT", "SUBMISSION", id, project.status().name(), result.name(), null,
                "{\"projectId\":%d,\"milestoneId\":%d,\"version\":%d,\"late\":%s}"
                        .formatted(project.projectId(), milestone.getId(), next, late)));
        return new SubmissionReceipt(project.projectId(), milestone.getId(), id, next, now, late);
    }

    static final class ConcurrentRequest extends RuntimeException {}
}
