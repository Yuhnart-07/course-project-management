package vn.edu.ptit.courseproject.academic.courseclass.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassRepository;

class RegistrationOpeningSchedulerTest {
    @Test void continuesWithNextClassAfterFailure() {
        var repo = mock(CourseClassRepository.class);
        var service = mock(ClassLifecycleService.class);
        when(repo.findActiveUnopenedClassesDueForOpening(Instant.EPOCH)).thenReturn(List.of(1L, 2L));
        when(service.openRegistrationBySystem(1L)).thenThrow(new IllegalStateException());
        new RegistrationOpeningScheduler(repo, service, new vn.edu.ptit.courseproject.shared.time.ServerTime(
                java.time.Clock.fixed(Instant.EPOCH, java.time.ZoneOffset.UTC))).openDueRegistrations();
        verify(service).openRegistrationBySystem(2L);
    }
}
