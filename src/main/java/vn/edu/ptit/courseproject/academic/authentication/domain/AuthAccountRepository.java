package vn.edu.ptit.courseproject.academic.authentication.domain;

import java.time.Instant;
import java.util.Optional;
import org.jspecify.annotations.NullMarked;

@NullMarked
public interface AuthAccountRepository {
    Optional<AccountRecord> findByUsername(String username);

    Optional<AccountRecord> findByUserId(Long userId);

    Optional<AccountRecord> findByUserIdForUpdate(Long userId);

    void updatePassword(
            Long userId,
            String newPasswordHash,
            boolean mustChangePassword,
            int newCredentialsVersion,
            Instant updatedAt);
}
