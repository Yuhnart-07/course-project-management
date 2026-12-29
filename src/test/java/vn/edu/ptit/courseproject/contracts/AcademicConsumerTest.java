package vn.edu.ptit.courseproject.contracts;

import java.util.List;

import org.junit.jupiter.api.Test;

import vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery;
import vn.edu.ptit.courseproject.registration.contracts.dto.CapacitySummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.EnrollmentSummary;
import vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.BusinessExceptionQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.EnrollmentQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AcademicConsumerTest {
    @Test
    void runsIndependentScenario() {
        ConsumerExpectations.verify(ConsumerExpectations::academic);
    }

    @Test
    void readsRosterCapacityAndScheduleWithoutTreatingDeniedAccessAsEmpty() {
        var roster = mock(EnrollmentQuery.class);
        var assignments = mock(AssignmentQuery.class);
        var milestones = mock(MilestoneQuery.class);
        var exceptions = mock(BusinessExceptionQuery.class);

        when(roster.getEnrollmentSummary(1L)).thenReturn(new EnrollmentSummary(6, 0, 6, true, List.of()));
        when(assignments.getCapacitySummary(1L)).thenReturn(new CapacitySummary(2, 3, 1, 0, List.of()));
        when(milestones.getClassMilestones(1L)).thenReturn(List.of());
        when(exceptions.getOpenExceptions(1L)).thenReturn(List.of());
        when(exceptions.getOpenExceptions(2L)).thenThrow(new ContractException(ErrorCode.ACCESS_DENIED));

        assertThat(roster.getEnrollmentSummary(1L).remainingCount()).isEqualTo(6);
        var capacity = assignments.getCapacitySummary(1L);
        assertThat(capacity.availableSlots()).isLessThan(capacity.minGroups());
        assertThat(milestones.getClassMilestones(1L)).isEmpty();
        assertThat(exceptions.getOpenExceptions(1L)).isEmpty();
        var error = assertThrows(ContractException.class, () -> exceptions.getOpenExceptions(2L));
        assertThat(error.code()).isEqualTo(ErrorCode.ACCESS_DENIED);
    }
}
