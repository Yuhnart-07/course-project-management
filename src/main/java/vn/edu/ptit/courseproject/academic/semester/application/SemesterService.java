package vn.edu.ptit.courseproject.academic.semester.application;

import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.account.application.AccountManagementService;
import vn.edu.ptit.courseproject.academic.account.application.dto.FieldValidationException;
import vn.edu.ptit.courseproject.academic.audit.application.AcademicJson;
import vn.edu.ptit.courseproject.academic.audit.application.DatabaseAuditLogWriter;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.contracts.dto.AuditEvent;
import vn.edu.ptit.courseproject.academic.semester.application.dto.SemesterCommand;
import vn.edu.ptit.courseproject.academic.semester.domain.Semester;
import vn.edu.ptit.courseproject.academic.semester.domain.SemesterRepository;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.pagination.PageRequest;
import vn.edu.ptit.courseproject.shared.pagination.PageResult;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

@NullMarked
@Service
@Conditional(AcademicDatabaseCondition.class)
public class SemesterService {
    private static final int MAX_CODE = 30;
    private static final int MAX_NAME = 100;

    private final SemesterRepository repository;
    private final AccountManagementService accountService;
    private final ServerTime serverTime;
    private final DatabaseAuditLogWriter auditLogWriter;

    public SemesterService(
            SemesterRepository repository,
            AccountManagementService accountService,
            ServerTime serverTime,
            DatabaseAuditLogWriter auditLogWriter) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.accountService = Objects.requireNonNull(accountService, "accountService");
        this.serverTime = Objects.requireNonNull(serverTime, "serverTime");
        this.auditLogWriter = Objects.requireNonNull(auditLogWriter, "auditLogWriter");
    }

    @Transactional(readOnly = true)
    public AccountRecord requireAdmin() {
        return accountService.requireAdmin();
    }

    @Transactional(readOnly = true)
    public PageResult<Semester> list(PageRequest page) {
        requireAdmin();
        long total = repository.count();
        long offset = (long) page.page() * page.size();
        if (offset < 0 || offset > Integer.MAX_VALUE) {
            return new PageResult<>(List.of(), total);
        }
        var items = repository.findPage(page.size(), (int) offset);
        return new PageResult<>(items, total);
    }

    @Transactional(readOnly = true)
    public List<Semester> listAll() {
        requireAdmin();
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Semester get(Long id) {
        requireAdmin();
        return repository.findById(id)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
    }

    @Transactional
    public Long create(SemesterCommand command) {
        requireAdmin();
        ValidatedSemester valid = validate(command, null);
        Instant now = serverTime.now();
        Long id = repository.insert(valid.code(), valid.name(), valid.startsOn(), valid.endsOn(), now);
        auditLogWriter.record(new AuditEvent(
                "CREATE_SEMESTER",
                "SEMESTER",
                id,
                null,
                null,
                null,
                semesterJson(valid.code(), valid.name(), valid.startsOn(), valid.endsOn())));
        return id;
    }

    @Transactional
    public void update(Long id, SemesterCommand command) {
        requireAdmin();
        Semester existing = repository.findByIdForUpdate(id)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
        ValidatedSemester valid = validate(command, id);
        Instant now = serverTime.now();
        repository.update(id, valid.code(), valid.name(), valid.startsOn(), valid.endsOn(), now);
        String details = "{\"before\":" + semesterJson(existing.code(), existing.name(), existing.startsOn(), existing.endsOn())
                + ",\"after\":" + semesterJson(valid.code(), valid.name(), valid.startsOn(), valid.endsOn()) + "}";
        auditLogWriter.record(new AuditEvent("UPDATE_SEMESTER", "SEMESTER", id, null, null, null, details));
    }

    private static String semesterJson(String code, String name, LocalDate startsOn, LocalDate endsOn) {
        return "{\"code\":" + AcademicJson.quote(code)
                + ",\"name\":" + AcademicJson.quote(name)
                + ",\"startsOn\":" + AcademicJson.quote(startsOn.toString())
                + ",\"endsOn\":" + AcademicJson.quote(endsOn.toString()) + "}";
    }

    private ValidatedSemester validate(SemesterCommand command, @Nullable Long excludeId) {
        Map<String, String> errors = new LinkedHashMap<>();
        String code = command.code() == null ? "" : command.code().trim();
        if (code.isEmpty()) {
            errors.put("code", "Vui lòng nhập mã học kỳ.");
        } else if (code.length() > MAX_CODE) {
            errors.put("code", "Mã học kỳ tối đa 30 ký tự.");
        } else if (repository.existsByCode(code, excludeId)) {
            errors.put("code", "Mã học kỳ đã tồn tại.");
        }

        String name = command.name() == null ? "" : command.name().trim();
        if (name.isEmpty()) {
            errors.put("name", "Vui lòng nhập tên học kỳ.");
        } else if (name.length() > MAX_NAME) {
            errors.put("name", "Tên học kỳ tối đa 100 ký tự.");
        }

        LocalDate startsOn = command.startsOn();
        LocalDate endsOn = command.endsOn();
        if (startsOn == null) {
            errors.put("startsOn", "Vui lòng chọn ngày bắt đầu.");
        }
        if (endsOn == null) {
            errors.put("endsOn", "Vui lòng chọn ngày kết thúc.");
        }
        if (startsOn != null && endsOn != null && !startsOn.isBefore(endsOn)) {
            errors.put("endsOn", "Ngày kết thúc phải sau ngày bắt đầu.");
        }

        if (!errors.isEmpty()) {
            throw new FieldValidationException(errors);
        }
        return new ValidatedSemester(code, name, Objects.requireNonNull(startsOn), Objects.requireNonNull(endsOn));
    }

    private record ValidatedSemester(String code, String name, LocalDate startsOn, LocalDate endsOn) {
    }
}
