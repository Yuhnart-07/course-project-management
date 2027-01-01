package vn.edu.ptit.courseproject.academic.courseclass.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import vn.edu.ptit.courseproject.academic.account.application.dto.FieldValidationException;
import vn.edu.ptit.courseproject.academic.authentication.application.AcademicActorGuard;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.lecturer.domain.LecturerAllocationRepository;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.academic.contracts.dto.CriterionCode;
import vn.edu.ptit.courseproject.academic.courseclass.application.dto.PlanAdjustmentCommand;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassDetail;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassRepository;
import vn.edu.ptit.courseproject.academic.rubric.domain.RubricCriterionRecord;
import vn.edu.ptit.courseproject.academic.rubric.domain.RubricRepository;
import vn.edu.ptit.courseproject.assessment.contracts.dto.ScheduleCheck;
import vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery;
import vn.edu.ptit.courseproject.registration.contracts.command.BusinessExceptionCommand;
import vn.edu.ptit.courseproject.registration.contracts.dto.CapacitySummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.ClosureReadiness;
import vn.edu.ptit.courseproject.registration.contracts.dto.EnrollmentSummary;
import vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.BusinessExceptionQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.EnrollmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

class ClassLifecycleServiceTest {
    private final Instant now = Instant.EPOCH;
    private final CourseClassRepository repo = mock();
    private final CourseClassDetail detail = mock();
    private final ObjectProvider<MilestoneQuery> milestones = mock();
    private final ObjectProvider<ProjectQuery> projects = mock();
    private final RubricRepository rubric = mock();
    private final ObjectProvider<EnrollmentQuery> roster = mock();
    private final ObjectProvider<AssignmentQuery> assignments = mock();
    private final ObjectProvider<BusinessExceptionQuery> exceptions = mock();
    private final ObjectProvider<BusinessExceptionCommand> commands = mock();
    private final LecturerAllocationRepository lecturers = mock();
    private final AcademicActorGuard actorGuard = mock();
    private final ClassLifecycleService service = new ClassLifecycleService(repo, rubric, lecturers, mock(),
            actorGuard, new ServerTime(Clock.fixed(now, ZoneOffset.UTC)), mock(), roster, assignments, milestones,
            projects, exceptions, commands, mock());

    @org.junit.jupiter.api.BeforeEach
    void setup() {
        when(repo.findDetailByIdForUpdate(1L)).thenReturn(Optional.of(detail));
        when(detail.status()).thenReturn(ClassStatus.ACTIVE);
        when(detail.minMembers()).thenReturn(2);
        when(detail.maxMembers()).thenReturn(3);
        when(detail.resendDuration()).thenReturn(Duration.ofHours(2));
        when(detail.registrationOpensAt()).thenReturn(now.minusSeconds(60));
        when(detail.registrationDueAt()).thenReturn(now.minusSeconds(1));
        when(detail.resubmissionDueAt()).thenReturn(now.plusSeconds(100));
        when(detail.reviewDueAt()).thenReturn(now.plusSeconds(200));
    }

    private void adjust(boolean reschedule, Instant due) {
        service.adjustPlanByException(1L, new PlanAdjustmentCommand(null, null, null, due,
                now.plusSeconds(80), null, reschedule, null, null, "Điều chỉnh"));
    }

    @Test void rechecksCoordinatorAfterLockForEveryLecturerWrite() {
        var lecturer = mock(AccountRecord.class);
        when(lecturer.userId()).thenReturn(7L);
        when(lecturer.userType()).thenReturn(UserType.LECTURER);
        when(actorGuard.requireActiveActor()).thenReturn(lecturer);
        var current = new java.util.concurrent.atomic.AtomicBoolean();
        when(lecturers.isCurrentCoordinator(1L, 7L)).thenAnswer(call -> current.get());
        when(repo.findDetailByIdForUpdate(1L)).thenAnswer(call -> {
            current.set(false);
            return Optional.of(detail);
        });
        for (Runnable write : List.<Runnable>of(
                () -> service.configurePolicy(1L, mock()),
                () -> service.activateClass(1L),
                () -> service.openRegistration(1L),
                () -> service.recordPlanAdjustmentRequest(1L, null, "Dời lịch"))) {
            current.set(true);
            var failure = assertThrows(ContractException.class, write::run);
            assertEquals(vn.edu.ptit.courseproject.shared.exception.ErrorCode.ACCESS_DENIED, failure.code());
            assertFalse(current.get());
        }
        verifyNoInteractions(commands, milestones, roster);
    }

    @Test void openingAtDeadlineRequiresBothExceptionProvidersBeforeWriting() {
        when(detail.id()).thenReturn(1L);
        when(detail.registrationDueAt()).thenReturn(now);
        when(detail.courseActive()).thenReturn(true);
        when(detail.coordinatorId()).thenReturn(2L);
        when(detail.coordinatorEnabled()).thenReturn(true);
        when(detail.coordinatorClassActive()).thenReturn(true);
        when(rubric.findByClassId(1L)).thenReturn(java.util.Arrays.stream(CriterionCode.values())
                .map(code -> new RubricCriterionRecord((long) code.ordinal() + 1, 1L, code, code.name(),
                        java.math.BigDecimal.valueOf(code == CriterionCode.PRODUCT ? 50 : 25), now, now)).toList());
        EnrollmentQuery enrollment = mock();
        AssignmentQuery assignment = mock();
        MilestoneQuery schedule = mock();
        BusinessExceptionQuery query = mock();
        BusinessExceptionCommand command = mock();
        when(roster.getIfAvailable()).thenReturn(enrollment);
        when(assignments.getIfAvailable()).thenReturn(assignment);
        when(milestones.getIfAvailable()).thenReturn(schedule);
        when(enrollment.getEnrollmentSummary(1L)).thenReturn(new EnrollmentSummary(6, 0, 6, true, List.of()));
        when(assignment.getCapacitySummary(1L)).thenReturn(new CapacitySummary(2, 3, 3, 0, List.of()));
        when(schedule.checkScheduleConsistency(eq(1L), any())).thenReturn(
                new ScheduleCheck(true, Set.of(), Set.of(), List.of()));
        when(commands.getIfAvailable()).thenReturn(command, null, command);
        when(exceptions.getIfAvailable()).thenReturn(null, query, query);
        assertThrows(ContractException.class, () -> service.openRegistrationBySystem(1L));
        assertThrows(ContractException.class, () -> service.openRegistrationBySystem(1L));
        verify(repo, never()).markRegistrationOpened(any(), any(), any());
        assertTrue(service.openRegistrationBySystem(1L).opened());
        verify(repo).markRegistrationOpened(1L, now, now);
    }

    @Test void changingRegistrationWithoutOptInRejectsTheEntireAdjustment() {
        for (boolean changeOpening : List.of(true, false)) {
            var command = new PlanAdjustmentCommand(null, null,
                    changeOpening ? now.minusSeconds(70) : detail.registrationOpensAt(),
                    changeOpening ? detail.registrationDueAt() : now.plusSeconds(10),
                    now.plusSeconds(80), null, false, null, null, "Đổi nhiều mốc");
            var error = assertThrows(FieldValidationException.class, () -> service.adjustPlanByException(1L, command));
            assertEquals(Set.of(changeOpening ? "registrationOpensAt" : "registrationDueAt"), error.fieldErrors().keySet());
        }
        verifyNoInteractions(milestones, projects, commands);
    }

    @Test void unchangedRegistrationAllowsOtherChangesEvenAfterOpening() {
        when(detail.registrationActualOpenAt()).thenReturn(now.minusSeconds(50));
        when(detail.registrationOpensAt()).thenReturn(now.minusSeconds(60).plusNanos(123456000));
        MilestoneQuery query = mock();
        when(milestones.getIfAvailable()).thenReturn(query);
        when(query.checkScheduleConsistency(eq(1L), any())).thenReturn(
                new ScheduleCheck(true, Set.of(), Set.of(), List.of()));
        service.adjustPlanByException(1L, new PlanAdjustmentCommand(null, null,
                now.minusSeconds(60).plusMillis(123), detail.registrationDueAt(), null, now.plusSeconds(300),
                false, null, null, "Dời hạn xét duyệt"));
        assertThrows(FieldValidationException.class, () -> adjust(false, now.plusSeconds(10)));
    }

    @Test void reschedulingNeedsExpiredOldAndUsableNewWindow() {
        assertThrows(FieldValidationException.class, () -> adjust(true, now));
        when(detail.registrationDueAt()).thenReturn(now, now.plusSeconds(1));
        assertThrows(ContractException.class, () -> adjust(true, now.plusSeconds(10)));
        assertThrows(ContractException.class, () -> adjust(true, now.plusSeconds(10)));
        verifyNoInteractions(milestones, projects);
    }

    @Test void missingMilestoneProviderBlocksWrite() {
        assertThrows(ContractException.class, () -> adjust(true, now.plusSeconds(10)));
        verify(milestones).getIfAvailable();
        verifyNoInteractions(projects);
    }

    @Test void onlyOpenedClassUsesEffectiveDeadline() {
        MilestoneQuery query = mock();
        when(milestones.getIfAvailable()).thenReturn(query);
        when(query.checkScheduleConsistency(eq(1L), any())).thenReturn(
                new ScheduleCheck(true, Set.of(), Set.of(), List.of()));
        adjust(false, null);
        verifyNoInteractions(projects);
        when(detail.registrationActualOpenAt()).thenReturn(now.minusSeconds(50));
        assertThrows(ContractException.class, () -> adjust(false, null));
        ProjectQuery project = mock();
        when(projects.getIfAvailable()).thenReturn(project);
        when(project.getClosureReadiness(1L)).thenReturn(new ClosureReadiness(
                Set.of(), Set.of(), Set.of(), Set.of(), Set.of(), now.plusSeconds(110)));
        assertThrows(ContractException.class, () -> adjust(false, null));
        verify(project).getClosureReadiness(1L);
        when(project.getClosureReadiness(1L)).thenReturn(new ClosureReadiness(
                Set.of(), Set.of(), Set.of(), Set.of(), Set.of(), now.plusSeconds(100)));
        service.adjustPlanByException(1L, new PlanAdjustmentCommand(null, null, null, null,
                null, now.plusSeconds(100), false, null, null, "Hạn xét duyệt bằng hạn hiệu lực"));
    }

    @Test void mismatchedExceptionScopeCannotChangePlan() {
        MilestoneQuery query = mock();
        when(milestones.getIfAvailable()).thenReturn(query);
        when(query.checkScheduleConsistency(eq(1L), any())).thenReturn(
                new ScheduleCheck(true, Set.of(), Set.of(), List.of()));
        BusinessExceptionQuery lookup = mock();
        when(exceptions.getIfAvailable()).thenReturn(lookup);
        when(lookup.getOpenExceptions(1L)).thenReturn(List.of(
                new vn.edu.ptit.courseproject.registration.contracts.dto.ExceptionSummary(2L,
                        new vn.edu.ptit.courseproject.registration.contracts.dto.Scope(1L, 4L, null),
                        vn.edu.ptit.courseproject.registration.contracts.dto.ExceptionType.PLAN_ADJUSTMENT, "A", now)));
        assertThrows(ContractException.class, () -> service.adjustPlanByException(1L,
                new PlanAdjustmentCommand(null, null, null, null, null, now.plusSeconds(250), false, 2L, 5L, "Sai hồ sơ")));
        verify(repo).findDetailByIdForUpdate(1L);
        verifyNoMoreInteractions(repo);
        verifyNoInteractions(commands);
    }
}
