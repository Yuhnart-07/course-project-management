package vn.edu.ptit.courseproject.registration.registrationrequest.infrastructure;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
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
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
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
                                          NamedParameterJdbcTemplate namedJdbc,
                                          ClassQuery classes,
                                          LecturerQuery lecturers,
                                          AccountQuery accounts,
                                          CurrentUser current,
                                          ServerTime time) {
        Function<Set<Long>, Map<Long, String>> studentCodes = ids -> {
            if (ids == null || ids.isEmpty()) {
                return Map.of();
            }
            Map<Long, String> map = new HashMap<>();
            namedJdbc.query("""
                    select user_id, student_code
                    from student_profiles
                    where user_id in (:ids)
                    """, new MapSqlParameterSource("ids", ids), rs -> {
                map.put(rs.getLong("user_id"), rs.getString("student_code"));
            });
            return map;
        };
        return new RegistrationReader(db, classes, lecturers, accounts, current, time, studentCodes);
    }

    @Bean
    ProjectTransitions projectTransitions(JdbcClient db,
                                          CurrentUser current,
                                          ClassQuery classes,
                                          AccountQuery accounts,
                                          AuditLogWriter audit,
                                          ServerTime time) {
        ProjectTransitions.AssessmentCheck check = (project, assignment, evidence) ->
                verifyAssessmentEvidence(db, project, assignment, evidence);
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
                authorizeEvent(scope, type, resolving, evidence, current, accounts, lecturers);
        return new ExceptionCommands(db, classes, time, audit, auth);
    }

    private static void verifyAssessmentEvidence(JdbcClient db, long project, long assignment,
                                                 ProjectTransitions.Evidence evidence) {
        ProjectStatus target = evidence.target();
        if (target == ProjectStatus.FINAL_SUBMITTED) {
            boolean ok = db.sql("""
                    select exists(
                        select 1 from submissions s
                        join milestones m on m.id = s.milestone_id
                        where s.id = ? and s.project_id = ? and m.type = 'FINAL'
                    )
                    """).params(evidence.submissionId(), project).query(Boolean.class).single();
            if (!ok) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
            return;
        }
        if (target == ProjectStatus.GRADING && evidence.finalizationId() == null) {
            boolean ok = db.sql("""
                    select exists(
                        select 1 from grade_sheets
                        where id = ? and project_id = ? and final_submission_id = ?
                          and grading_assignment_id = ? and status = 'DRAFT'
                    )
                    """).params(evidence.sheetId(), project, evidence.submissionId(), assignment)
                    .query(Boolean.class).single();
            if (!ok) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
            return;
        }
        record SheetSnapshot(long projectId, long assignmentId, String status, int version,
                             Long currentFinalizationId, Long publishedFinalizationId) {}
        SheetSnapshot sheet = db.sql("""
                select project_id, grading_assignment_id assignment_id, status, version,
                       current_finalization_id, published_finalization_id
                from grade_sheets where id = ?
                """).param(evidence.sheetId()).query(SheetSnapshot.class).optional()
                .orElseThrow(() -> new ContractException(ErrorCode.INVALID_STATE));
        if (sheet.projectId() != project) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        Integer expectedBefore = evidence.sheetVersion();
        if (expectedBefore == null || sheet.version() != expectedBefore + 1) {
            throw new ContractException(ErrorCode.VERSION_CONFLICT);
        }
        if (target == ProjectStatus.GRADED) {
            if (!"FINALIZED".equals(sheet.status())) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
            if (sheet.assignmentId() != assignment
                    || !evidence.finalizationId().equals(sheet.currentFinalizationId())) {
                throw new ContractException(ErrorCode.VERSION_CONFLICT);
            }
            boolean finOk = db.sql("""
                    select exists(
                        select 1 from grade_finalizations
                        where id = ? and grade_sheet_id = ? and assignment_id = ?
                    )
                    """).params(evidence.finalizationId(), evidence.sheetId(), assignment)
                    .query(Boolean.class).single();
            if (!finOk) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
        } else if (target == ProjectStatus.GRADING) {
            if (!"DRAFT".equals(sheet.status()) || sheet.currentFinalizationId() != null) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
            boolean returnOk = db.sql("""
                    select exists(
                        select 1 from grade_returns r
                        join grade_finalizations gf on gf.id = r.finalization_id
                        where r.finalization_id = ? and gf.grade_sheet_id = ?
                    )
                    """).params(evidence.finalizationId(), evidence.sheetId())
                    .query(Boolean.class).single();
            if (!returnOk) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
        } else if (target == ProjectStatus.COMPLETED) {
            if (!"PUBLISHED".equals(sheet.status())) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
            if (sheet.assignmentId() != assignment
                    || !evidence.finalizationId().equals(sheet.publishedFinalizationId())) {
                throw new ContractException(ErrorCode.VERSION_CONFLICT);
            }
            boolean finOk = db.sql("""
                    select exists(
                        select 1 from grade_finalizations
                        where id = ? and grade_sheet_id = ? and assignment_id = ?
                    )
                    """).params(evidence.finalizationId(), evidence.sheetId(), assignment)
                    .query(Boolean.class).single();
            if (!finOk) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
        } else {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
    }

    private static Optional<Long> authorizeEvent(Scope scope, ExceptionType type, boolean resolving,
                                                 Evidence evidence, CurrentUser current,
                                                 AccountQuery accounts, LecturerQuery lecturers) {
        if (evidence == null || evidence.entityType() == null || evidence.entityType().isBlank()) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        if (type == ExceptionType.REGISTRATION_NOT_OPENED) {
            Optional<Long> maybeActor = current.userId();
            if (maybeActor.isEmpty()) {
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
            if (actor.userType() != UserType.ADMIN) {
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
