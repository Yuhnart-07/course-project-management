package vn.edu.ptit.courseproject.academic.rubric.application;

import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.account.domain.AccountManagementRepository;
import vn.edu.ptit.courseproject.academic.account.domain.ManagedAccount;
import vn.edu.ptit.courseproject.academic.contracts.dto.Rubric;
import vn.edu.ptit.courseproject.academic.contracts.query.RubricQuery;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassDetail;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassRepository;
import vn.edu.ptit.courseproject.academic.rubric.domain.RubricCriterionRecord;
import vn.edu.ptit.courseproject.academic.rubric.domain.RubricPolicy;
import vn.edu.ptit.courseproject.academic.rubric.domain.RubricRepository;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;

@NullMarked
@Service
@Conditional(AcademicDatabaseCondition.class)
public class DatabaseRubricQuery implements RubricQuery {
    private final RubricRepository rubricRepository;
    private final CourseClassRepository classRepository;
    private final AccountManagementRepository accountRepository;
    private final CurrentUser currentUser;

    public DatabaseRubricQuery(
            RubricRepository rubricRepository,
            CourseClassRepository classRepository,
            AccountManagementRepository accountRepository,
            CurrentUser currentUser) {
        this.rubricRepository = Objects.requireNonNull(rubricRepository, "rubricRepository");
        this.classRepository = Objects.requireNonNull(classRepository, "classRepository");
        this.accountRepository = Objects.requireNonNull(accountRepository, "accountRepository");
        this.currentUser = Objects.requireNonNull(currentUser, "currentUser");
    }

    @Override
    @Transactional(readOnly = true)
    public Rubric getRubric(Long classId) {
        Objects.requireNonNull(classId, "classId");
        requireAuthenticatedActor();
        CourseClassDetail detail = classRepository.findDetailById(classId)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
        List<RubricCriterionRecord> records = rubricRepository.findByClassId(classId);
        return new Rubric(
                classId,
                records.stream().map(RubricCriterionRecord::toContract).toList(),
                detail.rubricLockedAt());
    }

    @Override
    @Transactional(readOnly = true)
    public Rubric getLockedRubric(Long classId) {
        Objects.requireNonNull(classId, "classId");
        requireAuthenticatedActor();
        CourseClassDetail detail = classRepository.findDetailById(classId)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
        List<RubricCriterionRecord> records = rubricRepository.findByClassId(classId);
        if (detail.rubricLockedAt() == null || !RubricPolicy.isCompleteAndValid(records)) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        return new Rubric(
                classId,
                records.stream().map(RubricCriterionRecord::toContract).toList(),
                detail.rubricLockedAt());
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
