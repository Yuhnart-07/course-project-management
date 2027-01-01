package vn.edu.ptit.courseproject.academic.courseclass.application;

import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import vn.edu.ptit.courseproject.academic.authentication.application.AcademicActorGuard;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassInfo;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassPlan;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassState;
import vn.edu.ptit.courseproject.academic.contracts.dto.RegistrationPolicy;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassDetail;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassRepository;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;

@NullMarked
@Service
@Conditional(AcademicDatabaseCondition.class)
public class DatabaseClassQuery implements ClassQuery {
    private final CourseClassRepository repository;
    private final AcademicActorGuard actorGuard;

    public DatabaseClassQuery(
            CourseClassRepository repository,
            AcademicActorGuard actorGuard) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.actorGuard = Objects.requireNonNull(actorGuard, "actorGuard");
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.List<Long> listAdminClassIds() {
        if (actorGuard.requireActiveActor().userType() != vn.edu.ptit.courseproject.academic.contracts.dto.UserType.ADMIN)
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        return repository.findAllSummaries().stream()
                .sorted(java.util.Comparator.comparing(c -> c.code())).map(c -> c.id()).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ClassInfo getClassInfo(Long classId) {
        return loadDetail(classId, false).toClassInfo();
    }

    @Override
    @Transactional(readOnly = true)
    public RegistrationPolicy getRegistrationPolicy(Long classId) {
        return loadDetail(classId, false).toRegistrationPolicy();
    }

    @Override
    @Transactional(readOnly = true)
    public ClassPlan getClassPlan(Long classId) {
        return loadDetail(classId, false).toClassPlan();
    }

    @Override
    @Transactional
    public ClassState getClassState(Long classId) {
        boolean lock = !TransactionSynchronizationManager.isCurrentTransactionReadOnly();
        return loadDetail(classId, lock).toClassState();
    }

    @Override
    public boolean isRegistrationOpeningTask(Long classId) {
        return actorGuard.isRegistrationOpeningTask(classId);
    }

    private CourseClassDetail loadDetail(Long classId, boolean forUpdate) {
        Objects.requireNonNull(classId, "classId");
        actorGuard.requireClassScope(classId);
        var found = forUpdate ? repository.findDetailByIdForUpdate(classId) : repository.findDetailById(classId);
        return found.orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
    }
}
