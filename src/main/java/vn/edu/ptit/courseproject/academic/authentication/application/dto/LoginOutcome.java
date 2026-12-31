package vn.edu.ptit.courseproject.academic.authentication.application.dto;

import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import vn.edu.ptit.courseproject.academic.authentication.domain.AcademicPrincipal;

@NullMarked
public record LoginOutcome(
        boolean authenticated,
        @Nullable AcademicPrincipal principal,
        boolean mustChangePassword) {

    public static LoginOutcome failed() {
        return new LoginOutcome(false, null, false);
    }

    public static LoginOutcome success(AcademicPrincipal principal) {
        Objects.requireNonNull(principal, "principal");
        return new LoginOutcome(true, principal, principal.mustChangePassword());
    }
}
