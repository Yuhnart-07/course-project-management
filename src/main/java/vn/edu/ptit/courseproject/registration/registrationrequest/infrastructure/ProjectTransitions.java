package vn.edu.ptit.courseproject.registration.registrationrequest.infrastructure;

import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import vn.edu.ptit.courseproject.registration.contracts.dto.*;
import vn.edu.ptit.courseproject.shared.exception.*;
import vn.edu.ptit.courseproject.shared.pagination.*;
import vn.edu.ptit.courseproject.shared.time.ServerTime;
import vn.edu.ptit.courseproject.registration.contracts.command.ProjectCommand;
import vn.edu.ptit.courseproject.academic.contracts.command.AuditLogWriter;
import vn.edu.ptit.courseproject.academic.contracts.dto.AuditEvent;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.contracts.query.*;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import static vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus.*;

/** Invoked inside the Assessment transaction after its own evidence has been locked. */
public class ProjectTransitions implements ProjectCommand {
    public record Evidence(ProjectStatus target,Long submissionId,Long sheetId,Integer sheetVersion,Long finalizationId) {}
    @FunctionalInterface
    public interface AssessmentCheck {
        // Assessment must verify the exact locked evidence. Never infer it from a status alone.
        void verify(long project,long assignment,Evidence evidence);
    }

    private final JdbcClient db;
    private final CurrentUser current;
    private final ClassQuery classes;
    private final AccountQuery accounts;
    private final AuditLogWriter audit;
    private final ServerTime time;
    private final AssessmentCheck assessment;

    public ProjectTransitions(JdbcClient db,CurrentUser current,ClassQuery classes,AccountQuery accounts,
            AuditLogWriter audit,ServerTime time,AssessmentCheck assessment) {
        this.db=db;
        this.current=current;
        this.classes=classes;
        this.accounts=accounts;
        this.audit=audit;
        this.time=time;
        this.assessment=Objects.requireNonNull(assessment);
    }

    @Override public Transition recordFinalSubmission(ProjectRef ref,Long submission) {
        return change(ref,null,new Evidence(FINAL_SUBMITTED,submission,null,null,null),null);
    }

    @Override public Transition beginGrading(ProjectRef ref,Long assignment,Long submission,Long sheet) {
        return change(ref,Objects.requireNonNull(assignment),new Evidence(GRADING,submission,sheet,null,null),null);
    }

    @Override public Transition recordGradeFinalization(ProjectRef ref,Long assignment,SheetRef sheet,Long version) {
        return change(ref,Objects.requireNonNull(assignment),sheetEvidence(GRADED,sheet,version),null);
    }

    @Override public Transition recordGradeReturn(ProjectRef ref,SheetRef sheet,Long version,String reason) {
        return change(ref,null,sheetEvidence(GRADING,sheet,version),reason);
    }

    @Override public Transition completeAfterPublication(ProjectRef ref,SheetRef sheet,Long version,Long assignment) {
        return change(ref,Objects.requireNonNull(assignment),sheetEvidence(COMPLETED,sheet,version),null);
    }

    private Evidence sheetEvidence(ProjectStatus target,SheetRef sheet,Long version) {
        return new Evidence(target,null,sheet.gradeSheetId(),sheet.expectedGradeSheetVersion(),Objects.requireNonNull(version));
    }

    private record State(long classroom,long groupId,ProjectStatus status,int version) {}

    private Transition change(ProjectRef ref,Long expected,Evidence proof,String reason) {
        if (!TransactionSynchronizationManager.isActualTransactionActive() ||
                TransactionSynchronizationManager.isCurrentTransactionReadOnly())
            throw new ContractException(ErrorCode.INVALID_STATE);
        long actor=current.requireUserId();
        var user=accounts.getAccount(actor);
        if (user.userId()!=actor || !user.enabled()) throw new ContractException(ErrorCode.ACCESS_DENIED);
        long id=ref.projectId();
        record Meta(long classroom,long groupId) {}
        var meta=db.sql("select g.class_id classroom,p.group_id from projects p join student_groups g on g.id=p.group_id where p.id=?")
                .param(id).query(Meta.class).optional().orElseThrow(()->new ContractException(ErrorCode.ACCESS_DENIED));
        long classroom=meta.classroom();
        var next=proof.target();
        boolean returning=next==GRADING && proof.finalizationId()!=null;
        boolean roleAllowed;
        if (next==FINAL_SUBMITTED) {
            roleAllowed=user.userType()==UserType.STUDENT && db.sql("""
                    select exists(select 1 from group_members m join class_students s
                      on m.class_id=s.class_id and m.student_id=s.student_id
                      where m.group_id=? and m.student_id=? and m.ended_at is null and s.in_scope)
                    """).params(meta.groupId(),actor).query(Boolean.class).single();
        } else if (returning || next==COMPLETED) roleAllowed=user.userType()==UserType.ADMIN;
        else roleAllowed=user.userType()==UserType.LECTURER && db.sql("""
                select exists(select 1 from supervisor_assignments
                  where project_id=? and lecturer_id=? and ended_at is null)
                """).params(id,actor).query(Boolean.class).single();
        if (!roleAllowed) throw new ContractException(ErrorCode.ACCESS_DENIED);
        if (classes.getClassState(classroom).status()!=ClassStatus.ACTIVE)
            throw new ContractException(ErrorCode.INVALID_STATE);
        var state=db.sql("""
                select g.class_id classroom,p.group_id,p.status,p.version from projects p
                join student_groups g on g.id=p.group_id where p.id=? and g.class_id=?
                and g.membership_locked_at is not null and g.dissolved_at is null for update of p
                """).params(id,classroom).query(State.class).optional()
                .orElseThrow(()->new ContractException(ErrorCode.INVALID_STATE));
        var assignment=db.sql("""
                select id assignment_id,lecturer_id,started_at,ended_at from supervisor_assignments
                where project_id=? and ended_at is null for update
                """).param(id).query(Assignment.class).optional()
                .orElseThrow(()->new ContractException(ErrorCode.INVALID_STATE));
        if (next!=FINAL_SUBMITTED && !returning && next!=COMPLETED && assignment.lecturerId()!=actor)
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        if (ref.expectedProjectVersion()!=state.version() || (expected!=null && !expected.equals(assignment.assignmentId())))
            throw new ContractException(ErrorCode.VERSION_CONFLICT);
        if (returning && (reason==null || reason.isBlank() || reason.codePointCount(0,reason.length())>2000))
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        boolean legal=switch(next) {
            case FINAL_SUBMITTED -> state.status()==IN_PROGRESS || state.status()==FINAL_SUBMITTED;
            case GRADING -> returning ? state.status()==GRADED : state.status()==FINAL_SUBMITTED;
            case GRADED -> state.status()==GRADING;
            case COMPLETED -> state.status()==GRADED;
            default -> false;
        };
        if (!legal) throw new ContractException(ErrorCode.INVALID_STATE);
        if (proof.finalizationId()==null && (proof.submissionId()==null || proof.submissionId()<=0)
                || next!=FINAL_SUBMITTED && (proof.sheetId()==null || proof.sheetId()<=0)
                || proof.finalizationId()!=null && proof.finalizationId()<=0)
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        assessment.verify(id,assignment.assignmentId(),proof);
        var at=Timestamp.from(time.now());
        if (db.sql("update projects set status=?,version=version+1,updated_at=? where id=? and version=?")
                .params(next.name(),at,id,state.version()).update()!=1) throw new ContractException(ErrorCode.VERSION_CONFLICT);
        if (next==COMPLETED) {
            if (db.sql("update supervisor_assignments set ended_at=?,updated_at=? where id=? and ended_at is null")
                    .params(at,at,assignment.assignmentId()).update()!=1) throw new ContractException(ErrorCode.VERSION_CONFLICT);
        }
        audit.record(new AuditEvent("PROJECT_TRANSITION","projects",id,state.status().name(),next.name(),reason,
                "{\"assignmentId\":"+assignment.assignmentId()+",\"submissionId\":"+proof.submissionId()
                +",\"sheetId\":"+proof.sheetId()+",\"finalizationId\":"+proof.finalizationId()+"}"));
        return new Transition(id,state.status(),next,state.version()+1,next==COMPLETED?assignment.assignmentId():null);
    }
}
