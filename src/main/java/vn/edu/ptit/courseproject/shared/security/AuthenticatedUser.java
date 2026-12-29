package vn.edu.ptit.courseproject.shared.security;

/** Implemented by the server-side principal supplied by Academic. */
public interface AuthenticatedUser {
    Long userId();
}
