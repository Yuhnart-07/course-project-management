package vn.edu.ptit.courseproject.assessment.submission.application;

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

public class SubmissionAccess {
    private final CurrentUser user;
    private final AccountQuery accounts;
    private final ProjectQuery projects;
    private final GroupQuery groups;
    private final AssignmentQuery assignments;
    private final LecturerQuery lecturers;

    public SubmissionAccess(CurrentUser user, AccountQuery accounts, ProjectQuery projects, GroupQuery groups,
            AssignmentQuery assignments, LecturerQuery lecturers) {
        this.user = user;
        this.accounts = accounts;
        this.projects = projects;
        this.groups = groups;
        this.assignments = assignments;
        this.lecturers = lecturers;
    }

    public AccountSummary requireAccount() {
        var account = accounts.getAccount(user.requireUserId());
        if (!account.enabled()) {
            throw denied();
        }
        return account;
    }

    public ProjectContext requireMember(Long projectId) {
        var actor = requireAccount();
        if (actor.userType() != UserType.STUDENT || !groups.isOfficialMember(projectId, actor.userId())) {
            throw denied();
        }
        return projects.getProject(projectId);
    }

    public ProjectContext requireReader(Long projectId) {
        var actor = requireAccount();
        var project = projects.getProject(projectId);
        if (!canRead(actor, project)) {
            throw denied();
        }
        return project;
    }

    public ProjectContext requireSummaryReader(Long projectId) {
        var actor = requireAccount();
        var project = projects.getProject(projectId);
        if (!monitorsClass(actor, project.classId()) && !canRead(actor, project)) {
            throw denied();
        }
        return project;
    }

    public ProjectContext requireCoordinator(Long projectId) {
        var actor = requireAccount();
        var project = projects.getProject(projectId);
        if (actor.userType() != UserType.LECTURER || !lecturers.isCurrentCoordinator(project.classId(), actor.userId())) {
            throw denied();
        }
        return project;
    }

    public boolean monitorsClass(AccountSummary actor, Long classId) {
        return actor.userType() == UserType.ADMIN
                || (actor.userType() == UserType.LECTURER && lecturers.isCurrentCoordinator(classId, actor.userId()));
    }

    public Optional<Assignment> assignment(ProjectContext project) {
        if (project.status() == ProjectStatus.COMPLETED || project.status() == ProjectStatus.NOT_COMPLETED) {
            return assignments.getFinalAssignment(project.projectId()).filter(row -> row.endedAt() != null);
        }
        return assignments.getCurrentAssignment(project.projectId()).filter(row -> row.endedAt() == null);
    }

    private boolean canRead(AccountSummary actor, ProjectContext project) {
        return switch (actor.userType()) {
            case STUDENT -> groups.isOfficialMember(project.projectId(), actor.userId());
            case LECTURER -> assignment(project).filter(row -> row.lecturerId().equals(actor.userId())).isPresent();
            case ADMIN -> false;
        };
    }

    private static ContractException denied() {
        return new ContractException(ErrorCode.ACCESS_DENIED);
    }
}
