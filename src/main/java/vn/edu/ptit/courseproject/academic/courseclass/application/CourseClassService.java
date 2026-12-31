package vn.edu.ptit.courseproject.academic.courseclass.application;

import java.time.Instant;
import java.util.LinkedHashMap;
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
import vn.edu.ptit.courseproject.academic.audit.application.DatabaseAuditLogWriter;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.contracts.dto.AuditEvent;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.academic.course.domain.Course;
import vn.edu.ptit.courseproject.academic.course.domain.CourseRepository;
import vn.edu.ptit.courseproject.academic.courseclass.application.dto.CourseClassCommand;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassRepository;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassSummary;
import vn.edu.ptit.courseproject.academic.semester.domain.SemesterRepository;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.pagination.PageRequest;
import vn.edu.ptit.courseproject.shared.pagination.PageResult;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

@NullMarked
@Service
@Conditional(AcademicDatabaseCondition.class)
public class CourseClassService {
    private static final int MAX_CODE = 50;

    private final CourseClassRepository repository;
    private final CourseRepository courseRepository;
    private final SemesterRepository semesterRepository;
    private final AccountManagementService accountService;
    private final ServerTime serverTime;
    private final DatabaseAuditLogWriter auditLogWriter;

    public CourseClassService(
            CourseClassRepository repository,
            CourseRepository courseRepository,
            SemesterRepository semesterRepository,
            AccountManagementService accountService,
            ServerTime serverTime,
            DatabaseAuditLogWriter auditLogWriter) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.courseRepository = Objects.requireNonNull(courseRepository, "courseRepository");
        this.semesterRepository = Objects.requireNonNull(semesterRepository, "semesterRepository");
        this.accountService = Objects.requireNonNull(accountService, "accountService");
        this.serverTime = Objects.requireNonNull(serverTime, "serverTime");
        this.auditLogWriter = Objects.requireNonNull(auditLogWriter, "auditLogWriter");
    }

    @Transactional(readOnly = true)
    public AccountRecord requireAdmin() {
        return accountService.requireAdmin();
    }

    @Transactional(readOnly = true)
    public PageResult<CourseClassSummary> list(@Nullable Long semesterId, PageRequest page) {
        requireAdmin();
        long total = repository.count(semesterId);
        var items = repository.findPage(semesterId, page.size(), page.page() * page.size());
        return new PageResult<>(items, total);
    }

    @Transactional(readOnly = true)
    public CourseClassSummary get(Long id) {
        requireAdmin();
        return repository.findById(id)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
    }

    @Transactional
    public Long create(CourseClassCommand command) {
        requireAdmin();
        Map<String, String> errors = new LinkedHashMap<>();

        String code = command.code() == null ? "" : command.code().trim();
        if (code.isEmpty()) {
            errors.put("code", "Vui lòng nhập mã lớp học phần.");
        } else if (code.length() > MAX_CODE) {
            errors.put("code", "Mã lớp học phần tối đa 50 ký tự.");
        } else if (repository.existsByCode(code, null)) {
            errors.put("code", "Mã lớp học phần đã tồn tại.");
        }

        if (command.courseId() == null) {
            errors.put("courseId", "Vui lòng chọn môn học.");
        } else {
            Course course = courseRepository.findById(command.courseId()).orElse(null);
            if (course == null || !course.active()) {
                errors.put("courseId", "Môn học không tồn tại hoặc đã ngừng sử dụng.");
            }
        }

        if (command.semesterId() == null) {
            errors.put("semesterId", "Vui lòng chọn học kỳ.");
        } else if (semesterRepository.findById(command.semesterId()).isEmpty()) {
            errors.put("semesterId", "Học kỳ không tồn tại.");
        }

        if (!errors.isEmpty()) {
            throw new FieldValidationException(errors);
        }

        Instant now = serverTime.now();
        Long id = repository.insert(code, Objects.requireNonNull(command.courseId()),
                Objects.requireNonNull(command.semesterId()), now);

        String details = "{\"code\":\"" + escapeJson(code)
                + "\",\"courseId\":" + command.courseId()
                + ",\"semesterId\":" + command.semesterId() + "}";
        auditLogWriter.record(new AuditEvent(
                "CREATE_CLASS",
                "COURSE_CLASS",
                id,
                null,
                ClassStatus.PREPARING.name(),
                null,
                details));
        return id;
    }

    @Transactional
    public void update(Long id, CourseClassCommand command) {
        requireAdmin();
        CourseClassSummary existing = repository.findByIdForUpdate(id)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
        if (existing.status() == ClassStatus.CLOSED) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }

        Map<String, String> errors = new LinkedHashMap<>();
        String code = command.code() == null ? "" : command.code().trim();
        if (code.isEmpty()) {
            errors.put("code", "Vui lòng nhập mã lớp học phần.");
        } else if (code.length() > MAX_CODE) {
            errors.put("code", "Mã lớp học phần tối đa 50 ký tự.");
        } else if (repository.existsByCode(code, id)) {
            errors.put("code", "Mã lớp học phần đã tồn tại.");
        }

        Long targetCourseId = existing.courseId();
        Long targetSemesterId = existing.semesterId();
        if (existing.status() == ClassStatus.PREPARING) {
            if (command.courseId() == null) {
                errors.put("courseId", "Vui lòng chọn môn học.");
            } else {
                Course course = courseRepository.findById(command.courseId()).orElse(null);
                boolean unchanged = command.courseId().equals(existing.courseId());
                if (course == null || (!unchanged && !course.active())) {
                    errors.put("courseId", "Môn học không tồn tại hoặc đã ngừng sử dụng.");
                } else {
                    targetCourseId = command.courseId();
                }
            }
            if (command.semesterId() == null) {
                errors.put("semesterId", "Vui lòng chọn học kỳ.");
            } else if (semesterRepository.findById(command.semesterId()).isEmpty()) {
                errors.put("semesterId", "Học kỳ không tồn tại.");
            } else {
                targetSemesterId = command.semesterId();
            }
        }

        if (!errors.isEmpty()) {
            throw new FieldValidationException(errors);
        }

        Instant now = serverTime.now();
        repository.update(id, code, targetCourseId, targetSemesterId, now);

        String details = "{\"before\":{\"code\":\"" + escapeJson(existing.code())
                + "\",\"courseId\":" + existing.courseId()
                + ",\"semesterId\":" + existing.semesterId()
                + "},\"after\":{\"code\":\"" + escapeJson(code)
                + "\",\"courseId\":" + targetCourseId
                + ",\"semesterId\":" + targetSemesterId + "}}";
        auditLogWriter.record(new AuditEvent(
                "UPDATE_CLASS",
                "COURSE_CLASS",
                id,
                existing.status().name(),
                existing.status().name(),
                null,
                details));
    }

    private static String escapeJson(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
