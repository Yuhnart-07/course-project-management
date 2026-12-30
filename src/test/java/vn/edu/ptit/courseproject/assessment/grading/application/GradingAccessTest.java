package vn.edu.ptit.courseproject.assessment.grading.application;

import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GradingAccessTest {

    private static final long CLASS_ID = 1L;
    private static final long PROJECT_ID = 10L;
    private static final long ADMIN_ID = 100L;
    private static final long COORD_ID = 200L;
    private static final long ADVISOR_ID = 300L;
    private static final long FORMER_ID = 301L;
    private static final long SV_ID = 400L;
    private static final long OUTSIDER_ID = 401L;
    private static final long DISABLED_ID = 500L;

    private AtomicReference<Long> actor;
    private AccountQuery accounts;
    private LecturerQuery lecturers;
    private ProjectQuery projects;
    private GroupQuery groups;
    private AssignmentQuery assignments;
    private GradingAccess access;

    @BeforeEach
    void setUp() {
        actor = new AtomicReference<>();
        accounts = mock(AccountQuery.class);
        lecturers = mock(LecturerQuery.class);
        projects = mock(ProjectQuery.class);
        groups = mock(GroupQuery.class);
        assignments = mock(AssignmentQuery.class);
        access = new GradingAccess(() -> Optional.ofNullable(actor.get()),
                accounts, lecturers, projects, groups, assignments);

        when(accounts.getAccount(ADMIN_ID)).thenReturn(new AccountSummary(ADMIN_ID, "PGV", UserType.ADMIN, true));
        when(accounts.getAccount(COORD_ID)).thenReturn(new AccountSummary(COORD_ID, "GV Phụ trách", UserType.LECTURER, true));
        when(accounts.getAccount(ADVISOR_ID)).thenReturn(new AccountSummary(ADVISOR_ID, "GVHD", UserType.LECTURER, true));
        when(accounts.getAccount(FORMER_ID)).thenReturn(new AccountSummary(FORMER_ID, "GV Cũ", UserType.LECTURER, true));
        when(accounts.getAccount(SV_ID)).thenReturn(new AccountSummary(SV_ID, "SV", UserType.STUDENT, true));
        when(accounts.getAccount(OUTSIDER_ID)).thenReturn(new AccountSummary(OUTSIDER_ID, "SV Ngoài", UserType.STUDENT, true));
        when(accounts.getAccount(DISABLED_ID)).thenReturn(new AccountSummary(DISABLED_ID, "Bị khóa", UserType.LECTURER, false));

        when(lecturers.isCurrentCoordinator(CLASS_ID, COORD_ID)).thenReturn(true);
        when(lecturers.isCurrentCoordinator(CLASS_ID, ADVISOR_ID)).thenReturn(false);
        when(groups.isOfficialMember(PROJECT_ID, SV_ID)).thenReturn(true);
        when(groups.isOfficialMember(PROJECT_ID, OUTSIDER_ID)).thenReturn(false);

        activeProject(ProjectStatus.GRADING);
    }

    private void activeProject(ProjectStatus status) {
        when(projects.getProject(PROJECT_ID)).thenReturn(
                new ProjectContext(PROJECT_ID, CLASS_ID, 20L, 30L, status, 2, 900L, ADVISOR_ID));
        when(assignments.getCurrentAssignment(PROJECT_ID)).thenReturn(Optional.of(
                new Assignment(900L, ADVISOR_ID, Instant.parse("2026-10-01T00:00:00Z"), null)));
        when(assignments.getFinalAssignment(PROJECT_ID)).thenReturn(Optional.empty());
    }

    private void closedProject(ProjectStatus status) {
        when(projects.getProject(PROJECT_ID)).thenReturn(
                new ProjectContext(PROJECT_ID, CLASS_ID, 20L, 30L, status, 5, null, null));
        when(assignments.getCurrentAssignment(PROJECT_ID)).thenReturn(Optional.empty());
        when(assignments.getFinalAssignment(PROJECT_ID)).thenReturn(Optional.of(
                new Assignment(900L, ADVISOR_ID,
                        Instant.parse("2026-10-01T00:00:00Z"),
                        Instant.parse("2026-12-01T00:00:00Z"))));
    }

    @Test
    void enforcesActiveSupervisorOnlyForWriteOperations() {
        actor.set(ADVISOR_ID);
        assertThat(access.requireActiveSupervisor(PROJECT_ID).assignment().assignmentId()).isEqualTo(900L);

        for (long id : new long[]{ADMIN_ID, COORD_ID, FORMER_ID, SV_ID, OUTSIDER_ID, DISABLED_ID}) {
            actor.set(id);
            denied(() -> access.requireActiveSupervisor(PROJECT_ID));
        }

        // Concurrent coordinator who loses coordinator role still keeps active supervisor write access
        when(lecturers.isCurrentCoordinator(CLASS_ID, ADVISOR_ID)).thenReturn(false);
        actor.set(ADVISOR_ID);
        assertThat(access.requireActiveSupervisor(PROJECT_ID).historicalReadOnly()).isFalse();
    }

    @Test
    void allowsHistoricalReadOnlyForFinalSupervisorOnlyOnClosedProjects() {
        closedProject(ProjectStatus.COMPLETED);
        actor.set(ADVISOR_ID);
        assertThat(access.requireUi09Reader(PROJECT_ID).historicalReadOnly()).isTrue();
        denied(() -> access.requireActiveSupervisor(PROJECT_ID));

        for (long id : new long[]{ADMIN_ID, COORD_ID, FORMER_ID, SV_ID, OUTSIDER_ID, DISABLED_ID}) {
            actor.set(id);
            denied(() -> access.requireUi09Reader(PROJECT_ID));
        }

        closedProject(ProjectStatus.NOT_COMPLETED);
        actor.set(ADVISOR_ID);
        assertThat(access.requireUi09Reader(PROJECT_ID).historicalReadOnly()).isTrue();
    }

    @Test
    void enforcesCoordinatorForTransferAndMonitorsForAssignmentContext() {
        actor.set(COORD_ID);
        assertThat(access.requireCoordinatorForTransfer(PROJECT_ID).actor().userId()).isEqualTo(COORD_ID);
        assertThat(access.requireAssignmentContextReader(PROJECT_ID).actor().userId()).isEqualTo(COORD_ID);

        actor.set(ADMIN_ID);
        denied(() -> access.requireCoordinatorForTransfer(PROJECT_ID));
        assertThat(access.requireAssignmentContextReader(PROJECT_ID).actor().userId()).isEqualTo(ADMIN_ID);

        for (long id : new long[]{ADVISOR_ID, FORMER_ID, SV_ID, OUTSIDER_ID, DISABLED_ID}) {
            actor.set(id);
            denied(() -> access.requireCoordinatorForTransfer(PROJECT_ID));
            denied(() -> access.requireAssignmentContextReader(PROJECT_ID));
        }
    }

    @Test
    void enforcesStatusReaderMatrix() {
        for (long id : new long[]{ADMIN_ID, COORD_ID, ADVISOR_ID, SV_ID}) {
            actor.set(id);
            assertThat(access.requireStatusReader(PROJECT_ID).projectId()).isEqualTo(PROJECT_ID);
        }
        for (long id : new long[]{FORMER_ID, OUTSIDER_ID, DISABLED_ID}) {
            actor.set(id);
            denied(() -> access.requireStatusReader(PROJECT_ID));
        }
        actor.set(null);
        denied(() -> access.requireStatusReader(PROJECT_ID));
    }

    private static void denied(org.assertj.core.api.ThrowableAssert.ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOfSatisfying(ContractException.class,
                ex -> assertThat(ex.code()).isEqualTo(ErrorCode.ACCESS_DENIED));
    }
}
