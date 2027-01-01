package vn.edu.ptit.courseproject.academic.courseclass.application;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.application.AcademicJson;
import vn.edu.ptit.courseproject.academic.audit.application.SystemAuditContext;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.account.application.AccountManagementService;
import vn.edu.ptit.courseproject.academic.account.application.dto.FieldValidationException;
import vn.edu.ptit.courseproject.academic.audit.application.DatabaseAuditLogWriter;
import vn.edu.ptit.courseproject.academic.authentication.application.AcademicActorGuard;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.contracts.dto.AuditEvent;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.courseclass.application.dto.ActivationResult;
import vn.edu.ptit.courseproject.academic.courseclass.application.dto.ClassPolicyCommand;
import vn.edu.ptit.courseproject.academic.courseclass.application.dto.LifecycleBlockException;
import vn.edu.ptit.courseproject.academic.courseclass.application.dto.OpenRegistrationResult;
import vn.edu.ptit.courseproject.academic.courseclass.application.dto.PlanAdjustmentCommand;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassDetail;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassRepository;
import vn.edu.ptit.courseproject.academic.courseclass.domain.GroupSizeFeasibility;
import vn.edu.ptit.courseproject.academic.lecturer.domain.LecturerAllocationRepository;
import vn.edu.ptit.courseproject.academic.rubric.domain.RubricCriterionRecord;
import vn.edu.ptit.courseproject.academic.rubric.domain.RubricPolicy;
import vn.edu.ptit.courseproject.academic.rubric.domain.RubricRepository;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradingSummary;
import vn.edu.ptit.courseproject.assessment.contracts.dto.ProposedPlan;
import vn.edu.ptit.courseproject.assessment.contracts.dto.ScheduleCheck;
import vn.edu.ptit.courseproject.assessment.contracts.query.GradingQuery;
import vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery;
import vn.edu.ptit.courseproject.registration.contracts.command.BusinessExceptionCommand;
import vn.edu.ptit.courseproject.registration.contracts.dto.CapacitySummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.ClosureReadiness;
import vn.edu.ptit.courseproject.registration.contracts.dto.EnrollmentSummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.Evidence;
import vn.edu.ptit.courseproject.registration.contracts.dto.ExceptionSummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.ExceptionType;
import vn.edu.ptit.courseproject.registration.contracts.dto.Scope;
import vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.BusinessExceptionQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.EnrollmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.pagination.ReportFilter;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

@NullMarked
@Service
@Conditional(AcademicDatabaseCondition.class)
public class ClassLifecycleService {
    private static final int MAX_REASON_LENGTH = 2000;

    private final CourseClassRepository classRepository;
    private final RubricRepository rubricRepository;
    private final LecturerAllocationRepository lecturerRepository;
    private final AccountManagementService accountService;
    private final AcademicActorGuard actorGuard;
    private final ServerTime serverTime;
    private final DatabaseAuditLogWriter auditLogWriter;
    private final ObjectProvider<EnrollmentQuery> enrollmentQueryProvider;
    private final ObjectProvider<AssignmentQuery> assignmentQueryProvider;
    private final ObjectProvider<MilestoneQuery> milestoneQueryProvider;
    private final ObjectProvider<ProjectQuery> projectQueryProvider;
    private final ObjectProvider<BusinessExceptionQuery> exceptionQueryProvider;
    private final ObjectProvider<BusinessExceptionCommand> exceptionCommandProvider;
    private final ObjectProvider<GradingQuery> gradingQueryProvider;

    public ClassLifecycleService(
            CourseClassRepository classRepository,
            RubricRepository rubricRepository,
            LecturerAllocationRepository lecturerRepository,
            AccountManagementService accountService,
            AcademicActorGuard actorGuard,
            ServerTime serverTime,
            DatabaseAuditLogWriter auditLogWriter,
            ObjectProvider<EnrollmentQuery> enrollmentQueryProvider,
            ObjectProvider<AssignmentQuery> assignmentQueryProvider,
            ObjectProvider<MilestoneQuery> milestoneQueryProvider,
            ObjectProvider<ProjectQuery> projectQueryProvider,
            ObjectProvider<BusinessExceptionQuery> exceptionQueryProvider,
            ObjectProvider<BusinessExceptionCommand> exceptionCommandProvider,
            ObjectProvider<GradingQuery> gradingQueryProvider) {
        this.classRepository = Objects.requireNonNull(classRepository, "classRepository");
        this.rubricRepository = Objects.requireNonNull(rubricRepository, "rubricRepository");
        this.lecturerRepository = Objects.requireNonNull(lecturerRepository, "lecturerRepository");
        this.accountService = Objects.requireNonNull(accountService, "accountService");
        this.actorGuard = Objects.requireNonNull(actorGuard, "actorGuard");
        this.serverTime = Objects.requireNonNull(serverTime, "serverTime");
        this.auditLogWriter = Objects.requireNonNull(auditLogWriter, "auditLogWriter");
        this.enrollmentQueryProvider = Objects.requireNonNull(enrollmentQueryProvider, "enrollmentQueryProvider");
        this.assignmentQueryProvider = Objects.requireNonNull(assignmentQueryProvider, "assignmentQueryProvider");
        this.milestoneQueryProvider = Objects.requireNonNull(milestoneQueryProvider, "milestoneQueryProvider");
        this.projectQueryProvider = Objects.requireNonNull(projectQueryProvider, "projectQueryProvider");
        this.exceptionQueryProvider = Objects.requireNonNull(exceptionQueryProvider, "exceptionQueryProvider");
        this.exceptionCommandProvider = Objects.requireNonNull(exceptionCommandProvider, "exceptionCommandProvider");
        this.gradingQueryProvider = Objects.requireNonNull(gradingQueryProvider, "gradingQueryProvider");
    }

    @Transactional(readOnly = true)
    public AccountRecord requireAdminOrCoordinator(Long classId) {
        AccountRecord actor = requireActiveAccount();
        if (actor.userType() == UserType.ADMIN) {
            return actor;
        }
        if (actor.userType() == UserType.LECTURER
                && lecturerRepository.isCurrentCoordinator(classId, actor.userId())) {
            return actor;
        }
        throw new ContractException(ErrorCode.ACCESS_DENIED);
    }

    @Transactional(readOnly = true)
    public AccountRecord requireCoordinator(Long classId) {
        AccountRecord actor = requireActiveAccount();
        if (actor.userType() == UserType.LECTURER
                && lecturerRepository.isCurrentCoordinator(classId, actor.userId())) {
            return actor;
        }
        throw new ContractException(ErrorCode.ACCESS_DENIED);
    }

    @Transactional(readOnly = true)
    public AccountRecord requireAdmin() {
        return accountService.requireAdmin();
    }

    @Transactional(readOnly = true)
    public CourseClassDetail getDetail(Long classId) {
        requireAdminOrCoordinator(classId);
        return classRepository.findDetailById(classId)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
    }

    @Transactional(readOnly = true)
    public List<ExceptionSummary> listPlanAdjustments(Long classId) {
        requireAdmin();
        return openPlanAdjustments(classId);
    }

    private List<ExceptionSummary> openPlanAdjustments(Long classId) {
        BusinessExceptionQuery query = exceptionQueryProvider.getIfAvailable();
        if (query == null) {
            return List.of();
        }
        return query.getOpenExceptions(classId).stream()
                .filter(ex -> ex.exceptionType() == ExceptionType.PLAN_ADJUSTMENT)
                .filter(ex -> classId.equals(ex.scope().classId()) && ex.scope().studentId() == null)
                .toList();
    }

    /** UC-061, AT18.2, AT18.12, AT18.13: Cấu hình sĩ số và lịch đăng ký bởi Giảng viên phụ trách lớp. */
    @Transactional
    public void configurePolicy(Long classId, ClassPolicyCommand command) {
        requireCoordinator(classId);
        CourseClassDetail existing = lockClass(classId);
        requireCoordinator(classId);
        if (existing.status() == ClassStatus.CLOSED) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }

        Instant now = serverTime.now();
        // AT18.12: Nếu đã qua hạn lần đầu mà lớp chưa từng mở, không dùng UC-061 thường (phải qua UC-059 Phòng Giáo vụ)
        if (existing.status() == ClassStatus.ACTIVE
                && existing.registrationActualOpenAt() == null
                && existing.registrationDueAt() != null
                && now.isAfter(existing.registrationDueAt())) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }

        // C-02: GV phụ trách không được tự sửa biên kế hoạch lớp (plan_starts_at/plan_ends_at chỉ do Phòng Giáo vụ điều chỉnh qua UC-059)
        if ((command.planStartsAt() != null && !Objects.equals(command.planStartsAt(), existing.planStartsAt()))
                || (command.planEndsAt() != null && !Objects.equals(command.planEndsAt(), existing.planEndsAt()))) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }

        int targetMin = command.minMembers() != null ? command.minMembers() : existing.minMembers();
        int targetMax = command.maxMembers() != null ? command.maxMembers() : existing.maxMembers();
        Instant opensAt = effectiveTime(command.registrationOpensAt(), existing.registrationOpensAt());
        Instant dueAt = effectiveTime(command.registrationDueAt(), existing.registrationDueAt());
        Instant resubAt = effectiveTime(command.resubmissionDueAt(), existing.resubmissionDueAt());
        Instant reviewAt = effectiveTime(command.reviewDueAt(), existing.reviewDueAt());
        Instant planStart = existing.planStartsAt();
        Instant planEnd = existing.planEndsAt();
        Duration resendDuration = command.resendDuration() != null ? command.resendDuration() : existing.resendDuration();

        // C-02 & AT18.2: Sau khi đã mở đăng ký thực tế, khóa toàn bộ sĩ số và 4 mốc lịch đăng ký + thời lượng gửi lại
        if (existing.registrationActualOpenAt() != null) {
            if (targetMin != existing.minMembers()
                    || targetMax != existing.maxMembers()
                    || !Objects.equals(opensAt, existing.registrationOpensAt())
                    || !Objects.equals(dueAt, existing.registrationDueAt())
                    || !Objects.equals(resubAt, existing.resubmissionDueAt())
                    || !Objects.equals(reviewAt, existing.reviewDueAt())
                    || !Objects.equals(resendDuration, existing.resendDuration())) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
        }

        Map<String, String> errors = validatePolicyFields(
                targetMin, targetMax, opensAt, dueAt, resubAt, reviewAt, planStart, planEnd, resendDuration);
        if (!errors.isEmpty()) {
            throw new FieldValidationException(errors);
        }

        checkMilestoneScheduleOrThrow(classId, new ProposedPlan(
                planStart, planEnd, opensAt, dueAt, resubAt, reviewAt, List.of()));

        classRepository.updatePolicy(
                classId, targetMin, targetMax, opensAt, dueAt, resubAt, reviewAt, planStart, planEnd, resendDuration, now);

        String details = "{\"before\":{\"min\":" + existing.minMembers()
                + ",\"max\":" + existing.maxMembers()
                + ",\"resendDuration\":" + AcademicJson.quote(existing.resendDuration().toString())
                + ",\"opensAt\":" + jsonString(existing.registrationOpensAt())
                + ",\"dueAt\":" + jsonString(existing.registrationDueAt())
                + ",\"resubAt\":" + jsonString(existing.resubmissionDueAt())
                + ",\"reviewAt\":" + jsonString(existing.reviewDueAt())
                + "},\"after\":{\"min\":" + targetMin
                + ",\"max\":" + targetMax
                + ",\"resendDuration\":" + AcademicJson.quote(resendDuration.toString())
                + ",\"opensAt\":" + jsonString(opensAt)
                + ",\"dueAt\":" + jsonString(dueAt)
                + ",\"resubAt\":" + jsonString(resubAt)
                + ",\"reviewAt\":" + jsonString(reviewAt) + "}}";
        auditLogWriter.record(new AuditEvent(
                "CONFIGURE_CLASS_POLICY",
                "COURSE_CLASS",
                classId,
                existing.status().name(),
                existing.status().name(),
                null,
                details));
    }

    /** UC-062 (Luồng 1), AT18.4, AT18.5, AT18.8, AT07.5: Đưa lớp vào hoạt động (PREPARING -> ACTIVE). */
    @Transactional
    public ActivationResult activateClass(Long classId) {
        requireCoordinator(classId);
        CourseClassDetail detail = lockClass(classId);
        requireCoordinator(classId);
        if (detail.status() != ClassStatus.PREPARING) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }

        List<String> blockers = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        evaluateReadiness(detail, blockers, warnings);

        if (!blockers.isEmpty()) {
            throw new LifecycleBlockException(blockers);
        }

        Instant now = serverTime.now();
        classRepository.markActive(classId, now, now);
        auditLogWriter.record(new AuditEvent(
                "ACTIVATE_CLASS",
                "COURSE_CLASS",
                classId,
                ClassStatus.PREPARING.name(),
                ClassStatus.ACTIVE.name(),
                null,
                "{\"activeAt\":" + jsonString(now) + "}"));
        return new ActivationResult(ClassStatus.ACTIVE, now, warnings);
    }

    /**
     * UC-062 (Luồng 2), AT18.6, AT18.10, AT18.11: Mở đăng ký thực tế.
     * Nếu bị chặn thì ghi ngoại lệ cấp lớp (REGISTRATION_NOT_OPENED) và trả kết quả bị chặn (không rollback).
     * Nếu đạt thì ghi đồng thời registration_actual_open_at, rubric_locked_at và giải quyết ngoại lệ chưa mở (nếu có).
     */
    @Transactional
    public OpenRegistrationResult openRegistration(Long classId) {
        requireAdminOrCoordinator(classId);
        CourseClassDetail detail = lockClass(classId);
        requireAdminOrCoordinator(classId);
        return openRegistrationInternal(detail);
    }

    /** H-06: Tác vụ hệ thống tự mở đăng ký khi đến hạn (actor_id = null với SystemAuditContext). */
    @Transactional
    public OpenRegistrationResult openRegistrationBySystem(Long classId) {
        return SystemAuditContext.openingTask(classId,
                () -> openRegistrationInternal(lockClass(classId)));
    }

    // Recheck user permissions after this lock, since the current coordinator may have changed.
    private CourseClassDetail lockClass(Long classId) {
        return classRepository.findDetailByIdForUpdate(classId)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
    }

    private OpenRegistrationResult openRegistrationInternal(CourseClassDetail detail) {
        Long classId = detail.id();
        if (detail.status() != ClassStatus.ACTIVE || detail.registrationActualOpenAt() != null) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        if (detail.registrationOpensAt() == null || detail.registrationDueAt() == null) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }

        Instant now = serverTime.now().truncatedTo(java.time.temporal.ChronoUnit.MICROS);
        if (now.isBefore(detail.registrationOpensAt()) || now.isAfter(detail.registrationDueAt())) {
            throw new ContractException(ErrorCode.DEADLINE_VIOLATION);
        }

        List<String> blockers = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        evaluateReadiness(detail, blockers, warnings);

        BusinessExceptionCommand exceptionCommand = exceptionCommandProvider.getIfAvailable();
        if (!blockers.isEmpty()) {
            if (exceptionCommand == null) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
            String reason = String.join("; ", blockers);
            exceptionCommand.recordRegistrationOpeningBlock(classId, new Evidence(
                    reason, now, "COURSE_CLASS", classId, detail.status().name(), "OPEN_BLOCKED"));
            auditLogWriter.record(new AuditEvent(
                    "OPEN_REGISTRATION_BLOCKED",
                    "COURSE_CLASS",
                    classId,
                    detail.status().name(),
                    detail.status().name(),
                    reason,
                    "{\"opened\":false}"));
            return new OpenRegistrationResult(false, null, blockers, warnings);
        }

        BusinessExceptionQuery exceptionQuery = exceptionQueryProvider.getIfAvailable();
        if (exceptionQuery == null || exceptionCommand == null) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        boolean blocked = exceptionQuery.getOpenExceptions(classId).stream()
                .anyMatch(ex -> ex.exceptionType() == ExceptionType.REGISTRATION_NOT_OPENED);
        classRepository.markRegistrationOpened(classId, now, now);
        if (blocked) {
            exceptionCommand.resolveRegistrationOpeningBlock(classId, now, new Evidence(
                    "Lớp đủ điều kiện và đã mở đăng ký thực tế.", now, "COURSE_CLASS", classId,
                    "OPEN_BLOCKED", "OPENED"));
        }
        auditLogWriter.record(new AuditEvent(
                "OPEN_REGISTRATION",
                "COURSE_CLASS",
                classId,
                detail.status().name(),
                detail.status().name(),
                null,
                "{\"actualOpenAt\":" + jsonString(now) + ",\"rubricLockedAt\":" + jsonString(now) + "}"));
        return new OpenRegistrationResult(true, now, List.of(), warnings);
    }

    /** H-06: Ghi nhận yêu cầu ngoại lệ điều chỉnh kế hoạch (PLAN_ADJUSTMENT) qua M2 BusinessExceptionCommand. */
    @Transactional
    public ExceptionSummary recordPlanAdjustmentRequest(Long classId, @Nullable Long projectId, String reason) {
        requireCoordinator(classId);
        CourseClassDetail existing = lockClass(classId);
        requireCoordinator(classId);
        if (existing.status() != ClassStatus.ACTIVE) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        String trimmed = reason == null ? "" : reason.trim();
        if (trimmed.isEmpty() || trimmed.length() > MAX_REASON_LENGTH) {
            throw new FieldValidationException(Map.of("reason", "Lý do yêu cầu điều chỉnh phải từ 1 đến 2.000 ký tự."));
        }
        BusinessExceptionCommand exceptionCommand = exceptionCommandProvider.getIfAvailable();
        if (exceptionCommand == null) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        Instant now = serverTime.now();
        for (ExceptionSummary pending : openPlanAdjustments(classId)) {
            if (Objects.equals(projectId, pending.scope().projectId())) {
                if (trimmed.equals(pending.reason())) return pending;
                throw new FieldValidationException(Map.of("reason",
                        "Đã có đề nghị đang chờ xử lý cho phạm vi này. Nội dung mới chưa được lưu."));
            }
        }
        return exceptionCommand.recordPlanAdjustment(
                new Scope(classId, projectId, null),
                new Evidence(trimmed, now, "COURSE_CLASS", classId, existing.status().name(), "PLAN_ADJUSTMENT_REQUESTED"));
    }

    public boolean canRescheduleUnopenedRegistration(CourseClassDetail detail) {
        return canRescheduleUnopenedRegistration(detail, serverTime.now());
    }

    private static boolean canRescheduleUnopenedRegistration(CourseClassDetail detail, Instant now) {
        return detail.status() == ClassStatus.ACTIVE && detail.registrationActualOpenAt() == null
                && detail.registrationDueAt() != null && now.isAfter(detail.registrationDueAt());
    }

    /** UC-059, AT18.12, AT18.13, AT07.13, AT20.4: Phòng Giáo vụ điều chỉnh kế hoạch lớp theo ngoại lệ. */
    @Transactional
    public void adjustPlanByException(Long classId, PlanAdjustmentCommand command) {
        requireAdmin();
        CourseClassDetail existing = lockClass(classId);
        requireAdmin();
        if (existing.status() == ClassStatus.CLOSED) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        Instant now = serverTime.now();
        boolean canReschedule = canRescheduleUnopenedRegistration(existing, now);
        if (command.rescheduleUnopenedRegistration() && !canReschedule) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        Map<String, String> errors = new LinkedHashMap<>();
        String reason = command.reason() == null ? "" : command.reason().trim();
        if (reason.isEmpty()) {
            errors.put("reason", "Vui lòng nhập lý do điều chỉnh kế hoạch theo ngoại lệ.");
        } else if (reason.length() > MAX_REASON_LENGTH) {
            errors.put("reason", "Lý do điều chỉnh tối đa 2.000 ký tự.");
        }

        Instant planStart = effectiveTime(command.planStartsAt(), existing.planStartsAt());
        Instant planEnd = effectiveTime(command.planEndsAt(), existing.planEndsAt());
        Instant opensAt = effectiveTime(command.registrationOpensAt(), existing.registrationOpensAt());
        Instant dueAt = effectiveTime(command.registrationDueAt(), existing.registrationDueAt());
        Instant resubAt = effectiveTime(command.resubmissionDueAt(), existing.resubmissionDueAt());
        Instant reviewAt = effectiveTime(command.reviewDueAt(), existing.reviewDueAt());

        if (!command.rescheduleUnopenedRegistration()) {
            String message = canReschedule
                    ? "Chọn đặt lại khung đăng ký để thay đổi mốc này."
                    : "Lớp chưa đủ điều kiện đặt lại khung đăng ký. Vui lòng tải lại lịch.";
            if (!Objects.equals(opensAt, existing.registrationOpensAt())) {
                errors.put("registrationOpensAt", message);
            }
            if (!Objects.equals(dueAt, existing.registrationDueAt())) {
                errors.put("registrationDueAt", message);
            }
            if (errors.containsKey("registrationOpensAt") || errors.containsKey("registrationDueAt")) {
                throw new FieldValidationException(errors);
            }
        } else if (dueAt == null || !dueAt.isAfter(now)) {
            errors.put("registrationDueAt", "Hạn đăng ký lần đầu mới phải sau thời điểm hiện tại.");
        }

        if (Objects.equals(planStart, existing.planStartsAt()) && Objects.equals(planEnd, existing.planEndsAt())
                && Objects.equals(opensAt, existing.registrationOpensAt())
                && Objects.equals(dueAt, existing.registrationDueAt())
                && Objects.equals(resubAt, existing.resubmissionDueAt())
                && Objects.equals(reviewAt, existing.reviewDueAt())) {
            errors.put("schedule", "Cần thay đổi ít nhất một mốc thời gian trong kế hoạch.");
        }
        errors.putAll(validatePolicyFields(
                existing.minMembers(), existing.maxMembers(),
                opensAt, dueAt, resubAt, reviewAt, planStart, planEnd, existing.resendDuration()));
        if (!errors.isEmpty()) {
            throw new FieldValidationException(errors);
        }

        checkMilestoneScheduleOrThrow(classId, new ProposedPlan(
                planStart, planEnd, opensAt, dueAt, resubAt, reviewAt, List.of()));

        if (existing.registrationActualOpenAt() != null
                && (shortened(resubAt, existing.resubmissionDueAt())
                || shortened(reviewAt, existing.reviewDueAt()) || shortened(planEnd, existing.planEndsAt()))) {
            ProjectQuery projects = projectQueryProvider.getIfAvailable();
            if (projects == null) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
            Instant end = projects.getClosureReadiness(classId).effectiveRegistrationEnd();
            if (shortened(resubAt, end) || shortened(reviewAt, end) || shortened(planEnd, end)) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
        }
        Scope scope = new Scope(classId, null, null);
        if (command.exceptionId() != null) {
            scope = openPlanAdjustments(classId).stream()
                    .filter(ex -> command.exceptionId().equals(ex.exceptionId()))
                    .map(ExceptionSummary::scope)
                    .findFirst()
                    .orElseThrow(() -> new ContractException(ErrorCode.INVALID_STATE));
        }
        if (command.projectId() != null && !command.projectId().equals(scope.projectId())) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }

        classRepository.updatePolicy(
                classId, existing.minMembers(), existing.maxMembers(),
                opensAt, dueAt, resubAt, reviewAt, planStart, planEnd, existing.resendDuration(), now);

        String beforeJson = "{\"planStartsAt\":" + jsonString(existing.planStartsAt())
                + ",\"planEndsAt\":" + jsonString(existing.planEndsAt())
                + ",\"opensAt\":" + jsonString(existing.registrationOpensAt())
                + ",\"dueAt\":" + jsonString(existing.registrationDueAt())
                + ",\"resubAt\":" + jsonString(existing.resubmissionDueAt())
                + ",\"reviewAt\":" + jsonString(existing.reviewDueAt()) + "}";
        String afterJson = "{\"planStartsAt\":" + jsonString(planStart)
                + ",\"planEndsAt\":" + jsonString(planEnd)
                + ",\"opensAt\":" + jsonString(opensAt)
                + ",\"dueAt\":" + jsonString(dueAt)
                + ",\"resubAt\":" + jsonString(resubAt)
                + ",\"reviewAt\":" + jsonString(reviewAt) + "}";

        // Chỉ giải quyết ngoại lệ PLAN_ADJUSTMENT nếu có mã ngoại lệ kèm theo (không tự giải quyết REGISTRATION_NOT_OPENED)
        BusinessExceptionCommand exceptionCommand = exceptionCommandProvider.getIfAvailable();
        if (command.exceptionId() != null) {
            if (exceptionCommand == null) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
            exceptionCommand.resolvePlanAdjustment(
                    scope,
                    command.exceptionId(),
                    new Evidence(reason, now, "COURSE_CLASS", classId, beforeJson, afterJson));
        }

        String details = "{\"exceptionId\":" + (command.exceptionId() == null ? "null" : command.exceptionId())
                + ",\"projectId\":" + scope.projectId()
                + ",\"rescheduleUnopenedRegistration\":" + command.rescheduleUnopenedRegistration()
                + ",\"before\":" + beforeJson
                + ",\"after\":" + afterJson + "}";
        auditLogWriter.record(new AuditEvent(
                "ADJUST_CLASS_PLAN",
                "COURSE_CLASS",
                classId,
                existing.status().name(),
                existing.status().name(),
                reason,
                details));
    }

    /** UC-060, AT22.4, AT22.8, AT22.9, AT22.10, AT22.12: Đối chiếu và kết thúc lớp (ACTIVE -> CLOSED). */
    @Transactional
    public void closeClass(Long classId) {
        requireAdmin();
        CourseClassDetail detail = lockClass(classId);
        requireAdmin();
        if (detail.status() != ClassStatus.ACTIVE) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }

        // H-05: Fail-closed nếu thiếu các provider đối chiếu bắt buộc của M1/M2
        ProjectQuery projectQuery = projectQueryProvider.getIfAvailable();
        BusinessExceptionQuery exceptionQuery = exceptionQueryProvider.getIfAvailable();
        GradingQuery gradingQuery = gradingQueryProvider.getIfAvailable();
        if (projectQuery == null || exceptionQuery == null || gradingQuery == null) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }

        Instant now = serverTime.now();
        List<String> blockers = new ArrayList<>();
        // AT22.12: Phải có mốc mở đăng ký thực tế mới được kết thúc lớp
        if (detail.registrationActualOpenAt() == null) {
            throw new LifecycleBlockException(List.of("Lớp chưa từng mở đăng ký thực tế nên không thể kết thúc."));
        }

        ClosureReadiness readiness = projectQuery.getClosureReadiness(classId);
        // C-04: Phải qua mốc effectiveRegistrationEnd mới được kết thúc lớp
        if (!now.isAfter(readiness.effectiveRegistrationEnd())) {
            blockers.add("Chưa qua thời hạn đăng ký hiệu lực của lớp nên chưa thể kết thúc.");
        }
        if (!readiness.pendingProjectIds().isEmpty()) {
            blockers.add("Còn " + readiness.pendingProjectIds().size() + " hồ sơ đồ án chưa kết thúc.");
        }
        if (!readiness.unresolvedStudentIds().isEmpty()) {
            blockers.add("Còn " + readiness.unresolvedStudentIds().size() + " sinh viên chưa được đối chiếu.");
        }
        if (!readiness.duplicateStudentIds().isEmpty()) {
            blockers.add("Phát hiện " + readiness.duplicateStudentIds().size() + " sinh viên bị đối chiếu trùng.");
        }
        if (!readiness.activeAssignmentIds().isEmpty()) {
            blockers.add("Còn " + readiness.activeAssignmentIds().size() + " phân công hướng dẫn chưa kết thúc.");
        }
        if (!readiness.exceptionIds().isEmpty()) {
            blockers.add("Còn " + readiness.exceptionIds().size() + " ngoại lệ nghiệp vụ liên quan chưa giải quyết.");
        }

        List<ExceptionSummary> openExceptions = exceptionQuery.getOpenExceptions(classId);
        if (!openExceptions.isEmpty()) {
            blockers.add("Còn " + openExceptions.size() + " ngoại lệ cấp lớp/hồ sơ chưa xử lý xong.");
        }

        GradingSummary grading = gradingQuery.getClassGradingSummary(classId, new ReportFilter(null, null, null));
        if (grading.waitingForGrading() > 0) {
            blockers.add("Còn " + grading.waitingForGrading() + " hồ sơ đã nộp cuối kỳ chưa chấm xong.");
        }
        if (grading.waitingForPublication() > 0) {
            blockers.add("Còn " + grading.waitingForPublication() + " bảng điểm đã chốt chưa công bố.");
        }
        long draftSheets = grading.countsByStatus().getOrDefault(GradeSheetStatus.DRAFT, 0L);
        if (draftSheets > 0) {
            blockers.add("Còn " + draftSheets + " bảng điểm ở trạng thái nháp chưa hoàn tất.");
        }
        long finalizedSheets = grading.countsByStatus().getOrDefault(GradeSheetStatus.FINALIZED, 0L);
        if (finalizedSheets > 0 && grading.waitingForPublication() == 0) {
            blockers.add("Còn " + finalizedSheets + " bảng điểm đã chốt nhưng chưa công bố.");
        }

        if (!blockers.isEmpty()) {
            throw new LifecycleBlockException(blockers);
        }

        classRepository.markClosed(classId, now, now);
        auditLogWriter.record(new AuditEvent(
                "CLOSE_CLASS",
                "COURSE_CLASS",
                classId,
                ClassStatus.ACTIVE.name(),
                ClassStatus.CLOSED.name(),
                null,
                "{\"closedAt\":" + jsonString(now) + "}"));
    }

    private void evaluateReadiness(CourseClassDetail detail, List<String> blockers, List<String> warnings) {
        if (!detail.courseActive()) {
            blockers.add("Môn học của lớp học phần đã ngừng kích hoạt.");
        }
        if (detail.coordinatorId() == null || !detail.coordinatorEnabled() || !detail.coordinatorClassActive()) {
            blockers.add("Lớp chưa có Giảng viên phụ trách hợp lệ và đang hoạt động.");
        }
        if (detail.registrationOpensAt() == null
                || detail.registrationDueAt() == null
                || detail.resubmissionDueAt() == null
                || detail.reviewDueAt() == null) {
            blockers.add("Chưa thiết lập đủ 4 mốc lịch đăng ký (mở, hạn lần đầu, hạn gửi lại, hạn xét duyệt).");
        } else {
            Map<String, String> scheduleErrors = validatePolicyFields(
                    detail.minMembers(), detail.maxMembers(),
                    detail.registrationOpensAt(), detail.registrationDueAt(),
                    detail.resubmissionDueAt(), detail.reviewDueAt(),
                    detail.planStartsAt(), detail.planEndsAt(), detail.resendDuration());
            blockers.addAll(scheduleErrors.values());
        }

        List<RubricCriterionRecord> rubric = rubricRepository.findByClassId(detail.id());
        if (!RubricPolicy.isCompleteAndValid(rubric)) {
            blockers.add("Bộ tiêu chí đánh giá chưa đủ 3 tiêu chí (Tiến độ, Sản phẩm, Báo cáo) hoặc tổng trọng số khác 100%.");
        }

        // H-05: Fail-closed nếu thiếu các provider bắt buộc từ M1/M2
        EnrollmentQuery enrollmentQuery = enrollmentQueryProvider.getIfAvailable();
        AssignmentQuery assignmentQuery = assignmentQueryProvider.getIfAvailable();
        MilestoneQuery milestoneQuery = milestoneQueryProvider.getIfAvailable();
        if (enrollmentQuery == null || assignmentQuery == null || milestoneQuery == null) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }

        EnrollmentSummary enrollment = enrollmentQuery.getEnrollmentSummary(detail.id());
        if (enrollment.inScopeCount() <= 0) {
            blockers.add("Lớp chưa có danh sách Sinh viên tham gia.");
        } else if (!enrollment.feasible()
                || !GroupSizeFeasibility.isFeasible(enrollment.inScopeCount(), detail.minMembers(), detail.maxMembers())) {
            blockers.add("Sĩ số lớp (" + enrollment.inScopeCount() + " sinh viên) không thể chia hết với cấu hình nhóm "
                    + detail.minMembers() + "–" + detail.maxMembers() + " sinh viên.");
        }
        warnings.addAll(enrollment.warnings());

        CapacitySummary capacity = assignmentQuery.getCapacitySummary(detail.id());
        if (capacity.availableSlots() < capacity.minGroups()) {
            blockers.add("Thiếu năng lực hướng dẫn: hiện chỉ có " + capacity.availableSlots()
                    + " suất trống, thấp hơn số nhóm tối thiểu (" + capacity.minGroups() + ").");
        } else if (capacity.availableSlots() < capacity.maxGroups()) {
            warnings.add("Cảnh báo nguồn lực hướng dẫn: có " + capacity.availableSlots()
                    + " suất trống cho khoảng " + capacity.minGroups() + "–" + capacity.maxGroups() + " nhóm.");
        }
        warnings.addAll(capacity.warnings());

        ScheduleCheck check = milestoneQuery.checkScheduleConsistency(
                detail.id(),
                new ProposedPlan(
                        detail.planStartsAt(), detail.planEndsAt(),
                        detail.registrationOpensAt(), detail.registrationDueAt(),
                        detail.resubmissionDueAt(), detail.reviewDueAt(),
                        List.of()));
        if (!check.valid()) {
            if (check.blockers().isEmpty()) {
                blockers.add("Lịch mốc nộp bài của lớp không hợp lệ hoặc mâu thuẫn với lịch đăng ký.");
            } else {
                blockers.addAll(check.blockers());
            }
        }
    }

    private static boolean shortened(@Nullable Instant proposed, @Nullable Instant original) {
        return proposed != null && original != null && proposed.isBefore(original);
    }

    private void checkMilestoneScheduleOrThrow(Long classId, ProposedPlan proposedPlan) {
        MilestoneQuery milestoneQuery = milestoneQueryProvider.getIfAvailable();
        if (milestoneQuery == null) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        ScheduleCheck check = milestoneQuery.checkScheduleConsistency(classId, proposedPlan);
        if (!check.valid()) {
            String msg = check.blockers().isEmpty()
                    ? "Lịch điều chỉnh mâu thuẫn với các mốc nộp bài hiện có."
                    : String.join("; ", check.blockers());
            throw new FieldValidationException(Map.of("schedule", msg));
        }
    }

    private static Map<String, String> validatePolicyFields(
            int minMembers,
            int maxMembers,
            @Nullable Instant opensAt,
            @Nullable Instant dueAt,
            @Nullable Instant resubAt,
            @Nullable Instant reviewAt,
            @Nullable Instant planStart,
            @Nullable Instant planEnd,
            Duration resendDuration) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (minMembers <= 0) {
            errors.put("minMembers", "Sĩ số tối thiểu phải lớn hơn 0.");
        }
        if (maxMembers < minMembers) {
            errors.put("maxMembers", "Sĩ số tối đa phải lớn hơn hoặc bằng sĩ số tối thiểu.");
        }
        if (resendDuration.isZero() || resendDuration.isNegative()) {
            errors.put("resendDurationHours", "Thời lượng gửi lại tối thiểu phải lớn hơn 0.");
        }
        if (planStart != null && planEnd != null && planStart.isAfter(planEnd)) {
            errors.put("planEndsAt", "Thời điểm kết thúc kế hoạch phải từ thời điểm bắt đầu trở đi.");
        }
        if (planStart != null && opensAt != null && opensAt.isBefore(planStart)) {
            errors.put("registrationOpensAt", "Thời điểm mở đăng ký không được trước thời điểm bắt đầu kế hoạch lớp.");
        }
        if (planEnd != null && reviewAt != null && reviewAt.isAfter(planEnd)) {
            errors.put("reviewDueAt", "Hạn xét duyệt không được vượt quá thời điểm kết thúc kế hoạch lớp.");
        }
        if (opensAt != null && dueAt != null && !opensAt.isBefore(dueAt)) {
            errors.put("registrationDueAt", "Hạn đăng ký lần đầu phải sau thời điểm mở đăng ký.");
        }
        if (opensAt != null && resubAt != null && !opensAt.isBefore(resubAt)) {
            errors.put("resubmissionDueAt", "Hạn hoàn tất gửi lại phải sau thời điểm mở đăng ký.");
        }
        if (opensAt != null && reviewAt != null && !opensAt.isBefore(reviewAt)) {
            errors.put("reviewDueAt", "Hạn xét duyệt phải sau thời điểm mở đăng ký.");
        }
        if (dueAt != null && resubAt != null && dueAt.isAfter(resubAt)) {
            errors.put("resubmissionDueAt", "Hạn hoàn tất gửi lại không được trước hạn đăng ký lần đầu.");
        }
        if (dueAt != null && reviewAt != null && dueAt.isAfter(reviewAt)) {
            errors.put("reviewDueAt", "Hạn xét duyệt không được trước hạn đăng ký lần đầu.");
        }
        if (resubAt != null && reviewAt != null && resubAt.isAfter(reviewAt)) {
            errors.put("reviewDueAt", "Hạn xét duyệt không được trước hạn hoàn tất gửi lại.");
        }
        return errors;
    }

    private AccountRecord requireActiveAccount() {
        return actorGuard.requireActiveActor();
    }

    // Browser inputs preserve milliseconds, while PostgreSQL stores microseconds.
    private static @Nullable Instant effectiveTime(@Nullable Instant proposed, @Nullable Instant current) {
        if (proposed == null || (current != null && proposed.equals(current.truncatedTo(ChronoUnit.MILLIS)))) {
            return current;
        }
        return proposed.truncatedTo(ChronoUnit.MICROS);
    }

    private static String jsonString(@Nullable Instant instant) {
        return instant == null ? "null" : AcademicJson.quote(instant.toString());
    }
}
