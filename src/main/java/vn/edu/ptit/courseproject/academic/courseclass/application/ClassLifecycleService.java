package vn.edu.ptit.courseproject.academic.courseclass.application;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.account.application.AccountManagementService;
import vn.edu.ptit.courseproject.academic.account.application.dto.FieldValidationException;
import vn.edu.ptit.courseproject.academic.audit.application.DatabaseAuditLogWriter;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.authentication.domain.AuthAccountRepository;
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
import vn.edu.ptit.courseproject.registration.contracts.dto.Scope;
import vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.BusinessExceptionQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.EnrollmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.pagination.ReportFilter;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;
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
    private final AuthAccountRepository authAccountRepository;
    private final CurrentUser currentUser;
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
            AuthAccountRepository authAccountRepository,
            CurrentUser currentUser,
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
        this.authAccountRepository = Objects.requireNonNull(authAccountRepository, "authAccountRepository");
        this.currentUser = Objects.requireNonNull(currentUser, "currentUser");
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
    public List<ExceptionSummary> listOpenExceptions(Long classId) {
        requireAdminOrCoordinator(classId);
        BusinessExceptionQuery query = exceptionQueryProvider.getIfAvailable();
        return query == null ? List.of() : query.getOpenExceptions(classId);
    }

    /** UC-061, AT18.2, AT18.12, AT18.13: Cấu hình sĩ số và lịch đăng ký bởi Giảng viên phụ trách lớp. */
    @Transactional
    public void configurePolicy(Long classId, ClassPolicyCommand command) {
        requireCoordinator(classId);
        CourseClassDetail existing = classRepository.findDetailByIdForUpdate(classId)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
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

        int targetMin = command.minMembers() != null ? command.minMembers() : existing.minMembers();
        int targetMax = command.maxMembers() != null ? command.maxMembers() : existing.maxMembers();
        Instant opensAt = command.registrationOpensAt() != null ? command.registrationOpensAt() : existing.registrationOpensAt();
        Instant dueAt = command.registrationDueAt() != null ? command.registrationDueAt() : existing.registrationDueAt();
        Instant resubAt = command.resubmissionDueAt() != null ? command.resubmissionDueAt() : existing.resubmissionDueAt();
        Instant reviewAt = command.reviewDueAt() != null ? command.reviewDueAt() : existing.reviewDueAt();
        Instant planStart = command.planStartsAt() != null ? command.planStartsAt() : existing.planStartsAt();
        Instant planEnd = command.planEndsAt() != null ? command.planEndsAt() : existing.planEndsAt();
        Duration resendDuration = command.resendDuration() != null ? command.resendDuration() : existing.resendDuration();

        // AT18.2: Sau khi đã mở đăng ký thực tế, khóa sĩ số và lịch mở lần đầu
        if (existing.registrationActualOpenAt() != null) {
            if (targetMin != existing.minMembers()
                    || targetMax != existing.maxMembers()
                    || !Objects.equals(opensAt, existing.registrationOpensAt())
                    || !Objects.equals(dueAt, existing.registrationDueAt())) {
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
                + ",\"opensAt\":" + jsonString(existing.registrationOpensAt())
                + ",\"dueAt\":" + jsonString(existing.registrationDueAt())
                + ",\"resubAt\":" + jsonString(existing.resubmissionDueAt())
                + ",\"reviewAt\":" + jsonString(existing.reviewDueAt())
                + "},\"after\":{\"min\":" + targetMin
                + ",\"max\":" + targetMax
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
        CourseClassDetail detail = classRepository.findDetailByIdForUpdate(classId)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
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
     * Nếu đạt thì ghi đồng thời registration_actual_open_at, rubric_locked_at và giải quyết ngoại lệ chưa mở.
     */
    @Transactional
    public OpenRegistrationResult openRegistration(Long classId) {
        requireAdminOrCoordinator(classId);
        CourseClassDetail detail = classRepository.findDetailByIdForUpdate(classId)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
        if (detail.status() != ClassStatus.ACTIVE || detail.registrationActualOpenAt() != null) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        if (detail.registrationOpensAt() == null || detail.registrationDueAt() == null) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }

        Instant now = serverTime.now();
        if (now.isBefore(detail.registrationOpensAt()) || now.isAfter(detail.registrationDueAt())) {
            throw new ContractException(ErrorCode.DEADLINE_VIOLATION);
        }

        List<String> blockers = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        evaluateReadiness(detail, blockers, warnings);

        BusinessExceptionCommand exceptionCommand = exceptionCommandProvider.getIfAvailable();
        if (!blockers.isEmpty()) {
            String reason = String.join("; ", blockers);
            if (exceptionCommand != null) {
                exceptionCommand.recordRegistrationOpeningBlock(classId, new Evidence(
                        reason, now, "COURSE_CLASS", classId, detail.status().name(), "OPEN_BLOCKED"));
            }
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

        classRepository.markRegistrationOpened(classId, now, now);
        if (exceptionCommand != null) {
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

    /** UC-059, AT18.12, AT18.13, AT07.13, AT20.4: Phòng Giáo vụ điều chỉnh kế hoạch lớp theo ngoại lệ. */
    @Transactional
    public void adjustPlanByException(Long classId, PlanAdjustmentCommand command) {
        requireAdmin();
        CourseClassDetail existing = classRepository.findDetailByIdForUpdate(classId)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
        if (existing.status() == ClassStatus.CLOSED) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        // AT18.13: Từ chối áp dụng nhánh điều chỉnh đợt chưa mở cho lớp đã mở thực tế
        if (command.rescheduleUnopenedRegistration() && existing.registrationActualOpenAt() != null) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }

        Map<String, String> errors = new LinkedHashMap<>();
        String reason = command.reason() == null ? "" : command.reason().trim();
        if (reason.isEmpty()) {
            errors.put("reason", "Vui lòng nhập lý do điều chỉnh kế hoạch theo ngoại lệ.");
        } else if (reason.length() > MAX_REASON_LENGTH) {
            errors.put("reason", "Lý do điều chỉnh tối đa 2.000 ký tự.");
        }

        Instant planStart = command.planStartsAt() != null ? command.planStartsAt() : existing.planStartsAt();
        Instant planEnd = command.planEndsAt() != null ? command.planEndsAt() : existing.planEndsAt();
        Instant opensAt = existing.registrationOpensAt();
        Instant dueAt = existing.registrationDueAt();
        Instant resubAt = command.resubmissionDueAt() != null ? command.resubmissionDueAt() : existing.resubmissionDueAt();
        Instant reviewAt = command.reviewDueAt() != null ? command.reviewDueAt() : existing.reviewDueAt();

        if (command.rescheduleUnopenedRegistration()) {
            opensAt = command.registrationOpensAt() != null ? command.registrationOpensAt() : existing.registrationOpensAt();
            dueAt = command.registrationDueAt() != null ? command.registrationDueAt() : existing.registrationDueAt();
        }

        errors.putAll(validatePolicyFields(
                existing.minMembers(), existing.maxMembers(),
                opensAt, dueAt, resubAt, reviewAt, planStart, planEnd, existing.resendDuration()));
        if (!errors.isEmpty()) {
            throw new FieldValidationException(errors);
        }

        checkMilestoneScheduleOrThrow(classId, new ProposedPlan(
                planStart, planEnd, opensAt, dueAt, resubAt, reviewAt, List.of()));

        Instant now = serverTime.now();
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
        if (command.exceptionId() != null && exceptionCommand != null) {
            exceptionCommand.resolvePlanAdjustment(
                    new Scope(classId, command.projectId(), null),
                    command.exceptionId(),
                    new Evidence(reason, now, "COURSE_CLASS", classId, beforeJson, afterJson));
        }

        auditLogWriter.record(new AuditEvent(
                "ADJUST_CLASS_PLAN",
                "COURSE_CLASS",
                classId,
                existing.status().name(),
                existing.status().name(),
                reason,
                "{\"before\":" + beforeJson + ",\"after\":" + afterJson + "}"));
    }

    /** UC-060, AT22.4, AT22.8, AT22.9, AT22.10, AT22.12: Đối chiếu và kết thúc lớp (ACTIVE -> CLOSED). */
    @Transactional
    public void closeClass(Long classId) {
        requireAdmin();
        CourseClassDetail detail = classRepository.findDetailByIdForUpdate(classId)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
        if (detail.status() != ClassStatus.ACTIVE) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }

        List<String> blockers = new ArrayList<>();
        // AT22.12: Phải có mốc mở đăng ký thực tế mới được kết thúc lớp
        if (detail.registrationActualOpenAt() == null) {
            blockers.add("Lớp chưa từng mở đăng ký thực tế nên không thể kết thúc.");
        }

        ProjectQuery projectQuery = projectQueryProvider.getIfAvailable();
        if (projectQuery != null) {
            ClosureReadiness readiness = projectQuery.getClosureReadiness(classId);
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
        }

        BusinessExceptionQuery exceptionQuery = exceptionQueryProvider.getIfAvailable();
        if (exceptionQuery != null) {
            List<ExceptionSummary> openExceptions = exceptionQuery.getOpenExceptions(classId);
            if (!openExceptions.isEmpty()) {
                blockers.add("Còn " + openExceptions.size() + " ngoại lệ cấp lớp/hồ sơ chưa xử lý xong.");
            }
        }

        GradingQuery gradingQuery = gradingQueryProvider.getIfAvailable();
        if (gradingQuery != null) {
            GradingSummary grading = gradingQuery.getClassGradingSummary(classId, new ReportFilter(null, null, null));
            if (grading.waitingForGrading() > 0) {
                blockers.add("Còn " + grading.waitingForGrading() + " hồ sơ đã nộp cuối kỳ chưa chấm xong.");
            }
            if (grading.waitingForPublication() > 0) {
                blockers.add("Còn " + grading.waitingForPublication() + " bảng điểm đã chốt chưa công bố.");
            }
        }

        if (!blockers.isEmpty()) {
            throw new LifecycleBlockException(blockers);
        }

        Instant now = serverTime.now();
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
        if (detail.coordinatorId() == null) {
            blockers.add("Lớp chưa được chỉ định Giảng viên phụ trách.");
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

        EnrollmentQuery enrollmentQuery = enrollmentQueryProvider.getIfAvailable();
        if (enrollmentQuery != null) {
            EnrollmentSummary enrollment = enrollmentQuery.getEnrollmentSummary(detail.id());
            if (enrollment.inScopeCount() <= 0) {
                blockers.add("Lớp chưa có danh sách Sinh viên tham gia.");
            } else if (!enrollment.feasible()
                    || !GroupSizeFeasibility.isFeasible(enrollment.inScopeCount(), detail.minMembers(), detail.maxMembers())) {
                blockers.add("Sĩ số lớp (" + enrollment.inScopeCount() + " sinh viên) không thể chia hết với cấu hình nhóm "
                        + detail.minMembers() + "–" + detail.maxMembers() + " sinh viên.");
            }
            warnings.addAll(enrollment.warnings());
        }

        AssignmentQuery assignmentQuery = assignmentQueryProvider.getIfAvailable();
        if (assignmentQuery != null) {
            CapacitySummary capacity = assignmentQuery.getCapacitySummary(detail.id());
            if (capacity.availableSlots() < capacity.minGroups()) {
                blockers.add("Thiếu năng lực hướng dẫn: hiện chỉ có " + capacity.availableSlots()
                        + " suất trống, thấp hơn số nhóm tối thiểu (" + capacity.minGroups() + ").");
            } else if (capacity.availableSlots() < capacity.maxGroups()) {
                warnings.add("Cảnh báo nguồn lực hướng dẫn: có " + capacity.availableSlots()
                        + " suất trống cho khoảng " + capacity.minGroups() + "–" + capacity.maxGroups() + " nhóm.");
            }
            warnings.addAll(capacity.warnings());
        }

        MilestoneQuery milestoneQuery = milestoneQueryProvider.getIfAvailable();
        if (milestoneQuery != null) {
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
    }

    private void checkMilestoneScheduleOrThrow(Long classId, ProposedPlan proposedPlan) {
        MilestoneQuery milestoneQuery = milestoneQueryProvider.getIfAvailable();
        if (milestoneQuery == null) {
            return;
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
        Long userId = currentUser.requireUserId();
        AccountRecord account = authAccountRepository.findByUserId(userId)
                .orElseThrow(() -> new ContractException(ErrorCode.ACCESS_DENIED));
        if (!account.enabled() || account.mustChangePassword()) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        return account;
    }

    private static String jsonString(@Nullable Instant instant) {
        return instant == null ? "null" : "\"" + instant + "\"";
    }
}
