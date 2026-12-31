package vn.edu.ptit.courseproject.academic.lecturer.application;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.jspecify.annotations.NullMarked;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.account.application.AccountManagementService;
import vn.edu.ptit.courseproject.academic.account.domain.AccountManagementRepository;
import vn.edu.ptit.courseproject.academic.account.domain.ManagedAccount;
import vn.edu.ptit.courseproject.academic.audit.application.DatabaseAuditLogWriter;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.contracts.dto.AuditEvent;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassRepository;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassSummary;
import vn.edu.ptit.courseproject.academic.lecturer.application.dto.ClassCoordinationItem;
import vn.edu.ptit.courseproject.academic.lecturer.application.dto.ClassLecturerOverview;
import vn.edu.ptit.courseproject.academic.lecturer.domain.ClassLecturerRecord;
import vn.edu.ptit.courseproject.academic.lecturer.domain.CoordinatorAssignmentRecord;
import vn.edu.ptit.courseproject.academic.lecturer.domain.LecturerAllocationRepository;
import vn.edu.ptit.courseproject.registration.contracts.dto.CapacitySummary;
import vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

@NullMarked
@Service
@Conditional(AcademicDatabaseCondition.class)
public class LecturerAllocationService {
    private static final int QUOTA_PER_LECTURER = 10;

    private final LecturerAllocationRepository repository;
    private final CourseClassRepository courseClassRepository;
    private final AccountManagementRepository accountRepository;
    private final AccountManagementService accountService;
    private final ServerTime serverTime;
    private final DatabaseAuditLogWriter auditLogWriter;
    private final ObjectProvider<AssignmentQuery> assignmentQueryProvider;

    public LecturerAllocationService(
            LecturerAllocationRepository repository,
            CourseClassRepository courseClassRepository,
            AccountManagementRepository accountRepository,
            AccountManagementService accountService,
            ServerTime serverTime,
            DatabaseAuditLogWriter auditLogWriter,
            ObjectProvider<AssignmentQuery> assignmentQueryProvider) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.courseClassRepository = Objects.requireNonNull(courseClassRepository, "courseClassRepository");
        this.accountRepository = Objects.requireNonNull(accountRepository, "accountRepository");
        this.accountService = Objects.requireNonNull(accountService, "accountService");
        this.serverTime = Objects.requireNonNull(serverTime, "serverTime");
        this.auditLogWriter = Objects.requireNonNull(auditLogWriter, "auditLogWriter");
        this.assignmentQueryProvider = Objects.requireNonNull(assignmentQueryProvider, "assignmentQueryProvider");
    }

    @Transactional(readOnly = true)
    public AccountRecord requireAdmin() {
        return accountService.requireAdmin();
    }

    @Transactional(readOnly = true)
    public ClassLecturerOverview getClassOverview(Long classId) {
        requireAdmin();
        CourseClassSummary courseClass = courseClassRepository.findById(classId)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
        List<ClassLecturerRecord> lecturers = repository.findByClassId(classId);
        List<CoordinatorAssignmentRecord> history = repository.findCoordinatorHistory(classId);
        var available = courseClass.status() == ClassStatus.CLOSED
                ? List.<vn.edu.ptit.courseproject.academic.lecturer.domain.LecturerOption>of()
                : repository.findEnabledLecturersNotActiveInClass(classId);
        int activeCount = (int) lecturers.stream().filter(l -> l.isActive() && l.accountEnabled()).count();
        Optional<CapacitySummary> capacity = fetchCapacitySummary(classId);
        return new ClassLecturerOverview(
                courseClass,
                lecturers,
                history,
                available,
                activeCount,
                activeCount * QUOTA_PER_LECTURER,
                capacity);
    }

    @Transactional(readOnly = true)
    public List<ClassCoordinationItem> listCoordinationOverview() {
        requireAdmin();
        List<CourseClassSummary> classes = courseClassRepository.findAllActiveOrPreparing();
        List<ClassCoordinationItem> items = new ArrayList<>();
        for (CourseClassSummary courseClass : classes) {
            List<ClassLecturerRecord> lecturers = repository.findByClassId(courseClass.id());
            int activeCount = (int) lecturers.stream().filter(l -> l.isActive() && l.accountEnabled()).count();
            items.add(new ClassCoordinationItem(
                    courseClass,
                    activeCount,
                    activeCount * QUOTA_PER_LECTURER,
                    fetchCapacitySummary(courseClass.id())));
        }
        return items;
    }

    @Transactional
    public void addLecturerToClass(Long classId, Long lecturerId) {
        requireAdmin();
        CourseClassSummary courseClass = courseClassRepository.findByIdForUpdate(classId)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
        if (courseClass.status() == ClassStatus.CLOSED) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }

        ManagedAccount lecturer = accountRepository.findById(lecturerId)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
        if (lecturer.userType() != UserType.LECTURER || !lecturer.enabled()) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }

        Optional<ClassLecturerRecord> existing = repository.findByClassIdAndLecturerId(classId, lecturerId);
        if (existing.isPresent() && existing.get().isActive()) {
            return;
        }

        Instant now = serverTime.now();
        repository.upsertClassLecturer(classId, lecturerId, true, now);
        auditLogWriter.record(new AuditEvent(
                "ADD_CLASS_LECTURER",
                "COURSE_CLASS",
                classId,
                courseClass.status().name(),
                courseClass.status().name(),
                null,
                "{\"lecturerId\":" + lecturerId + ",\"maxSupervisedGroups\":10}"));
    }

    @Transactional
    public void deactivateLecturerFromClass(Long classId, Long lecturerId) {
        requireAdmin();
        CourseClassSummary courseClass = courseClassRepository.findByIdForUpdate(classId)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
        if (courseClass.status() == ClassStatus.CLOSED) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }

        ClassLecturerRecord existing = repository.findByClassIdAndLecturerId(classId, lecturerId)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
        if (!existing.isActive()) {
            return;
        }
        if (existing.currentCoordinator()) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }

        Instant now = serverTime.now();
        repository.setClassLecturerActive(classId, lecturerId, false, now);
        auditLogWriter.record(new AuditEvent(
                "DEACTIVATE_CLASS_LECTURER",
                "COURSE_CLASS",
                classId,
                courseClass.status().name(),
                courseClass.status().name(),
                null,
                "{\"lecturerId\":" + lecturerId + "}"));
    }

    /**
     * UC-011 / BR22: Chỉ định hoặc thay Giảng viên phụ trách lớp trong cùng một giao dịch.
     * Bảo đảm tối đa một phân công phụ trách hiệu lực và bảo toàn toàn bộ phân công hướng dẫn hiện có.
     */
    @Transactional
    public void assignCoordinator(Long classId, Long lecturerId) {
        AccountRecord admin = requireAdmin();
        CourseClassSummary courseClass = courseClassRepository.findByIdForUpdate(classId)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
        if (courseClass.status() == ClassStatus.CLOSED) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }

        ClassLecturerRecord target = repository.findByClassIdAndLecturerId(classId, lecturerId)
                .orElseThrow(() -> new ContractException(ErrorCode.INVALID_STATE));
        if (!target.isActive() || !target.accountEnabled()) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }

        Optional<CoordinatorAssignmentRecord> current = repository.findCurrentCoordinatorAssignment(classId);
        if (current.isPresent() && current.get().lecturerId().equals(lecturerId)) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }

        Instant now = serverTime.now();
        Long previousLecturerId = null;
        if (current.isPresent()) {
            previousLecturerId = current.get().lecturerId();
            repository.endCoordinatorAssignment(current.get().id(), now);
        }
        repository.insertCoordinatorAssignment(classId, lecturerId, admin.userId(), now);

        String action = previousLecturerId == null ? "ASSIGN_COORDINATOR" : "CHANGE_COORDINATOR";
        String details = "{\"previousLecturerId\":" + (previousLecturerId == null ? "null" : previousLecturerId)
                + ",\"newLecturerId\":" + lecturerId + "}";
        auditLogWriter.record(new AuditEvent(
                action,
                "COURSE_CLASS",
                classId,
                courseClass.status().name(),
                courseClass.status().name(),
                null,
                details));
    }

    private Optional<CapacitySummary> fetchCapacitySummary(Long classId) {
        AssignmentQuery query = assignmentQueryProvider.getIfAvailable();
        if (query == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(query.getCapacitySummary(classId));
        } catch (UnsupportedOperationException | ContractException ignored) {
            return Optional.empty();
        }
    }
}
