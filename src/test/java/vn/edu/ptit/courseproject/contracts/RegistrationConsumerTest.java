package vn.edu.ptit.courseproject.contracts;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import vn.edu.ptit.courseproject.academic.contracts.dto.ClassInfo;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.academic.contracts.dto.Eligibility;
import vn.edu.ptit.courseproject.academic.contracts.dto.RegistrationPolicy;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.LecturerQuery;
import vn.edu.ptit.courseproject.assessment.contracts.dto.Opportunity;
import vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RegistrationConsumerTest {
    @Test
    void runsIndependentScenario() {
        ConsumerExpectations.verify(ConsumerExpectations::registration);
    }

    @Test
    void distinguishesPlannedOpeningAndUnresolvedOpportunity() {
        var classes = mock(ClassQuery.class);
        var lecturers = mock(LecturerQuery.class);
        var milestones = mock(MilestoneQuery.class);
        var start = Instant.parse("2026-09-01T00:00:00Z");
        var day = Duration.ofDays(1);
        when(classes.getClassInfo(2L)).thenReturn(new ClassInfo(2L, "02", 1L, 1L, ClassStatus.ACTIVE));
        when(classes.getRegistrationPolicy(2L)).thenReturn(new RegistrationPolicy(2L, 2, 3, start,
                start.plus(day), start.plus(day.multipliedBy(4)), start.plus(day.multipliedBy(5)),
                null, Duration.ofHours(48)));
        when(lecturers.getLecturerEligibility(4L, 7L)).thenReturn(new Eligibility(true, true, 10));
        when(milestones.getSubmissionOpportunity(8L, 9L))
                .thenReturn(new Opportunity(start, List.of(), List.of(), true));

        assertThat(classes.getClassInfo(2L).status()).isEqualTo(ClassStatus.ACTIVE);
        assertThat(classes.getRegistrationPolicy(2L).actualOpenAt()).isNull();
        assertThat(lecturers.getLecturerEligibility(4L, 7L).enabled()).isTrue();
        assertThat(milestones.getSubmissionOpportunity(8L, 9L).unresolved()).isTrue();
    }
}
