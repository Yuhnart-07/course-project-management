package vn.edu.ptit.courseproject.shared.security;

import java.util.Optional;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public final class SecurityContextCurrentUser implements CurrentUser {
    @Override
    public Optional<Long> userId() {
        return identity(SecurityContextHolder.getContext().getAuthentication());
    }

    public static Optional<Long> identity(Authentication auth) {
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken
                || !(auth.getPrincipal() instanceof AuthenticatedUser principal)) {
            return Optional.empty();
        }
        return Optional.ofNullable(principal.userId()).filter(id -> id > 0);
    }
}
