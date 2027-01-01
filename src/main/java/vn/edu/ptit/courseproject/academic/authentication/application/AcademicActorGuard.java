package vn.edu.ptit.courseproject.academic.authentication.application;

import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Conditional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.audit.application.SystemAuditContext;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import vn.edu.ptit.courseproject.academic.authentication.domain.AcademicPrincipal;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.authentication.domain.AuthAccountRepository;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.lecturer.domain.LecturerAllocationRepository;
import vn.edu.ptit.courseproject.registration.contracts.query.EnrollmentQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;

/**
 * Kiểm tra tập trung tính hợp lệ của actor hiện hành (enabled, không ở trạng thái mật khẩu tạm,
 * khớp credentials_version trong phiên) và phạm vi truy cập theo lớp học phần cho các Contract Query
 * cũng như tầng web của Module 3.
 */
@NullMarked
@Component
@Conditional(AcademicDatabaseCondition.class)
public class AcademicActorGuard {
    private final AuthAccountRepository authAccountRepository;
    private final LecturerAllocationRepository lecturerAllocationRepository;
    private final CurrentUser currentUser;
    private final ObjectProvider<EnrollmentQuery> enrollmentQueryProvider;

    public AcademicActorGuard(
            AuthAccountRepository authAccountRepository,
            LecturerAllocationRepository lecturerAllocationRepository,
            CurrentUser currentUser,
            ObjectProvider<EnrollmentQuery> enrollmentQueryProvider) {
        this.authAccountRepository = Objects.requireNonNull(authAccountRepository, "authAccountRepository");
        this.lecturerAllocationRepository = Objects.requireNonNull(lecturerAllocationRepository, "lecturerAllocationRepository");
        this.currentUser = Objects.requireNonNull(currentUser, "currentUser");
        this.enrollmentQueryProvider = Objects.requireNonNull(enrollmentQueryProvider, "enrollmentQueryProvider");
    }

    @Transactional(readOnly = true)
    public AccountRecord requireActiveActor() {
        Long userId = currentUser.requireUserId();
        AccountRecord account = authAccountRepository.findByUserId(userId)
                .orElseThrow(() -> new ContractException(ErrorCode.ACCESS_DENIED));
        if (!account.enabled() || account.mustChangePassword()) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AcademicPrincipal principal
                && principal.credentialsVersion() != account.credentialsVersion()) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        return account;
    }

    @Transactional(readOnly = true)
    public void requireActiveActorOrSystem() {
        if (currentUser.userId().isEmpty() && SystemAuditContext.current().isPresent()) {
            return;
        }
        requireActiveActor();
    }

    @Transactional(readOnly = true)
    public void requireClassScope(Long classId) {
        requireClassScope(classId, false);
    }

    // Historical project access does not grant access to the live class rubric.
    @Transactional(readOnly = true)
    public void requireRubricScope(Long classId) {
        requireClassScope(classId, true);
    }

    public boolean hasActiveAllocation(Long classId, Long lecturerId) {
        return lecturerAllocationRepository.findByClassIdAndLecturerId(classId, lecturerId)
                .filter(allocation -> allocation.isActive() && allocation.accountEnabled()).isPresent();
    }

    public boolean isRegistrationOpeningTask(Long classId) {
        return currentUser.userId().isEmpty() && SystemAuditContext.opening(classId);
    }

    private void requireClassScope(Long classId, boolean activeAllocationRequired) {
        Objects.requireNonNull(classId, "classId");
        if (!activeAllocationRequired && isRegistrationOpeningTask(classId)) {
            return;
        }
        AccountRecord actor = requireActiveActor();
        if (actor.userType() == UserType.ADMIN) {
            return;
        }
        if (actor.userType() == UserType.LECTURER) {
            boolean allowed = activeAllocationRequired
                    ? hasActiveAllocation(classId, actor.userId())
                    : lecturerAllocationRepository.findByClassIdAndLecturerId(classId, actor.userId()).isPresent();
            if (allowed) {
                return;
            }
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        if (actor.userType() == UserType.STUDENT) {
            if (isStudentInScope(classId, actor.userId())) {
                return;
            }
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        throw new ContractException(ErrorCode.ACCESS_DENIED);
    }

    public java.util.List<Long> myClassIds() {
        var query = enrollmentQueryProvider.getIfAvailable();
        if (query == null) throw new ContractException(ErrorCode.INVALID_STATE);
        return query.getMyClassIds();
    }

    public boolean isStudentInScope(Long classId, Long studentId) {
        EnrollmentQuery enrollmentQuery = enrollmentQueryProvider.getIfAvailable();
        if (enrollmentQuery == null) {
            return false;
        }
        try {
            return enrollmentQuery.isInScope(classId, studentId);
        } catch (ContractException ex) {
            if (ex.code() == ErrorCode.ACCESS_DENIED || ex.code() == ErrorCode.RESOURCE_NOT_FOUND) {
                return false;
            }
            throw ex;
        }
    }
}
