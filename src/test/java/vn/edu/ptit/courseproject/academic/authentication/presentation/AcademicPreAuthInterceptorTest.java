package vn.edu.ptit.courseproject.academic.authentication.presentation;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import vn.edu.ptit.courseproject.academic.authentication.application.AcademicActorGuard;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.shared.exception.ContractException;

class AcademicPreAuthInterceptorTest {
    @Test void classMappingsDoNotIncludeMilestones() {
        class Registry extends org.springframework.web.servlet.config.annotation.InterceptorRegistry {
            java.util.List<Object> registered() { return getInterceptors(); }
        }
        var registry = new Registry();
        new AcademicWebConfig(mock()).addInterceptors(registry);
        var mapped = (org.springframework.web.servlet.handler.MappedInterceptor) registry.registered().get(0);
        for (String path : List.of("/classes/1/rubric", "/classes/1/lifecycle", "/classes/1/lifecycle/close",
                "/classes/1/milestones", "/classes/1/milestones/new")) {
            var request = new MockHttpServletRequest("GET", path);
            org.springframework.web.util.ServletRequestPathUtils.parseAndCache(request);
            assertEquals(!path.contains("milestones"), mapped.matches(request));
        }
    }

    @Test void deniesPersonalLookupBeforeBindingAndChecksRubricScope() {
        var guard = mock(AcademicActorGuard.class);
        var interceptor = new AcademicPreAuthInterceptor(mock(), guard, mock());
        var actor = mock(AccountRecord.class);
        when(guard.requireActiveActor()).thenReturn(actor);
        when(actor.userType()).thenReturn(UserType.LECTURER);
        assertThrows(ContractException.class, () -> interceptor.preHandle(
                new MockHttpServletRequest("GET", "/reports/results/personal/abc"), mock(), this));
        interceptor.preHandle(new MockHttpServletRequest("GET", "/classes/3/rubric"), mock(), this);
        verify(guard).requireRubricScope(3L);
    }
}
