package vn.edu.ptit.courseproject.registration.registrationrequest.infrastructure;

import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.simple.JdbcClient;
import vn.edu.ptit.courseproject.academic.contracts.command.AuditLogWriter;
import vn.edu.ptit.courseproject.academic.contracts.dto.AccountSummary;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.contracts.query.AccountQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.LecturerQuery;
import vn.edu.ptit.courseproject.registration.closure.infrastructure.ExceptionCommands;
import vn.edu.ptit.courseproject.registration.contracts.dto.Evidence;
import vn.edu.ptit.courseproject.registration.contracts.dto.ExceptionType;
import vn.edu.ptit.courseproject.assessment.contracts.query.AssessmentEvidenceQuery;
import vn.edu.ptit.courseproject.registration.contracts.dto.Scope;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

/**
 * Top-level class (không gắn {@code @Configuration} để tránh bị {@code processMemberClasses()}
 * đánh giá sớm trước {@code @Import} của test và trước {@code DeferredImportSelector}).
 */
@ConditionalOnBean({AccountQuery.class, ClassQuery.class, LecturerQuery.class, AuditLogWriter.class})
@ConditionalOnProperty(name = "courseproject.integration.registration-providers.enabled",
        havingValue = "true", matchIfMissing = true)
class RegistrationProviderBeans {

    @Bean
    RegistrationReader registrationReader(JdbcClient db,
                                          ClassQuery classes,
                                          LecturerQuery lecturers,
                                          AccountQuery accounts,
                                          CurrentUser current,
                                          ServerTime time) {
        return new RegistrationReader(db, classes, lecturers, accounts, current, time, accounts::getStudentCodes);
    }

    @Bean
    ProjectTransitions projectTransitions(JdbcClient db, AssessmentEvidenceQuery proof,
                                          CurrentUser current,
                                          ClassQuery classes,
                                          AccountQuery accounts,
                                          AuditLogWriter audit,
                                          ServerTime time) {
        ProjectTransitions.AssessmentCheck check = (project, assignment, evidence) ->
                proof.verify(project, assignment, evidence.target(), evidence.submissionId(),
                        evidence.sheetId(), evidence.sheetVersion(), evidence.finalizationId());
        return new ProjectTransitions(db, current, classes, accounts, audit, time, check);
    }

    @Bean
    ExceptionCommands exceptionCommands(JdbcClient db,
                                        ClassQuery classes,
                                        ServerTime time,
                                        AuditLogWriter audit,
                                        CurrentUser current,
                                        AccountQuery accounts,
                                        LecturerQuery lecturers) {
        ExceptionCommands.EventAuthorization auth = (scope, type, resolving, evidence) ->
                authorizeEvent(scope, type, resolving, evidence, current, accounts, lecturers, classes);
        return new ExceptionCommands(db, classes, time, audit, auth);
    }

    @Bean
    JdbcProjectLocks projectLocks(org.springframework.jdbc.core.JdbcTemplate jdbc, CurrentUser current) {
        return new JdbcProjectLocks(jdbc, current);
    }

    private static Optional<Long> authorizeEvent(Scope scope, ExceptionType type, boolean resolving,
                                                 Evidence evidence, CurrentUser current,
                                                 AccountQuery accounts, LecturerQuery lecturers, ClassQuery classes) {
        if (evidence == null || evidence.entityType() == null || evidence.entityType().isBlank()) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        if (type == ExceptionType.REGISTRATION_NOT_OPENED) {
            Optional<Long> maybeActor = current.userId();
            if (maybeActor.isEmpty()) {
                if (!classes.isRegistrationOpeningTask(scope.classId())) throw new ContractException(ErrorCode.ACCESS_DENIED);
                return Optional.empty();
            }
            AccountSummary actor = accounts.getAccount(maybeActor.get());
            if (!actor.enabled()) {
                throw new ContractException(ErrorCode.ACCESS_DENIED);
            }
            boolean allowed = actor.userType() == UserType.ADMIN
                    || (actor.userType() == UserType.LECTURER
                    && lecturers.isCurrentCoordinator(scope.classId(), actor.userId()));
            if (!allowed) {
                throw new ContractException(ErrorCode.ACCESS_DENIED);
            }
            return Optional.of(actor.userId());
        }
        long actorId = current.requireUserId();
        AccountSummary actor = accounts.getAccount(actorId);
        if (!actor.enabled()) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        if (type == ExceptionType.PLAN_ADJUSTMENT) {
            boolean coordinatorRequest = !resolving && actor.userType() == UserType.LECTURER
                    && lecturers.isCurrentCoordinator(scope.classId(), actorId);
            if (actor.userType() != UserType.ADMIN && !coordinatorRequest) {
                throw new ContractException(ErrorCode.ACCESS_DENIED);
            }
            return Optional.of(actorId);
        }
        if (type == ExceptionType.LATE_ASSIGNMENT_SUBMISSION) {
            if (actor.userType() != UserType.LECTURER
                    || !lecturers.isCurrentCoordinator(scope.classId(), actorId)) {
                throw new ContractException(ErrorCode.ACCESS_DENIED);
            }
            if (resolving && (evidence.after() == null || evidence.after().isBlank())) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
            return Optional.of(actorId);
        }
        throw new ContractException(ErrorCode.ACCESS_DENIED);
    }
}
