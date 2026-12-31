package vn.edu.ptit.courseproject.academic.course.application;

import java.time.Instant;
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
import vn.edu.ptit.courseproject.academic.course.application.dto.CourseCommand;
import vn.edu.ptit.courseproject.academic.course.domain.Course;
import vn.edu.ptit.courseproject.academic.course.domain.CourseRepository;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.pagination.PageRequest;
import vn.edu.ptit.courseproject.shared.pagination.PageResult;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

@NullMarked
@Service
@Conditional(AcademicDatabaseCondition.class)
public class CourseService {
    private static final int MAX_CODE = 30;
    private static final int MAX_NAME = 150;

    private final CourseRepository repository;
    private final AccountManagementService accountService;
    private final ServerTime serverTime;
    private final DatabaseAuditLogWriter auditLogWriter;

    public CourseService(
            CourseRepository repository,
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
    public PageResult<Course> list(PageRequest page) {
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
    public List<Course> listAllActive() {
        requireAdmin();
        return repository.findAllActive();
    }

    @Transactional(readOnly = true)
    public List<Course> listAll() {
        requireAdmin();
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Course get(Long id) {
        requireAdmin();
        return repository.findById(id)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
    }

    @Transactional
    public Long create(CourseCommand command) {
        requireAdmin();
        ValidatedCourse valid = validate(command, null);
        Instant now = serverTime.now();
        Long id = repository.insert(valid.code(), valid.name(), now);
        auditLogWriter.record(new AuditEvent(
                "CREATE_COURSE",
                "COURSE",
                id,
                null,
                "ACTIVE",
                null,
                "{\"code\":" + AcademicJson.quote(valid.code()) + ",\"name\":" + AcademicJson.quote(valid.name()) + "}"));
        return id;
    }

    @Transactional
    public void update(Long id, CourseCommand command) {
        requireAdmin();
        Course existing = repository.findByIdForUpdate(id)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
        ValidatedCourse valid = validate(command, id);
        Instant now = serverTime.now();
        repository.update(id, valid.code(), valid.name(), now);
        String details = "{\"before\":{\"code\":" + AcademicJson.quote(existing.code())
                + ",\"name\":" + AcademicJson.quote(existing.name())
                + "},\"after\":{\"code\":" + AcademicJson.quote(valid.code())
                + ",\"name\":" + AcademicJson.quote(valid.name()) + "}}";
        auditLogWriter.record(new AuditEvent(
                "UPDATE_COURSE",
                "COURSE",
                id,
                existing.active() ? "ACTIVE" : "INACTIVE",
                existing.active() ? "ACTIVE" : "INACTIVE",
                null,
                details));
    }

    @Transactional
    public void setActive(Long id, boolean active) {
        requireAdmin();
        Course existing = repository.findByIdForUpdate(id)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
        if (existing.active() == active) {
            return;
        }
        Instant now = serverTime.now();
        repository.updateActive(id, active, now);
        auditLogWriter.record(new AuditEvent(
                active ? "ACTIVATE_COURSE" : "DEACTIVATE_COURSE",
                "COURSE",
                id,
                existing.active() ? "ACTIVE" : "INACTIVE",
                active ? "ACTIVE" : "INACTIVE",
                null,
                null));
    }

    private ValidatedCourse validate(CourseCommand command, @Nullable Long excludeId) {
        Map<String, String> errors = new LinkedHashMap<>();
        String code = command.code() == null ? "" : command.code().trim();
        if (code.isEmpty()) {
            errors.put("code", "Vui lòng nhập mã môn học.");
        } else if (code.length() > MAX_CODE) {
            errors.put("code", "Mã môn học tối đa 30 ký tự.");
        } else if (repository.existsByCode(code, excludeId)) {
            errors.put("code", "Mã môn học đã tồn tại.");
        }

        String name = command.name() == null ? "" : command.name().trim();
        if (name.isEmpty()) {
            errors.put("name", "Vui lòng nhập tên môn học.");
        } else if (name.length() > MAX_NAME) {
            errors.put("name", "Tên môn học tối đa 150 ký tự.");
        }

        if (!errors.isEmpty()) {
            throw new FieldValidationException(errors);
        }
        return new ValidatedCourse(code, name);
    }

    private record ValidatedCourse(String code, String name) {
    }
}
