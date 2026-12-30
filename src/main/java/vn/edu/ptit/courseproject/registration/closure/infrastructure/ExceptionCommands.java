package vn.edu.ptit.courseproject.registration.closure.infrastructure;

import java.sql.Timestamp;
import static vn.edu.ptit.courseproject.registration.group.infrastructure.GroupStore.lockClass;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import vn.edu.ptit.courseproject.registration.contracts.dto.*;
import vn.edu.ptit.courseproject.shared.exception.*;
import vn.edu.ptit.courseproject.shared.pagination.*;
import vn.edu.ptit.courseproject.shared.time.ServerTime;
import vn.edu.ptit.courseproject.academic.contracts.command.AuditLogWriter;
import vn.edu.ptit.courseproject.academic.contracts.dto.AuditEvent;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.registration.contracts.command.BusinessExceptionCommand;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import static vn.edu.ptit.courseproject.registration.contracts.dto.ExceptionType.*;

public record ExceptionCommands(JdbcClient db,ClassQuery classes,ServerTime time,AuditLogWriter audit,
        EventAuthorization authorization) implements BusinessExceptionCommand {

    /** Requires a trusted scheduled event or the authorized actor and verified schedule evidence. */
    @FunctionalInterface
    public interface EventAuthorization {
        Optional<Long> verify(Scope scope,ExceptionType type,boolean resolving,Evidence evidence);
    }

    private static final tools.jackson.databind.json.JsonMapper JSON = tools.jackson.databind.json.JsonMapper.builder().build();

    private static ContractException invalid() { return new ContractException(ErrorCode.INVALID_STATE); }

    private Scope project(long project) {
        var classroom=db.sql("select g.class_id from student_groups g join projects p on p.group_id=g.id where p.id=?")
                .param(project).query(Long.class).optional().orElseThrow(ExceptionCommands::invalid);
        return new Scope(classroom,project,null);
    }

    private Long check(Scope scope,ExceptionType type,Evidence evidence,boolean resolving,Instant opening) {
        if (!TransactionSynchronizationManager.isActualTransactionActive()
                || TransactionSynchronizationManager.isCurrentTransactionReadOnly()) throw invalid();
        lockClass(db,scope.classId());
        var state=classes.getClassState(scope.classId());
        var actor=authorization.verify(scope,type,resolving,evidence);
        if (state.status()==ClassStatus.CLOSED || evidence.reason().isBlank() ||
                evidence.occurredAt().isAfter(time.now())) throw invalid();
        if (type==REGISTRATION_NOT_OPENED && (resolving ?
                opening==null || !opening.equals(state.actualOpenAt()) : state.actualOpenAt()!=null)) throw invalid();
        if (scope.projectId()!=null && !project(scope.projectId()).classId().equals(scope.classId())) throw invalid();
        if (scope.studentId()!=null) {
            boolean valid=db.sql("""
                    select exists(select 1 from class_students s where s.class_id=? and s.student_id=?
                      and (cast(? as bigint) is null or exists(select 1 from group_members m join projects p
                        on p.group_id=m.group_id where p.id=? and m.student_id=s.student_id)))
                    """).params(scope.classId(),scope.studentId()).param(scope.projectId()).param(scope.projectId())
                    .query(Boolean.class).single();
            if (!valid) throw invalid();
        }
        return actor.orElse(null);
    }

    private Optional<ExceptionSummary> find(Scope s,ExceptionType type,Long key) {
        return db.sql("""
                select id,reason,recorded_at from business_exceptions where class_id=? and exception_type=?
                and project_id is not distinct from cast(? as bigint) and student_id is not distinct from cast(? as bigint)
                and (cast(? as bigint) is null or id=?) and resolved_at is null order by id limit 1 for update
                """).params(s.classId(),type.name()).param(s.projectId()).param(s.studentId()).param(key).param(key)
                .query((rs,i)->new ExceptionSummary(rs.getLong(1),s,type,rs.getString(2),rs.getTimestamp(3).toInstant())).optional();
    }

    private ExceptionSummary record(Scope s,ExceptionType type,Evidence evidence,Long assignment) {
        var actor=check(s,type,evidence,false,null);
        if (assignment!=null) {
            var active=db.sql("select id from supervisor_assignments where project_id=? and ended_at is null for update")
                    .param(s.projectId()).query(Long.class).optional();
            if (active.isEmpty() || !assignment.equals(active.get())) throw new ContractException(ErrorCode.VERSION_CONFLICT);
        }
        var previous=find(s,type,null);
        if (previous.isPresent()) return previous.get();
        var at=Timestamp.from(time.now());
        var id=db.sql("""
                insert into business_exceptions(class_id,project_id,student_id,exception_type,reason,
                    recorded_by,recorded_at,created_at,updated_at) values(?,?,?,?,?,?,?,?,?) returning id
                """).param(s.classId()).param(s.projectId()).param(s.studentId()).params(type.name(),evidence.reason())
                .param(actor).params(at,at,at).query(Long.class).single();
        audit.record(new AuditEvent("EXCEPTION_OPEN","business_exceptions",id,null,"OPEN",evidence.reason(),JSON.writeValueAsString(evidence)));
        return new ExceptionSummary(id,s,type,evidence.reason(),at.toInstant());
    }

    private Resolution resolve(Scope s,ExceptionType type,Long id,Evidence evidence,Instant opening) {
        var actor=check(s,type,evidence,true,opening);
        var current=find(s,type,id).orElseThrow(ExceptionCommands::invalid);
        var at=Timestamp.from(time.now());
        if (db.sql("""
                update business_exceptions set resolved_by=?,resolved_at=?,resolution_note=?,updated_at=?
                where id=? and resolved_at is null
                """).param(actor).params(at,evidence.reason(),at,current.exceptionId()).update()!=1) throw invalid();
        audit.record(new AuditEvent("EXCEPTION_RESOLVE","business_exceptions",current.exceptionId(),
                "OPEN","RESOLVED",evidence.reason(),JSON.writeValueAsString(evidence)));
        return new Resolution(current.exceptionId(),at.toInstant(),evidence.reason());
    }

    @Override public ExceptionSummary recordRegistrationOpeningBlock(Long classroom,Evidence evidence) {
        return record(new Scope(classroom,null,null),REGISTRATION_NOT_OPENED,evidence,null);
    }
    @Override public Resolution resolveRegistrationOpeningBlock(Long classroom,Instant opened,Evidence evidence) {
        return resolve(new Scope(classroom,null,null),REGISTRATION_NOT_OPENED,null,evidence,opened);
    }
    @Override public ExceptionSummary recordPlanAdjustment(Scope scope,Evidence evidence) {
        return record(scope,PLAN_ADJUSTMENT,evidence,null);
    }
    @Override public Resolution resolvePlanAdjustment(Scope scope,Long id,Evidence evidence) {
        return resolve(scope,PLAN_ADJUSTMENT,Objects.requireNonNull(id),evidence,null);
    }
    @Override public ExceptionSummary recordSubmissionOpportunityIssue(Long project,Long assignment,Evidence evidence) {
        return record(project(project),LATE_ASSIGNMENT_SUBMISSION,evidence,Objects.requireNonNull(assignment));
    }
    @Override public Resolution resolveSubmissionOpportunityIssue(Long project,Long id,Evidence evidence) {
        return resolve(project(project),LATE_ASSIGNMENT_SUBMISSION,Objects.requireNonNull(id),evidence,null);
    }
}
