package vn.edu.ptit.courseproject.academic.authentication.application;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.audit.application.DatabaseAuditLogWriter;
import vn.edu.ptit.courseproject.academic.authentication.application.dto.InvalidPasswordChangeException;
import vn.edu.ptit.courseproject.academic.authentication.application.dto.LoginOutcome;
import vn.edu.ptit.courseproject.academic.authentication.application.dto.UserProfileView;
import vn.edu.ptit.courseproject.academic.authentication.domain.AcademicPrincipal;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.authentication.domain.AuthAccountRepository;
import vn.edu.ptit.courseproject.academic.authentication.domain.PasswordPolicy;
import vn.edu.ptit.courseproject.academic.contracts.dto.AuditEvent;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

@NullMarked
@Service
@Conditional(AcademicDatabaseCondition.class)
public class AuthenticationService {
    private static final String DUMMY_BCRYPT_HASH =
            "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";

    private final AuthAccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUser currentUser;
    private final ServerTime serverTime;
    private final DatabaseAuditLogWriter auditLogWriter;

    public AuthenticationService(
            AuthAccountRepository accountRepository,
            PasswordEncoder passwordEncoder,
            CurrentUser currentUser,
            ServerTime serverTime,
            DatabaseAuditLogWriter auditLogWriter) {
        this.accountRepository = Objects.requireNonNull(accountRepository, "accountRepository");
        this.passwordEncoder = Objects.requireNonNull(passwordEncoder, "passwordEncoder");
        this.currentUser = Objects.requireNonNull(currentUser, "currentUser");
        this.serverTime = Objects.requireNonNull(serverTime, "serverTime");
        this.auditLogWriter = Objects.requireNonNull(auditLogWriter, "auditLogWriter");
    }

    @Transactional(readOnly = true)
    public LoginOutcome authenticate(@Nullable String username, @Nullable String rawPassword) {
        if (username == null || rawPassword == null || rawPassword.isEmpty()) {
            return LoginOutcome.failed();
        }
        String normalizedUsername = username.trim().toLowerCase(Locale.ROOT);
        if (normalizedUsername.isEmpty()) {
            return LoginOutcome.failed();
        }
        if (PasswordPolicy.utf8ByteLength(rawPassword) > PasswordPolicy.MAX_UTF8_BYTES) {
            return LoginOutcome.failed();
        }
        var found = accountRepository.findByUsername(normalizedUsername);
        if (found.isEmpty()) {
            matchesPassword(rawPassword, DUMMY_BCRYPT_HASH);
            return LoginOutcome.failed();
        }
        AccountRecord account = found.get();
        boolean passwordMatched = matchesPassword(rawPassword, account.passwordHash());
        if (!account.enabled() || !passwordMatched) {
            return LoginOutcome.failed();
        }
        return LoginOutcome.success(account.toPrincipal());
    }

    @Transactional(readOnly = true)
    public AccountRecord requireActiveAccount() {
        Long userId = currentUser.requireUserId();
        AccountRecord account = accountRepository.findByUserId(userId)
                .orElseThrow(() -> new ContractException(ErrorCode.ACCESS_DENIED));
        verifyAccountActiveForSession(account);
        return account;
    }

    @Transactional
    public AcademicPrincipal changePassword(
            @Nullable String currentPassword,
            @Nullable String newPassword,
            @Nullable String confirmPassword) {
        Long userId = currentUser.requireUserId();
        AccountRecord account = accountRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new ContractException(ErrorCode.ACCESS_DENIED));
        verifyAccountActiveForSession(account);

        Map<String, String> errors = new LinkedHashMap<>();
        boolean currentValid = false;
        if (currentPassword == null || currentPassword.isEmpty()) {
            errors.put("currentPassword", "Vui lòng nhập mật khẩu hiện tại.");
        } else if (PasswordPolicy.utf8ByteLength(currentPassword) > PasswordPolicy.MAX_UTF8_BYTES
                || !matchesPassword(currentPassword, account.passwordHash())) {
            errors.put("currentPassword", "Mật khẩu hiện tại không đúng.");
        } else {
            currentValid = true;
        }

        if (newPassword == null || newPassword.isEmpty()) {
            errors.put("newPassword", "Vui lòng nhập mật khẩu mới.");
        } else if (!PasswordPolicy.isValidLength(newPassword)) {
            errors.put("newPassword", "Mật khẩu mới phải từ 10 đến 15 ký tự và có ít nhất 1 chữ số.");
        } else if ((currentValid && newPassword.equals(currentPassword))
                || matchesPassword(newPassword, account.passwordHash())) {
            errors.put("newPassword", "Mật khẩu mới không được trùng với mật khẩu hiện tại.");
        }

        if (confirmPassword == null || confirmPassword.isEmpty()) {
            errors.put("confirmPassword", "Vui lòng xác nhận mật khẩu mới.");
        } else if (newPassword != null && !newPassword.equals(confirmPassword)) {
            errors.put("confirmPassword", "Xác nhận mật khẩu mới không khớp.");
        }

        if (!errors.isEmpty()) {
            throw new InvalidPasswordChangeException(errors);
        }

        int newVersion = account.credentialsVersion() + 1;
        Instant now = serverTime.now();
        String encodedHash = Objects.requireNonNull(passwordEncoder.encode(newPassword));
        accountRepository.updatePassword(userId, encodedHash, false, newVersion, now);

        String fromStatus = account.mustChangePassword() ? "TEMPORARY_PASSWORD" : "ACTIVE";
        String details = "{\"mustChangePasswordBefore\":" + account.mustChangePassword()
                + ",\"mustChangePasswordAfter\":false,\"credentialsVersion\":" + newVersion + "}";
        auditLogWriter.record(new AuditEvent(
                "CHANGE_PASSWORD",
                "ACCOUNT",
                userId,
                fromStatus,
                "ACTIVE",
                null,
                details));

        return new AcademicPrincipal(
                account.userId(),
                account.username(),
                account.userType(),
                newVersion,
                false);
    }

    public static UserProfileView toProfileView(AccountRecord account) {
        return new UserProfileView(
                account.userId(),
                account.username(),
                account.fullName(),
                account.email(),
                account.userType(),
                account.studentCode(),
                account.mustChangePassword());
    }

    private void verifyAccountActiveForSession(AccountRecord account) {
        if (!account.enabled()) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AcademicPrincipal principal
                && principal.credentialsVersion() != account.credentialsVersion()) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
    }

    private boolean matchesPassword(String rawPassword, String passwordHash) {
        try {
            return passwordEncoder.matches(rawPassword, passwordHash);
        } catch (IllegalArgumentException ignored) {
            return false;
        }
    }
}
