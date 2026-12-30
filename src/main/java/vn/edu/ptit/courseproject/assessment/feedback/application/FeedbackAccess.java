package vn.edu.ptit.courseproject.assessment.feedback.application;

import java.util.Optional;
import org.jspecify.annotations.Nullable;
import vn.edu.ptit.courseproject.academic.contracts.dto.AccountSummary;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.contracts.query.AccountQuery;
import vn.edu.ptit.courseproject.registration.contracts.dto.Assignment;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectContext;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.GroupQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;

/**
 * Xác thực quyền theo đối tượng cho nhóm chức năng hướng dẫn và phản hồi (UC-035, UC-036, UC-048 · §3.3, §3.14).
 */
public class FeedbackAccess {

    public record SupervisorContext(AccountSummary actor, ProjectContext project,
                                    Assignment assignment, boolean historicalReadOnly) {
    }

    public record ReaderContext(AccountSummary actor, ProjectContext project,
                                @Nullable Assignment assignment, boolean student,
                                boolean historicalReadOnly) {
    }

    private final CurrentUser currentUser;
    private final AccountQuery accounts;
    private final ProjectQuery projects;
    private final GroupQuery groups;
    private final AssignmentQuery assignments;

    public FeedbackAccess(CurrentUser currentUser, AccountQuery accounts, ProjectQuery projects,
                          GroupQuery groups, AssignmentQuery assignments) {
        this.currentUser = currentUser;
        this.accounts = accounts;
        this.projects = projects;
        this.groups = groups;
        this.assignments = assignments;
    }

    public AccountSummary requireAccount() {
        AccountSummary account = accounts.getAccount(currentUser.requireUserId());
        if (!account.enabled()) {
            throw denied();
        }
        return account;
    }

    public SupervisorContext requireSupervisorForWrite(Long projectId) {
        AccountSummary actor = requireAccount();
        if (actor.userType() != UserType.LECTURER) {
            throw denied();
        }
        ProjectContext project = projects.getProject(projectId);
        Assignment active = assignments.getCurrentAssignment(projectId)
                .filter(row -> row.endedAt() == null
                        && row.lecturerId().equals(actor.userId())
                        && row.assignmentId().equals(project.currentAssignmentId()))
                .orElseThrow(FeedbackAccess::denied);
        return new SupervisorContext(actor, project, active, false);
    }

    public SupervisorContext requireSupervisorForDetail(Long projectId) {
        AccountSummary actor = requireAccount();
        if (actor.userType() != UserType.LECTURER) {
            throw denied();
        }
        ProjectContext project = projects.getProject(projectId);
        boolean closed = isClosed(project.status());
        Assignment assignment = currentOrFinalAssignment(project)
                .filter(row -> row.lecturerId().equals(actor.userId()))
                .orElseThrow(FeedbackAccess::denied);
        return new SupervisorContext(actor, project, assignment, closed);
    }

    public ReaderContext requireFeedbackReader(Long projectId) {
        AccountSummary actor = requireAccount();
        ProjectContext project = projects.getProject(projectId);
        boolean closed = isClosed(project.status());
        return switch (actor.userType()) {
            case STUDENT -> {
                if (!groups.isOfficialMember(projectId, actor.userId())) {
                    throw denied();
                }
                Assignment assignment = currentOrFinalAssignment(project).orElse(null);
                yield new ReaderContext(actor, project, assignment, true, closed);
            }
            case LECTURER -> {
                Assignment assignment = currentOrFinalAssignment(project)
                        .filter(row -> row.lecturerId().equals(actor.userId()))
                        .orElseThrow(FeedbackAccess::denied);
                yield new ReaderContext(actor, project, assignment, false, closed);
            }
            case ADMIN -> throw denied();
        };
    }

    public Optional<Assignment> currentOrFinalAssignment(ProjectContext project) {
        if (isClosed(project.status())) {
            return assignments.getFinalAssignment(project.projectId())
                    .filter(row -> row.endedAt() != null);
        }
        return assignments.getCurrentAssignment(project.projectId())
                .filter(row -> row.endedAt() == null);
    }

    private static boolean isClosed(ProjectStatus status) {
        return status == ProjectStatus.COMPLETED || status == ProjectStatus.NOT_COMPLETED;
    }

    private static ContractException denied() {
        return new ContractException(ErrorCode.ACCESS_DENIED);
    }
}
