package vn.edu.ptit.courseproject.academic.courseclass.application;

import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.account.domain.AccountManagementRepository;
import vn.edu.ptit.courseproject.academic.account.domain.ManagedAccount;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassInfo;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassPlan;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassState;
import vn.edu.ptit.courseproject.academic.contracts.dto.RegistrationPolicy;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassDetail;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassRepository;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;

@NullMarked
@Service
@Conditional(AcademicDatabaseCondition.class)
public class DatabaseClassQuery implements ClassQuery {
    private final CourseClassRepository repository;
    private final AccountManagementRepository accountRepository;
    private final CurrentUser currentUser;

    public DatabaseClassQuery(
            CourseClassRepository repository,
            AccountManagementRepository accountRepository,
            CurrentUser currentUser) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.accountRepository = Objects.requireNonNull(accountRepository, "accountRepository");
        this.currentUser = Objects.requireNonNull(currentUser, "currentUser");
    }

    @Override
    @Transactional(readOnly = true)
    public ClassInfo getClassInfo(Long classId) {
        return loadDetail(classId).toClassInfo();
    }

    @Override
    @Transactional(readOnly = true)
    public RegistrationPolicy getRegistrationPolicy(Long classId) {
        return loadDetail(classId).toRegistrationPolicy();
    }

    @Override
    @Transactional(readOnly = true)
    public ClassPlan getClassPlan(Long classId) {
        return loadDetail(classId).toClassPlan();
    }

    @Override
    @Transactional(readOnly = true)
    public ClassState getClassState(Long classId) {
        return loadDetail(classId).toClassState();
    }

    private CourseClassDetail loadDetail(Long classId) {
        Objects.requireNonNull(classId, "classId");
        requireAuthenticatedActor();
        return repository.findDetailById(classId)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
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
}
