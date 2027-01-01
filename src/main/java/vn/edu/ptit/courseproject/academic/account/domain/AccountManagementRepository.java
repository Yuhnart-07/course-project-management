package vn.edu.ptit.courseproject.academic.account.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;

@NullMarked
public interface AccountManagementRepository {
    List<ManagedAccount> findPage(@Nullable String keyword, @Nullable UserType userType, int limit, int offset);

    long count(@Nullable String keyword, @Nullable UserType userType);

    Optional<ManagedAccount> findById(Long userId);

    java.util.Map<String, Long> resolveStudentCodes(Set<String> codes);

    Optional<ManagedAccount> findByIdForUpdate(Long userId);

    List<ManagedAccount> findAllByIds(Set<Long> userIds);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email, @Nullable Long excludeUserId);

    boolean existsByStudentCode(String studentCode, @Nullable Long excludeUserId);

    Long insertAccount(
            String username,
            String email,
            String fullName,
            UserType userType,
            @Nullable String studentCode,
            String passwordHash,
            Instant now);

    void updateProfile(
            Long userId,
            String email,
            String fullName,
            @Nullable String studentCode,
            UserType userType,
            Instant now);

    void updateEnabled(Long userId, boolean enabled, int newCredentialsVersion, Instant now);

    void resetTemporaryPassword(Long userId, String newPasswordHash, int newCredentialsVersion, Instant now);
}
