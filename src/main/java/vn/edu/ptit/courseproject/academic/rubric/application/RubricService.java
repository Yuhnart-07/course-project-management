package vn.edu.ptit.courseproject.academic.rubric.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.account.application.dto.FieldValidationException;
import vn.edu.ptit.courseproject.academic.audit.application.DatabaseAuditLogWriter;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.authentication.domain.AuthAccountRepository;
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
import vn.edu.ptit.courseproject.registration.contracts.query.EnrollmentQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

@NullMarked
@Service
@Conditional(AcademicDatabaseCondition.class)
public class RubricService {
    private final RubricRepository rubricRepository;
    private final CourseClassRepository classRepository;
    private final LecturerAllocationRepository lecturerRepository;
    private final AuthAccountRepository authAccountRepository;
    private final CurrentUser currentUser;
    private final ServerTime serverTime;
    private final DatabaseAuditLogWriter auditLogWriter;
    private final ObjectProvider<EnrollmentQuery> enrollmentQueryProvider;

    public RubricService(
            RubricRepository rubricRepository,
            CourseClassRepository classRepository,
            LecturerAllocationRepository lecturerRepository,
            AuthAccountRepository authAccountRepository,
            CurrentUser currentUser,
            ServerTime serverTime,
            DatabaseAuditLogWriter auditLogWriter,
            ObjectProvider<EnrollmentQuery> enrollmentQueryProvider) {
        this.rubricRepository = Objects.requireNonNull(rubricRepository, "rubricRepository");
        this.classRepository = Objects.requireNonNull(classRepository, "classRepository");
        this.lecturerRepository = Objects.requireNonNull(lecturerRepository, "lecturerRepository");
        this.authAccountRepository = Objects.requireNonNull(authAccountRepository, "authAccountRepository");
        this.currentUser = Objects.requireNonNull(currentUser, "currentUser");
        this.serverTime = Objects.requireNonNull(serverTime, "serverTime");
        this.auditLogWriter = Objects.requireNonNull(auditLogWriter, "auditLogWriter");
        this.enrollmentQueryProvider = Objects.requireNonNull(enrollmentQueryProvider, "enrollmentQueryProvider");
    }

    @Transactional(readOnly = true)
    public AccountRecord requireActiveAccount() {
        Long userId = currentUser.requireUserId();
        AccountRecord account = authAccountRepository.findByUserId(userId)
                .orElseThrow(() -> new ContractException(ErrorCode.ACCESS_DENIED));
        if (!account.enabled() || account.mustChangePassword()) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        return account;
    }

    /** UC-070 & AT13.4 & AT18.9: Xem bộ tiêu chí theo phạm vi lớp. */
    @Transactional(readOnly = true)
    public RubricView viewRubric(Long classId) {
        AccountRecord actor = requireActiveAccount();
        CourseClassDetail detail = classRepository.findDetailById(classId)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
        if (!canViewClassRubric(actor, classId)) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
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

    private boolean canViewClassRubric(AccountRecord actor, Long classId) {
        if (actor.userType() == UserType.ADMIN) {
            return true;
        }
        if (actor.userType() == UserType.LECTURER) {
            return lecturerRepository.isCurrentCoordinator(classId, actor.userId())
                    || lecturerRepository.findByClassIdAndLecturerId(classId, actor.userId())
                            .map(r -> r.isActive())
                            .orElse(false);
        }
        EnrollmentQuery enrollmentQuery = enrollmentQueryProvider.getIfAvailable();
        return enrollmentQuery != null && enrollmentQuery.isInScope(classId, actor.userId());
    }
}
