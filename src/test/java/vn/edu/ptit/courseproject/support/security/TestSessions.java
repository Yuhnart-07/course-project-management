package vn.edu.ptit.courseproject.support.security;

import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextImpl;
import vn.edu.ptit.courseproject.shared.security.AuthenticatedUser;

public final class TestSessions {
    private TestSessions() {}

    public static SecurityContext forUser(Long id) {
        AuthenticatedUser principal = () -> id;
        return new SecurityContextImpl(UsernamePasswordAuthenticationToken.authenticated(principal, null, List.of()));
    }
}
