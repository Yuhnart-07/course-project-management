package vn.edu.ptit.courseproject.academic.lecturer.application;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.jspecify.annotations.NullMarked;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.account.domain.AccountManagementRepository;
import vn.edu.ptit.courseproject.academic.account.domain.ManagedAccount;
import vn.edu.ptit.courseproject.academic.contracts.dto.Eligibility;
import vn.edu.ptit.courseproject.academic.contracts.dto.LecturerSummary;
import vn.edu.ptit.courseproject.academic.contracts.query.LecturerQuery;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassRepository;
import vn.edu.ptit.courseproject.academic.lecturer.domain.ClassLecturerRecord;
import vn.edu.ptit.courseproject.academic.lecturer.domain.LecturerAllocationRepository;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;

@NullMarked
@Service
@Conditional(AcademicDatabaseCondition.class)
public class DatabaseLecturerQuery implements LecturerQuery {
    private static final int DEFAULT_QUOTA = 10;

    private final LecturerAllocationRepository repository;
    private final CourseClassRepository courseClassRepository;
    private final AccountManagementRepository accountRepository;
    private final CurrentUser currentUser;

    public DatabaseLecturerQuery(
            LecturerAllocationRepository repository,
            CourseClassRepository courseClassRepository,
            AccountManagementRepository accountRepository,
            CurrentUser currentUser) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.courseClassRepository = Objects.requireNonNull(courseClassRepository, "courseClassRepository");
        this.accountRepository = Objects.requireNonNull(accountRepository, "accountRepository");
        this.currentUser = Objects.requireNonNull(currentUser, "currentUser");
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<LecturerSummary> getCoordinator(Long classId) {
        Objects.requireNonNull(classId, "classId");
        requireAuthenticatedActor();
        requireClassExists(classId);
        return repository.findCurrentCoordinator(classId).map(ClassLecturerRecord::toSummary);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LecturerSummary> getClassLecturers(Long classId) {
        Objects.requireNonNull(classId, "classId");
        requireAuthenticatedActor();
        requireClassExists(classId);
        return repository.findByClassId(classId).stream()
                .map(ClassLecturerRecord::toSummary)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Eligibility getLecturerEligibility(Long classId, Long lecturerId) {
        Objects.requireNonNull(classId, "classId");
        Objects.requireNonNull(lecturerId, "lecturerId");
        requireAuthenticatedActor();
        requireClassExists(classId);
        Optional<ClassLecturerRecord> record = repository.findByClassIdAndLecturerId(classId, lecturerId);
        if (record.isPresent()) {
            return record.get().toEligibility();
        }
        boolean enabled = accountRepository.findById(lecturerId).map(ManagedAccount::enabled).orElse(false);
        return new Eligibility(false, enabled, DEFAULT_QUOTA);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isCurrentCoordinator(Long classId, Long lecturerId) {
        Objects.requireNonNull(classId, "classId");
        Objects.requireNonNull(lecturerId, "lecturerId");
        requireAuthenticatedActor();
        requireClassExists(classId);
        return repository.isCurrentCoordinator(classId, lecturerId);
    }

    private void requireAuthenticatedActor() {
        Long actorId = currentUser.requireUserId();
        boolean active = accountRepository.findById(actorId)
                .map(ManagedAccount::enabled)
                .orElse(false);
        if (!active) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
    }

    private void requireClassExists(Long classId) {
        if (courseClassRepository.findById(classId).isEmpty()) {
            throw new ContractException(ErrorCode.RESOURCE_NOT_FOUND);
        }
    }
}
