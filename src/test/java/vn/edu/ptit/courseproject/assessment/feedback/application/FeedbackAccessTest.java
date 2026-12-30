package vn.edu.ptit.courseproject.assessment.feedback.application;

import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FeedbackAccessTest {

    private static final Instant T0 = Instant.parse("2026-11-01T00:00:00Z");
    private static final Instant T1 = Instant.parse("2026-12-20T00:00:00Z");

    private FeedbackAccess accessAs(long userId, UserType type, boolean enabled,
                                    ProjectStatus status, Long assignmentId,
                                    Assignment current, Assignment finalAssign, boolean member) {
        var accounts = mock(AccountQuery.class);
        var projects = mock(ProjectQuery.class);
        var groups = mock(GroupQuery.class);
        var assignments = mock(AssignmentQuery.class);

        when(accounts.getAccount(userId)).thenReturn(new AccountSummary(userId, "User " + userId, type, enabled));
        when(projects.getProject(300L)).thenReturn(new ProjectContext(
                300L, 100L, 200L, 10L, status, 2,
                current == null ? null : assignmentId,
                current == null ? null : current.lecturerId()));
        when(assignments.getCurrentAssignment(300L)).thenReturn(Optional.ofNullable(current));
        when(assignments.getFinalAssignment(300L)).thenReturn(Optional.ofNullable(finalAssign));
        when(groups.isOfficialMember(300L, userId)).thenReturn(member);

        return new FeedbackAccess(() -> Optional.of(userId), accounts, projects, groups, assignments);
    }

    @Test
    void activeSupervisorCanWriteDetailAndReadFeedbacks() {
        var active = new Assignment(400L, 3L, T0, null);
        var access = accessAs(3L, UserType.LECTURER, true, ProjectStatus.IN_PROGRESS, 400L, active, null, false);

        assertThat(access.requireSupervisorForWrite(300L).historicalReadOnly()).isFalse();
        assertThat(access.requireSupervisorForDetail(300L).assignment().assignmentId()).isEqualTo(400L);
        assertThat(access.requireFeedbackReader(300L).student()).isFalse();
    }

    @Test
    void finalSupervisorOfCompletedAndNotCompletedProjectsIsReadOnly() {
        var ended = new Assignment(401L, 3L, T0, T1);
        for (ProjectStatus closed : new ProjectStatus[]{ProjectStatus.COMPLETED, ProjectStatus.NOT_COMPLETED}) {
            var access = accessAs(3L, UserType.LECTURER, true, closed, null, null, ended, false);

            assertThat(access.requireSupervisorForDetail(300L).historicalReadOnly()).isTrue();
            assertThat(access.requireFeedbackReader(300L).historicalReadOnly()).isTrue();
            assertThatThrownBy(() -> access.requireSupervisorForWrite(300L))
                    .isInstanceOf(ContractException.class)
                    .extracting(e -> ((ContractException) e).code())
                    .isEqualTo(ErrorCode.ACCESS_DENIED);
        }
    }

    @Test
    void replacedSupervisorAdminCoordinatorNonMemberAndLockedAccountAreDenied() {
        var newAdvisor = new Assignment(402L, 4L, T0, null);
        var replaced = accessAs(3L, UserType.LECTURER, true, ProjectStatus.IN_PROGRESS, 402L, newAdvisor, null, false);
        assertDenied(() -> replaced.requireSupervisorForWrite(300L));
        assertDenied(() -> replaced.requireSupervisorForDetail(300L));
        assertDenied(() -> replaced.requireFeedbackReader(300L));

        var admin = accessAs(1L, UserType.ADMIN, true, ProjectStatus.IN_PROGRESS, 402L, newAdvisor, null, false);
        assertDenied(() -> admin.requireSupervisorForWrite(300L));
        assertDenied(() -> admin.requireSupervisorForDetail(300L));
        assertDenied(() -> admin.requireFeedbackReader(300L));

        var locked = accessAs(4L, UserType.LECTURER, false, ProjectStatus.IN_PROGRESS, 402L, newAdvisor, null, false);
        assertDenied(() -> locked.requireSupervisorForWrite(300L));
        assertDenied(() -> locked.requireSupervisorForDetail(300L));
        assertDenied(() -> locked.requireFeedbackReader(300L));

        var ended = new Assignment(402L, 4L, T0, T1);
        var replacedOnClosed = accessAs(3L, UserType.LECTURER, true, ProjectStatus.COMPLETED, null, null, ended, false);
        assertDenied(() -> replacedOnClosed.requireSupervisorForDetail(300L));
        assertDenied(() -> replacedOnClosed.requireFeedbackReader(300L));

        var outsideStudent = accessAs(7L, UserType.STUDENT, true, ProjectStatus.IN_PROGRESS, 402L, newAdvisor, null, false);
        assertDenied(() -> outsideStudent.requireFeedbackReader(300L));
        assertDenied(() -> outsideStudent.requireSupervisorForDetail(300L));
        assertDenied(() -> outsideStudent.requireSupervisorForWrite(300L));
    }

    @Test
    void officialMemberCanReadFeedbacksButCannotWriteOrOpenSupervisionDetail() {
        var active = new Assignment(400L, 3L, T0, null);
        var student = accessAs(5L, UserType.STUDENT, true, ProjectStatus.IN_PROGRESS, 400L, active, null, true);

        var reader = student.requireFeedbackReader(300L);
        assertThat(reader.student()).isTrue();
        assertThat(reader.assignment().lecturerId()).isEqualTo(3L);
        assertDenied(() -> student.requireSupervisorForDetail(300L));
        assertDenied(() -> student.requireSupervisorForWrite(300L));
    }

    @Test
    void dualRoleLecturerWhoLostSupervisorAssignmentIsDeniedEvenWhenActiveAccount() {
        var currentOther = new Assignment(405L, 9L, T0, null);
        var coordOnly = accessAs(2L, UserType.LECTURER, true, ProjectStatus.IN_PROGRESS, 405L, currentOther, null, false);
        assertDenied(() -> coordOnly.requireSupervisorForWrite(300L));
        assertDenied(() -> coordOnly.requireSupervisorForDetail(300L));
        assertDenied(() -> coordOnly.requireFeedbackReader(300L));
    }

    @Test
    void mismatchesBetweenCurrentAssignmentAndProjectContextAreDeniedForWrite() {
        var accounts = mock(AccountQuery.class);
        var projects = mock(ProjectQuery.class);
        var groups = mock(GroupQuery.class);
        var assignments = mock(AssignmentQuery.class);

        when(accounts.getAccount(3L)).thenReturn(new AccountSummary(3L, "GV", UserType.LECTURER, true));
        when(projects.getProject(300L)).thenReturn(new ProjectContext(
                300L, 100L, 200L, 10L, ProjectStatus.IN_PROGRESS, 2, 999L, 3L));
        when(assignments.getCurrentAssignment(300L)).thenReturn(Optional.of(new Assignment(400L, 3L, T0, null)));

        var access = new FeedbackAccess(() -> Optional.of(3L), accounts, projects, groups, assignments);
        assertDenied(() -> access.requireSupervisorForWrite(300L));
    }

    private static void assertDenied(Runnable call) {
        assertThatThrownBy(call::run)
                .isInstanceOf(ContractException.class)
                .extracting(e -> ((ContractException) e).code())
                .isEqualTo(ErrorCode.ACCESS_DENIED);
    }
}
