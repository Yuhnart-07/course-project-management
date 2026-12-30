package vn.edu.ptit.courseproject.assessment.publication.application;

import java.util.List;
import org.jspecify.annotations.Nullable;
import vn.edu.ptit.courseproject.academic.contracts.dto.AccountSummary;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.contracts.query.AccountQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.LecturerQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.GroupQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;

/**
 * Xác thực quyền theo đối tượng và vai trò cho nhóm kiểm tra, trả lại, công bố và {@code PublishedResultQuery}
 * (§3.3, §3.12, §3.14 · quyết định P2, P4).
 */
public class PublicationAccess {

    public record ClassQueryContext(
            AccountSummary actor,
            boolean monitorsClass,
            List<PublicationProjectScope.ProjectEntry> visibleProjects) {
    }

    private final CurrentUser currentUser;
    private final AccountQuery accounts;
    private final ClassQuery classes;
    private final LecturerQuery lecturers;
    private final GroupQuery groups;

    public PublicationAccess(CurrentUser currentUser,
                             AccountQuery accounts,
                             ClassQuery classes,
                             LecturerQuery lecturers,
                             GroupQuery groups) {
        this.currentUser = currentUser;
        this.accounts = accounts;
        this.classes = classes;
        this.lecturers = lecturers;
        this.groups = groups;
    }

    public AccountSummary requireAccount() {
        AccountSummary account = accounts.getAccount(currentUser.requireUserId());
        if (!account.enabled()) {
            throw denied();
        }
        return account;
    }

    /** UC-055, UC-056, UC-038 và /publications: chỉ Phòng Giáo vụ (ADMIN). */
    public AccountSummary requireAdmin() {
        AccountSummary account = requireAccount();
        if (account.userType() != UserType.ADMIN) {
            throw denied();
        }
        return account;
    }

    /** PublishedResultQuery.getPersonalResult: chỉ Sinh viên là thành viên chính thức của đồ án. */
    public AccountSummary requireStudentPersonalReader(Long projectId) {
        AccountSummary account = requireAccount();
        if (account.userType() != UserType.STUDENT) {
            throw denied();
        }
        if (!groups.isOfficialMember(projectId, account.userId())) {
            throw denied();
        }
        return account;
    }

    /**
     * PublishedResultQuery.searchPublishedResults & getPublishedResultSummary:
     * ADMIN, GV phụ trách lớp hiện hành, hoặc GVHD hiện hành/cuối cùng trong phạm vi lớp.
     */
    public ClassQueryContext requireClassPublishedReader(Long classId, @Nullable PublicationProjectScope scope) {
        AccountSummary actor = requireAccount();
        if (actor.userType() == UserType.STUDENT) {
            throw denied();
        }
        classes.getClassInfo(classId);
        if (scope == null) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        boolean monitors = monitorsClass(actor, classId);
        List<PublicationProjectScope.ProjectEntry> visible = scope.visibleProjectsInClass(classId, actor);
        if (!monitors && visible.isEmpty()) {
            throw denied();
        }
        return new ClassQueryContext(actor, monitors, visible);
    }

    /**
     * PublishedResultQuery.getPublishedResultsForExport:
     * CHỈ GV phụ trách lớp hiện hành và GVHD (hiện hành hoặc cuối cùng của COMPLETED).
     * Chặn tuyệt đối ADMIN và STUDENT theo bảng quyền §3.3 (AT15, AT21.1).
     */
    public ClassQueryContext requireClassExportReader(Long classId, @Nullable PublicationProjectScope scope) {
        AccountSummary actor = requireAccount();
        if (actor.userType() != UserType.LECTURER) {
            throw denied();
        }
        classes.getClassInfo(classId);
        if (scope == null) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        boolean isCoordinator = lecturers.isCurrentCoordinator(classId, actor.userId());
        List<PublicationProjectScope.ProjectEntry> visible = scope.visibleProjectsInClass(classId, actor);
        if (!isCoordinator && visible.isEmpty()) {
            throw denied();
        }
        return new ClassQueryContext(actor, isCoordinator, visible);
    }

    public boolean monitorsClass(AccountSummary actor, Long classId) {
        return actor.userType() == UserType.ADMIN
                || (actor.userType() == UserType.LECTURER && lecturers.isCurrentCoordinator(classId, actor.userId()));
    }

    private static ContractException denied() {
        return new ContractException(ErrorCode.ACCESS_DENIED);
    }
}
