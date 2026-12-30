package vn.edu.ptit.courseproject.assessment.grading.application;

import java.util.Optional;
import vn.edu.ptit.courseproject.academic.contracts.dto.AccountSummary;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.contracts.query.AccountQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.LecturerQuery;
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
 * Xác thực quyền theo đối tượng cho nhóm chấm điểm và hợp đồng liên quan (§3.3, §3.9, §3.14).
 */
public class GradingAccess {

    public record SupervisorContext(
            AccountSummary actor,
            ProjectContext project,
            Assignment assignment,
            boolean historicalReadOnly) {
    }

    public record CoordinatorContext(
            AccountSummary actor,
            ProjectContext project) {
    }

    private final CurrentUser currentUser;
    private final AccountQuery accounts;
    private final LecturerQuery lecturers;
    private final ProjectQuery projects;
    private final GroupQuery groups;
    private final AssignmentQuery assignments;

    public GradingAccess(CurrentUser currentUser,
                         AccountQuery accounts,
                         LecturerQuery lecturers,
                         ProjectQuery projects,
                         GroupQuery groups,
                         AssignmentQuery assignments) {
        this.currentUser = currentUser;
        this.accounts = accounts;
        this.lecturers = lecturers;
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

    /** UC-039..041: chỉ GVHD có phân công hướng dẫn còn hiệu lực khớp currentAssignmentId. */
    public SupervisorContext requireActiveSupervisor(Long projectId) {
        AccountSummary actor = requireAccount();
        if (actor.userType() != UserType.LECTURER) {
            throw denied();
        }
        ProjectContext project = projects.getProject(projectId);
        Assignment active = assignments.getCurrentAssignment(projectId)
                .filter(row -> row.endedAt() == null
                        && row.lecturerId().equals(actor.userId())
                        && row.assignmentId().equals(project.currentAssignmentId()))
                .orElseThrow(GradingAccess::denied);
        return new SupervisorContext(actor, project, active, false);
    }

    /** UI09 GET: GVHD hiện hành hoặc GVHD cuối cùng của hồ sơ đã kết thúc; chặn PGV/GV phụ trách/SV/GVHD bị thay. */
    public SupervisorContext requireUi09Reader(Long projectId) {
        AccountSummary actor = requireAccount();
        if (actor.userType() != UserType.LECTURER) {
            throw denied();
        }
        ProjectContext project = projects.getProject(projectId);
        boolean closed = isClosed(project.status());
        Assignment assignment = currentOrFinalAssignment(project)
                .filter(row -> row.lecturerId().equals(actor.userId()))
                .orElseThrow(GradingAccess::denied);
        return new SupervisorContext(actor, project, assignment, closed);
    }

    /** GradingAssignmentCommand.transferGradingResponsibility: chỉ GV phụ trách lớp hiện hành. */
    public CoordinatorContext requireCoordinatorForTransfer(Long projectId) {
        AccountSummary actor = requireAccount();
        if (actor.userType() != UserType.LECTURER) {
            throw denied();
        }
        ProjectContext project = projects.getProject(projectId);
        if (!lecturers.isCurrentCoordinator(project.classId(), actor.userId())) {
            throw denied();
        }
        return new CoordinatorContext(actor, project);
    }

    /** GradingQuery.getGradingAssignmentContext: PGV hoặc GV phụ trách lớp hiện hành. */
    public CoordinatorContext requireAssignmentContextReader(Long projectId) {
        AccountSummary actor = requireAccount();
        ProjectContext project = projects.getProject(projectId);
        if (!monitorsClass(actor, project.classId())) {
            throw denied();
        }
        return new CoordinatorContext(actor, project);
    }

    /** GradingQuery.getGradingStatus: PGV, GV phụ trách lớp, GVHD hiện hành/cuối cùng hoặc SV chính thức. */
    public ProjectContext requireStatusReader(Long projectId) {
        AccountSummary actor = requireAccount();
        ProjectContext project = projects.getProject(projectId);
        if (monitorsClass(actor, project.classId())) {
            return project;
        }
        boolean allowed = switch (actor.userType()) {
            case STUDENT -> groups.isOfficialMember(projectId, actor.userId());
            case LECTURER -> currentOrFinalAssignment(project)
                    .filter(row -> row.lecturerId().equals(actor.userId()))
                    .isPresent();
            case ADMIN -> true;
        };
        if (!allowed) {
            throw denied();
        }
        return project;
    }

    public boolean monitorsClass(AccountSummary actor, Long classId) {
        return actor.userType() == UserType.ADMIN
                || (actor.userType() == UserType.LECTURER && lecturers.isCurrentCoordinator(classId, actor.userId()));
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
