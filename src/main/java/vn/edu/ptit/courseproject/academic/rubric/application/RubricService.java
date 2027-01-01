package vn.edu.ptit.courseproject.academic.rubric.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.account.application.dto.FieldValidationException;
import vn.edu.ptit.courseproject.academic.audit.application.DatabaseAuditLogWriter;
import vn.edu.ptit.courseproject.academic.authentication.application.AcademicActorGuard;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.contracts.dto.AuditEvent;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.academic.contracts.dto.CriterionCode;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassDetail;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassRepository;
import vn.edu.ptit.courseproject.academic.lecturer.domain.LecturerAllocationRepository;
import vn.edu.ptit.courseproject.academic.rubric.application.dto.ConfigureRubricCommand;
import vn.edu.ptit.courseproject.academic.rubric.application.dto.RubricView;
import vn.edu.ptit.courseproject.academic.rubric.domain.RubricCriterionRecord;
import vn.edu.ptit.courseproject.academic.rubric.domain.RubricPolicy;
import vn.edu.ptit.courseproject.academic.rubric.domain.RubricRepository;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

@NullMarked
@Service
@Conditional(AcademicDatabaseCondition.class)
public class RubricService {
    private final RubricRepository rubricRepository;
    private final CourseClassRepository classRepository;
    private final LecturerAllocationRepository lecturerRepository;
    private final AcademicActorGuard actorGuard;
    private final ServerTime serverTime;
    private final DatabaseAuditLogWriter auditLogWriter;

    public RubricService(
            RubricRepository rubricRepository,
            CourseClassRepository classRepository,
            LecturerAllocationRepository lecturerRepository,
            AcademicActorGuard actorGuard,
            ServerTime serverTime,
            DatabaseAuditLogWriter auditLogWriter) {
        this.rubricRepository = Objects.requireNonNull(rubricRepository, "rubricRepository");
        this.classRepository = Objects.requireNonNull(classRepository, "classRepository");
        this.lecturerRepository = Objects.requireNonNull(lecturerRepository, "lecturerRepository");
        this.actorGuard = Objects.requireNonNull(actorGuard, "actorGuard");
        this.serverTime = Objects.requireNonNull(serverTime, "serverTime");
        this.auditLogWriter = Objects.requireNonNull(auditLogWriter, "auditLogWriter");
    }

    @Transactional(readOnly = true)
    public AccountRecord requireActiveAccount() {
        return actorGuard.requireActiveActor();
    }

    /** UC-070 & AT13.4 & AT18.9: Xem bộ tiêu chí theo phạm vi lớp (kiểm tra phạm vi trước 404). */
    @Transactional(readOnly = true)
    public RubricView viewRubric(Long classId) {
        AccountRecord actor = requireActiveAccount();
        actorGuard.requireRubricScope(classId);
        CourseClassDetail detail = classRepository.findDetailById(classId)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
        List<RubricCriterionRecord> records = rubricRepository.findByClassId(classId);
        boolean isCoordinator = actor.userType() == UserType.LECTURER
                && lecturerRepository.isCurrentCoordinator(classId, actor.userId());
        boolean editable = isCoordinator && !detail.isPolicyLocked();
        return new RubricView(
                detail,
                records.stream().map(RubricCriterionRecord::toContract).toList(),
                detail.rubricLockedAt(),
                editable);
    }

    /** Kiểm tra quyền sửa trọng số trước khi kiểm tra nhập liệu (AT13.4). */
    @Transactional(readOnly = true)
    public AccountRecord requireCoordinatorForEdit(Long classId) {
        AccountRecord actor = requireActiveAccount();
        if (actor.userType() != UserType.LECTURER
                || !lecturerRepository.isCurrentCoordinator(classId, actor.userId())) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        return actor;
    }

    /** UC-037, AT10.1, AT18.2, AT13.4: Cấu hình 3 trọng số Tiến độ/Sản phẩm/Báo cáo tổng 100%. */
    @Transactional
    public void configureRubric(Long classId, ConfigureRubricCommand command) {
        requireCoordinatorForEdit(classId);
        CourseClassDetail detail = classRepository.findDetailByIdForUpdate(classId)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
        // A coordinator reassignment may have committed while this transaction waited for the class lock.
        requireCoordinatorForEdit(classId);
        if (detail.status() == ClassStatus.CLOSED
                || detail.registrationActualOpenAt() != null
                || detail.rubricLockedAt() != null) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }

        Map<String, String> errors = RubricPolicy.validateWeights(
                command.progressWeight(), command.productWeight(), command.reportWeight());
        if (!errors.isEmpty()) {
            throw new FieldValidationException(errors);
        }

        BigDecimal progress = Objects.requireNonNull(command.progressWeight());
        BigDecimal product = Objects.requireNonNull(command.productWeight());
        BigDecimal report = Objects.requireNonNull(command.reportWeight());
        Instant now = serverTime.now();

        rubricRepository.upsertCriterion(classId, CriterionCode.PROGRESS,
                RubricPolicy.defaultName(CriterionCode.PROGRESS), progress, now);
        rubricRepository.upsertCriterion(classId, CriterionCode.PRODUCT,
                RubricPolicy.defaultName(CriterionCode.PRODUCT), product, now);
        rubricRepository.upsertCriterion(classId, CriterionCode.REPORT,
                RubricPolicy.defaultName(CriterionCode.REPORT), report, now);

        String details = "{\"progress\":" + progress.toPlainString()
                + ",\"product\":" + product.toPlainString()
                + ",\"report\":" + report.toPlainString() + "}";
        auditLogWriter.record(new AuditEvent(
                "CONFIGURE_RUBRIC",
                "COURSE_CLASS",
                classId,
                detail.status().name(),
                detail.status().name(),
                null,
                details));
    }
}
