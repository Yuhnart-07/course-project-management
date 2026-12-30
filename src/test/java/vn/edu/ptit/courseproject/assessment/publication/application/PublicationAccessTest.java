package vn.edu.ptit.courseproject.assessment.publication.application;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import vn.edu.ptit.courseproject.academic.contracts.dto.AccountSummary;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassInfo;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.contracts.query.AccountQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.LecturerQuery;
import vn.edu.ptit.courseproject.assessment.publication.application.PublicationProjectScope.ProjectEntry;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.registration.contracts.query.GroupQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PublicationAccessTest {

    @Test
    void enforcesRoleMatrixAcrossAdminCoordinatorSupervisorAndStudent() {
        AccountQuery accounts = mock(AccountQuery.class);
        ClassQuery classes = mock(ClassQuery.class);
        LecturerQuery lecturers = mock(LecturerQuery.class);
        GroupQuery groups = mock(GroupQuery.class);

        when(accounts.getAccount(1L)).thenReturn(new AccountSummary(1L, "PGV", UserType.ADMIN, true));
        when(accounts.getAccount(2L)).thenReturn(new AccountSummary(2L, "GVPT", UserType.LECTURER, true));
        when(accounts.getAccount(3L)).thenReturn(new AccountSummary(3L, "GVHD cuối", UserType.LECTURER, true));
        when(accounts.getAccount(4L)).thenReturn(new AccountSummary(4L, "GVHD bị thay", UserType.LECTURER, true));
        when(accounts.getAccount(5L)).thenReturn(new AccountSummary(5L, "SV nhóm", UserType.STUDENT, true));
        when(accounts.getAccount(6L)).thenReturn(new AccountSummary(6L, "SV ngoài", UserType.STUDENT, true));
        when(accounts.getAccount(7L)).thenReturn(new AccountSummary(7L, "PGV khóa", UserType.ADMIN, false));

        when(classes.getClassInfo(100L)).thenReturn(new ClassInfo(100L, "L05", 1L, 1L, ClassStatus.ACTIVE));
        when(lecturers.isCurrentCoordinator(100L, 2L)).thenReturn(true);
        when(lecturers.isCurrentCoordinator(100L, 3L)).thenReturn(false);
        when(lecturers.isCurrentCoordinator(100L, 4L)).thenReturn(false);
        when(groups.isOfficialMember(300L, 5L)).thenReturn(true);
        when(groups.isOfficialMember(300L, 6L)).thenReturn(false);

        PublicationProjectScope scope = (classId, actor) -> actor.userId() == 3L
                ? List.of(new ProjectEntry(300L, classId, ProjectStatus.COMPLETED, 400L))
                : List.of();

        // 1. ADMIN allowed for requireAdmin and search/summary, DENIED for export (§3.3) and personal result
        PublicationAccess admin = new PublicationAccess(() -> Optional.of(1L), accounts, classes, lecturers, groups);
        assertThat(admin.requireAdmin().userId()).isEqualTo(1L);
        assertThat(admin.requireClassPublishedReader(100L, scope).monitorsClass()).isTrue();
        denied(() -> admin.requireClassExportReader(100L, scope));
        denied(() -> admin.requireStudentPersonalReader(300L));

        // 2. Locked ADMIN denied everywhere
        PublicationAccess lockedAdmin = new PublicationAccess(() -> Optional.of(7L), accounts, classes, lecturers, groups);
        denied(lockedAdmin::requireAdmin);
        denied(() -> lockedAdmin.requireClassPublishedReader(100L, scope));

        // 3. Coordinator DENIED for admin actions (AT12.1), allowed for search & export
        PublicationAccess coord = new PublicationAccess(() -> Optional.of(2L), accounts, classes, lecturers, groups);
        denied(coord::requireAdmin);
        assertThat(coord.requireClassPublishedReader(100L, scope).monitorsClass()).isTrue();
        assertThat(coord.requireClassExportReader(100L, scope).monitorsClass()).isTrue();

        // 4. Final supervisor allowed for search & export of scoped completed project (AT21.1), denied admin
        PublicationAccess finalSup = new PublicationAccess(() -> Optional.of(3L), accounts, classes, lecturers, groups);
        denied(finalSup::requireAdmin);
        assertThat(finalSup.requireClassPublishedReader(100L, scope).visibleProjects()).hasSize(1);
        assertThat(finalSup.requireClassExportReader(100L, scope).visibleProjects()).hasSize(1);

        // 5. Replaced supervisor denied everywhere
        PublicationAccess oldSup = new PublicationAccess(() -> Optional.of(4L), accounts, classes, lecturers, groups);
        denied(oldSup::requireAdmin);
        denied(() -> oldSup.requireClassPublishedReader(100L, scope));
        denied(() -> oldSup.requireClassExportReader(100L, scope));

        // 6. Group member allowed only for getPersonalResult, denied class search/export/admin
        PublicationAccess member = new PublicationAccess(() -> Optional.of(5L), accounts, classes, lecturers, groups);
        assertThat(member.requireStudentPersonalReader(300L).userId()).isEqualTo(5L);
        denied(member::requireAdmin);
        denied(() -> member.requireClassPublishedReader(100L, scope));
        denied(() -> member.requireClassExportReader(100L, scope));

        // 7. Outsider student denied personal result
        PublicationAccess outsider = new PublicationAccess(() -> Optional.of(6L), accounts, classes, lecturers, groups);
        denied(() -> outsider.requireStudentPersonalReader(300L));
    }

    private static void denied(Runnable call) {
        assertThatThrownBy(call::run)
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.ACCESS_DENIED));
    }
}
