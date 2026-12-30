package vn.edu.ptit.courseproject.assessment.submission.application;

import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import vn.edu.ptit.courseproject.academic.contracts.dto.*;
import vn.edu.ptit.courseproject.academic.contracts.query.*;
import vn.edu.ptit.courseproject.registration.contracts.dto.*;
import vn.edu.ptit.courseproject.registration.contracts.query.*;
import vn.edu.ptit.courseproject.shared.exception.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class SubmissionAccessTest {
    private final AccountQuery accounts = mock(AccountQuery.class);
    private final ProjectQuery projects = mock(ProjectQuery.class);
    private final GroupQuery groups = mock(GroupQuery.class);
    private final AssignmentQuery assignments = mock(AssignmentQuery.class);
    private final LecturerQuery lecturers = mock(LecturerQuery.class);
    private final SubmissionAccess access = new SubmissionAccess(
            () -> Optional.of(5L), accounts, projects, groups, assignments, lecturers);

    @Test
    void onlyOfficialStudentCanSubmitOrReadGroupVersions() {
        setup(UserType.STUDENT, ProjectStatus.IN_PROGRESS, true);
        assertDenied(() -> access.requireMember(1L));
        assertDenied(() -> access.requireReader(1L));
        when(groups.isOfficialMember(1L, 5L)).thenReturn(true);
        assertThat(access.requireReader(1L).projectId()).isEqualTo(1L);
        assertThat(access.requireMember(1L).projectId()).isEqualTo(1L);
        setup(UserType.STUDENT, ProjectStatus.IN_PROGRESS, false);
        assertDenied(() -> access.requireMember(1L));
    }

    @Test
    void finalAssignmentGrantsReadOnlyAndCoordinatorDoesNotGrantFileAccess() {
        setup(UserType.LECTURER, ProjectStatus.NOT_COMPLETED, true);
        when(lecturers.isCurrentCoordinator(2L, 5L)).thenReturn(true);
        assertDenied(() -> access.requireReader(1L));
        when(assignments.getFinalAssignment(1L)).thenReturn(Optional.of(
                new Assignment(7L, 5L, Instant.EPOCH, Instant.EPOCH.plusSeconds(1))));
        assertThat(access.requireReader(1L).projectId()).isEqualTo(1L);
        assertDenied(() -> access.requireMember(1L));
    }

    @Test
    void permissionsFollowReplacementRatherThanPreviousAssignment() {
        setup(UserType.LECTURER, ProjectStatus.IN_PROGRESS, true);
        when(assignments.getCurrentAssignment(1L)).thenReturn(Optional.of(
                new Assignment(10L, 5L, Instant.EPOCH, null)));
        assertThat(access.requireReader(1L).projectId()).isEqualTo(1L);
        when(assignments.getCurrentAssignment(1L)).thenReturn(Optional.of(
                new Assignment(11L, 6L, Instant.EPOCH.plusSeconds(1), null)));
        assertDenied(() -> access.requireReader(1L));
        setup(UserType.LECTURER, ProjectStatus.COMPLETED, true);
        when(assignments.getFinalAssignment(1L)).thenReturn(Optional.of(
                new Assignment(11L, 6L, Instant.EPOCH.plusSeconds(1), Instant.EPOCH.plusSeconds(2))));
        assertDenied(() -> access.requireReader(1L));
    }

    private void setup(UserType type, ProjectStatus status, boolean enabled) {
        when(accounts.getAccount(5L)).thenReturn(new AccountSummary(5L, "Actor", type, enabled));
        when(projects.getProject(1L)).thenReturn(new ProjectContext(1L, 2L, 3L, null, status, 0, null, null));
    }

    private static void assertDenied(Runnable action) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(ContractException.class,
                error -> assertThat(error.code()).isEqualTo(ErrorCode.ACCESS_DENIED));
    }
}
