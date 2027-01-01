package vn.edu.ptit.courseproject.academic.authentication.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.authentication.domain.AuthAccountRepository;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;

class AcademicActorGuardTest {
    @Test void studentScopeRequiresPositiveMembership() {
        var repo = mock(AuthAccountRepository.class);
        var current = mock(CurrentUser.class);
        when(current.requireUserId()).thenReturn(1L);
        var student = new AccountRecord(1L, "sv", "a", "A", UserType.STUDENT, "S", "x", false, 1, true);
        when(repo.findByUserId(1L)).thenReturn(Optional.of(student));
        org.springframework.beans.factory.ObjectProvider<vn.edu.ptit.courseproject.registration.contracts.query.EnrollmentQuery> provider = mock();
        var guard = new AcademicActorGuard(repo, mock(), current, provider);
        assertThrows(ContractException.class, () -> guard.requireClassScope(2L));
        var query = mock(vn.edu.ptit.courseproject.registration.contracts.query.EnrollmentQuery.class);
        when(provider.getIfAvailable()).thenReturn(query);
        when(query.isInScope(2L, 1L)).thenReturn(true);
        guard.requireClassScope(2L);
        assertThrows(ContractException.class, () -> guard.requireClassScope(3L));
    }

    @Test void rejectsDisabledTemporaryAndStaleCredentials() {
        var repo = mock(AuthAccountRepository.class);
        var current = mock(CurrentUser.class);
        when(current.requireUserId()).thenReturn(1L);
        var guard = new AcademicActorGuard(repo, mock(), current, mock());
        var user = mock(AccountRecord.class);
        when(repo.findByUserId(1L)).thenReturn(Optional.of(user));
        assertThrows(ContractException.class, guard::requireActiveActor);
        when(user.enabled()).thenReturn(true);
        when(user.mustChangePassword()).thenReturn(true);
        assertThrows(ContractException.class, guard::requireActiveActor);
        when(user.mustChangePassword()).thenReturn(false);
        try {
            var old = new AccountRecord(1L, "sv", "a", "A", UserType.STUDENT, "S", "x", false, 1, true);
            SecurityContextHolder.getContext().setAuthentication(
                    new UsernamePasswordAuthenticationToken(old.toPrincipal(), null));
            assertThrows(ContractException.class, guard::requireActiveActor);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
