package vn.edu.ptit.courseproject.academic.account.application;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.application.AcademicJson;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.account.application.dto.AccountCreateCommand;
import vn.edu.ptit.courseproject.academic.account.application.dto.AccountCreateResult;
import vn.edu.ptit.courseproject.academic.account.application.dto.AccountUpdateCommand;
import vn.edu.ptit.courseproject.academic.account.application.dto.FieldValidationException;
import vn.edu.ptit.courseproject.academic.account.application.dto.PasswordResetResult;
import vn.edu.ptit.courseproject.academic.account.domain.AccountManagementRepository;
import vn.edu.ptit.courseproject.academic.account.domain.ManagedAccount;
import vn.edu.ptit.courseproject.academic.account.domain.TemporaryPasswordGenerator;
import vn.edu.ptit.courseproject.academic.audit.application.DatabaseAuditLogWriter;
import vn.edu.ptit.courseproject.academic.authentication.application.AuthenticationService;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.contracts.dto.AuditEvent;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.pagination.PageRequest;
import vn.edu.ptit.courseproject.shared.pagination.PageResult;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

@NullMarked
@Service
@Conditional(AcademicDatabaseCondition.class)
public class AccountManagementService {
    private static final int MAX_USERNAME = 50;
    private static final int MAX_EMAIL = 100;
    private static final int MAX_FULL_NAME = 100;
    private static final int MAX_STUDENT_CODE = 30;
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final AccountManagementRepository repository;
    private final AuthenticationService authenticationService;
    private final PasswordEncoder passwordEncoder;
    private final ServerTime serverTime;
    private final DatabaseAuditLogWriter auditLogWriter;

    public AccountManagementService(
            AccountManagementRepository repository,
            AuthenticationService authenticationService,
            PasswordEncoder passwordEncoder,
            ServerTime serverTime,
            DatabaseAuditLogWriter auditLogWriter) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.authenticationService = Objects.requireNonNull(authenticationService, "authenticationService");
        this.passwordEncoder = Objects.requireNonNull(passwordEncoder, "passwordEncoder");
        this.serverTime = Objects.requireNonNull(serverTime, "serverTime");
        this.auditLogWriter = Objects.requireNonNull(auditLogWriter, "auditLogWriter");
    }

    @Transactional(readOnly = true)
    public AccountRecord requireAdmin() {
        AccountRecord actor = authenticationService.requireActiveAccount();
        if (actor.mustChangePassword() || actor.userType() != UserType.ADMIN) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        return actor;
    }

    @Transactional(readOnly = true)
    public PageResult<ManagedAccount> list(@Nullable String keyword, @Nullable UserType userType, PageRequest page) {
        requireAdmin();
        long total = repository.count(keyword, userType);
        long offset = (long) page.page() * page.size();
        if (offset < 0 || offset > Integer.MAX_VALUE) {
            return new PageResult<>(List.of(), total);
        }
        var items = repository.findPage(keyword, userType, page.size(), (int) offset);
        return new PageResult<>(items, total);
    }

    @Transactional(readOnly = true)
    public ManagedAccount get(Long userId) {
        requireAdmin();
        return repository.findById(userId)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
    }

    @Transactional
    public AccountCreateResult create(AccountCreateCommand command) {
        requireAdmin();
        Map<String, String> errors = new LinkedHashMap<>();

        String username = trim(command.username()).toLowerCase(Locale.ROOT);
        if (username.isEmpty()) {
            errors.put("username", "Vui lòng nhập tên đăng nhập.");
        } else if (username.length() > MAX_USERNAME || !username.matches("^[a-z0-9._-]+$")) {
            errors.put("username", "Tên đăng nhập chỉ gồm chữ, số, '.', '_', '-' và tối đa 50 ký tự.");
        } else if (repository.existsByUsername(username)) {
            errors.put("username", "Tên đăng nhập đã tồn tại.");
        }

        String email = trim(command.email()).toLowerCase(Locale.ROOT);
        if (email.isEmpty()) {
            errors.put("email", "Vui lòng nhập email.");
        } else if (email.length() > MAX_EMAIL || hasControlChars(email) || !EMAIL_PATTERN.matcher(email).matches()) {
            errors.put("email", "Email không hợp lệ hoặc vượt quá 100 ký tự.");
        } else if (repository.existsByEmail(email, null)) {
            errors.put("email", "Email đã tồn tại.");
        }

        String fullName = trim(command.fullName());
        if (fullName.isEmpty()) {
            errors.put("fullName", "Vui lòng nhập họ và tên.");
        } else if (fullName.length() > MAX_FULL_NAME || hasControlChars(fullName)) {
            errors.put("fullName", "Họ và tên không hợp lệ hoặc vượt quá 100 ký tự.");
        }

        UserType userType = parseUserType(command.userType());
        if (userType == null) {
            errors.put("userType", "Vui lòng chọn loại tài khoản hợp lệ.");
        }

        String studentCode = trim(command.studentCode()).toUpperCase(Locale.ROOT);
        if (userType == UserType.STUDENT) {
            if (studentCode.isEmpty()) {
                errors.put("studentCode", "Mã sinh viên là bắt buộc đối với tài khoản Sinh viên.");
            } else if (studentCode.length() > MAX_STUDENT_CODE || hasControlChars(studentCode)) {
                errors.put("studentCode", "Mã sinh viên không hợp lệ hoặc vượt quá 30 ký tự.");
            } else if (repository.existsByStudentCode(studentCode, null)) {
                errors.put("studentCode", "Mã sinh viên đã tồn tại.");
            }
        } else {
            studentCode = "";
        }

        if (!errors.isEmpty()) {
            throw new FieldValidationException(errors);
        }

        String temporaryPassword = TemporaryPasswordGenerator.generate();
        String passwordHash = Objects.requireNonNull(passwordEncoder.encode(temporaryPassword));
        Instant now = serverTime.now();
        Long userId = repository.insertAccount(
                username,
                email,
                fullName,
                Objects.requireNonNull(userType),
                userType == UserType.STUDENT ? studentCode : null,
                passwordHash,
                now);

        String details = "{\"username\":" + AcademicJson.quote(username)
                + ",\"userType\":" + AcademicJson.quote(userType.name())
                + ",\"mustChangePassword\":true}";
        auditLogWriter.record(new AuditEvent(
                "CREATE_ACCOUNT",
                "ACCOUNT",
                userId,
                null,
                "TEMPORARY_PASSWORD",
                null,
                details));

        return new AccountCreateResult(userId, username, temporaryPassword);
    }

    @Transactional
    public ManagedAccount update(Long userId, AccountUpdateCommand command) {
        requireAdmin();
        ManagedAccount existing = repository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));

        Map<String, String> errors = new LinkedHashMap<>();
        String email = trim(command.email()).toLowerCase(Locale.ROOT);
        if (email.isEmpty()) {
            errors.put("email", "Vui lòng nhập email.");
        } else if (email.length() > MAX_EMAIL || hasControlChars(email) || !EMAIL_PATTERN.matcher(email).matches()) {
            errors.put("email", "Email không hợp lệ hoặc vượt quá 100 ký tự.");
        } else if (repository.existsByEmail(email, userId)) {
            errors.put("email", "Email đã tồn tại.");
        }

        String fullName = trim(command.fullName());
        if (fullName.isEmpty()) {
            errors.put("fullName", "Vui lòng nhập họ và tên.");
        } else if (fullName.length() > MAX_FULL_NAME || hasControlChars(fullName)) {
            errors.put("fullName", "Họ và tên không hợp lệ hoặc vượt quá 100 ký tự.");
        }

        String studentCode = existing.userType() == UserType.STUDENT ? trim(command.studentCode()).toUpperCase(Locale.ROOT) : null;
        if (existing.userType() == UserType.STUDENT) {
            if (studentCode == null || studentCode.isEmpty()) {
                errors.put("studentCode", "Mã sinh viên là bắt buộc đối với tài khoản Sinh viên.");
            } else if (studentCode.length() > MAX_STUDENT_CODE || hasControlChars(studentCode)) {
                errors.put("studentCode", "Mã sinh viên không hợp lệ hoặc vượt quá 30 ký tự.");
            } else if (repository.existsByStudentCode(studentCode, userId)) {
                errors.put("studentCode", "Mã sinh viên đã tồn tại.");
            }
        }

        if (!errors.isEmpty()) {
            throw new FieldValidationException(errors);
        }

        Instant now = serverTime.now();
        repository.updateProfile(userId, email, fullName, studentCode, existing.userType(), now);

        String details = "{\"before\":{\"email\":" + AcademicJson.quote(existing.email())
                + ",\"fullName\":" + AcademicJson.quote(existing.fullName())
                + ",\"studentCode\":" + AcademicJson.quote(existing.studentCode())
                + "},\"after\":{\"email\":" + AcademicJson.quote(email)
                + ",\"fullName\":" + AcademicJson.quote(fullName)
                + ",\"studentCode\":" + AcademicJson.quote(studentCode) + "}}";
        String currentStatus = accountStatus(existing.enabled(), existing.mustChangePassword());
        auditLogWriter.record(new AuditEvent(
                "UPDATE_ACCOUNT",
                "ACCOUNT",
                userId,
                currentStatus,
                currentStatus,
                null,
                details));

        return repository.findById(userId)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
    }

    @Transactional
    public void setEnabled(Long userId, boolean enabled) {
        AccountRecord actor = requireAdmin();
        if (!enabled && actor.userId().equals(userId)) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        ManagedAccount existing = repository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
        if (existing.enabled() == enabled) {
            return;
        }
        int newVersion = enabled ? existing.credentialsVersion() : existing.credentialsVersion() + 1;
        Instant now = serverTime.now();
        repository.updateEnabled(userId, enabled, newVersion, now);

        auditLogWriter.record(new AuditEvent(
                enabled ? "UNLOCK_ACCOUNT" : "LOCK_ACCOUNT",
                "ACCOUNT",
                userId,
                accountStatus(existing.enabled(), existing.mustChangePassword()),
                accountStatus(enabled, existing.mustChangePassword()),
                null,
                "{\"credentialsVersion\":" + newVersion + "}"));
    }

    @Transactional
    public PasswordResetResult resetTemporaryPassword(Long userId) {
        AccountRecord actor = requireAdmin();
        if (actor.userId().equals(userId)) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        ManagedAccount existing = repository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
        if (!existing.enabled()) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }

        String temporaryPassword = TemporaryPasswordGenerator.generate();
        String passwordHash = Objects.requireNonNull(passwordEncoder.encode(temporaryPassword));
        int newVersion = existing.credentialsVersion() + 1;
        Instant now = serverTime.now();
        repository.resetTemporaryPassword(userId, passwordHash, newVersion, now);

        String fromStatus = existing.mustChangePassword() ? "TEMPORARY_PASSWORD" : "ACTIVE";
        auditLogWriter.record(new AuditEvent(
                "RESET_TEMPORARY_PASSWORD",
                "ACCOUNT",
                userId,
                fromStatus,
                "TEMPORARY_PASSWORD",
                null,
                "{\"credentialsVersion\":" + newVersion + ",\"mustChangePassword\":true}"));

        return new PasswordResetResult(userId, existing.username(), temporaryPassword);
    }

    private static String accountStatus(boolean enabled, boolean mustChangePassword) {
        if (!enabled) {
            return "LOCKED";
        }
        return mustChangePassword ? "TEMPORARY_PASSWORD" : "ACTIVE";
    }

    private static @Nullable UserType parseUserType(@Nullable String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return UserType.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static String trim(@Nullable String value) {
        return value == null ? "" : value.trim();
    }

    private static boolean hasControlChars(String value) {
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c < 0x20 || c == 0x7F) {
                return true;
            }
        }
        return false;
    }
}
