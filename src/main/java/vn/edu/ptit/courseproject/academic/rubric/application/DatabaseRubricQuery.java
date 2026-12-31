package vn.edu.ptit.courseproject.academic.rubric.application;

import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.authentication.application.AcademicActorGuard;
import vn.edu.ptit.courseproject.academic.contracts.dto.Rubric;
import vn.edu.ptit.courseproject.academic.contracts.query.RubricQuery;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassDetail;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassRepository;
import vn.edu.ptit.courseproject.academic.rubric.domain.RubricCriterionRecord;
import vn.edu.ptit.courseproject.academic.rubric.domain.RubricPolicy;
import vn.edu.ptit.courseproject.academic.rubric.domain.RubricRepository;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;

@NullMarked
@Service
@Conditional(AcademicDatabaseCondition.class)
public class DatabaseRubricQuery implements RubricQuery {
    private final RubricRepository rubricRepository;
    private final CourseClassRepository classRepository;
    private final AcademicActorGuard actorGuard;

    public DatabaseRubricQuery(
            RubricRepository rubricRepository,
            CourseClassRepository classRepository,
            AcademicActorGuard actorGuard) {
        this.rubricRepository = Objects.requireNonNull(rubricRepository, "rubricRepository");
        this.classRepository = Objects.requireNonNull(classRepository, "classRepository");
        this.actorGuard = Objects.requireNonNull(actorGuard, "actorGuard");
    }

    @Override
    @Transactional(readOnly = true)
    public Rubric getRubric(Long classId) {
        Objects.requireNonNull(classId, "classId");
        actorGuard.requireClassScope(classId);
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
        actorGuard.requireClassScope(classId);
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
}
