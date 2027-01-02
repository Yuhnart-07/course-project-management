package vn.edu.ptit.courseproject.registration.closure.infrastructure;

import java.sql.Timestamp;
import java.util.List;
import org.springframework.context.annotation.Lazy;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import static vn.edu.ptit.courseproject.registration.review.application.StaffAccess.checkVersion;

@Repository
public class ClosureStore {
    private final JdbcClient db;
    public ClosureStore(@Lazy JdbcClient db) { this.db=db; }

    public record Case(long project,long groupId,String team,String status,int version,Long revision,Integer revisionNo,
            Long requirement,String reason,Timestamp notified,Timestamp due,boolean enough,boolean blocked) {}

    public List<Case> cases(long classroom,boolean lock) {
        return db.sql("""
                select p.id project,g.id group_id,g.name team,p.status,p.version,r.id revision,r.revision_no revision_no,
                    d.id requirement,d.reason,d.notified_at notified,
                    greatest(d.resubmit_due_at,(select max(due_after) from registration_extensions x
                         where x.project_id=p.id and (x.decision_id=d.id or x.decision_id is null))) due,
                    coalesce(d.resubmit_due_at>=d.notified_at+d.required_resend_duration
                      and (p.status<>'SUBMITTED' or r.submitted_at>=d.notified_at),false) enough,
                    (p.status in ('SUBMITTED','REVISION_REQUIRED') and exists(
                       select 1 from topics t where t.id=r.topic_id and (not t.active or exists (
                         select 1 from topic_approvals a where a.topic_id=t.id and a.project_id<>p.id))))
                    or exists(select 1 from business_exceptions b where b.class_id=g.class_id and b.resolved_at is null
                      and (b.project_id=p.id or (b.project_id is null and (b.student_id is null or
                        b.student_id in (select student_id from group_members where group_id=g.id and ended_at is null))))) blocked
                from student_groups g join projects p on g.id=p.group_id
                left join lateral (select * from registrations where project_id=p.id
                  order by revision_no desc limit 1) r on true
                left join lateral (select q.* from review_decisions q join registrations rr on rr.id=q.registration_id
                    where rr.project_id=p.id and rr.revision_no=r.revision_no-(case when p.status='SUBMITTED' then 1 else 0 end)
                    and q.decision in ('REVISION_REQUIRED','REJECTED') order by q.id desc limit 1) d on true
                where g.class_id=? and g.dissolved_at is null
                    and p.status in ('DRAFT','SUBMITTED','REVISION_REQUIRED','REJECTED','APPROVED','IN_PROGRESS')
                order by p.id
                """+(lock?" for update of p":"")).param(classroom).query(Case.class).list();
    }

    public boolean blocked(long classroom,long student,Timestamp now) {
        return db.sql("""
                select exists(select 1 from business_exceptions where class_id=? and resolved_at is null
                    and (student_id=? or (student_id is null and project_id is null)))
                or exists(select 1 from registration_extensions x join projects p on x.project_id=p.id
                    join student_groups g on p.group_id=g.id where g.class_id=? and x.due_after>=?
                    and p.status in ('REVISION_REQUIRED','REJECTED','SUBMITTED')
                    and (x.decision_id is null or x.decision_id=(
                    select d.id from review_decisions d join registrations r on r.id=d.registration_id
                    where r.project_id=p.id order by r.revision_no desc,d.id desc limit 1)))
                """).params(classroom,student,classroom,now).query(Boolean.class).single();
    }

    public void absent(long classroom,long student,long actor,String reason,Timestamp at) {
        checkVersion(db.sql("""
                update class_students set non_participation_at=?,non_participation_by=?,
                    non_participation_reason=?,updated_at=? where class_id=? and student_id=? and in_scope
                    and non_participation_at is null and not exists (
                        select 1 from group_members where student_id=? and class_id=? and ended_at is null)
                """).params(at,actor,reason,at,classroom,student,student,classroom).update()==1);
    }

    public void close(Case c,long actor,String reason,Timestamp now) {
        db.sql("""
                insert into project_closures(project_id,from_status,confirmed_by,confirmed_at,reason,
                    evaluated_registration_id,prior_requirement_id,notified_at,applied_resubmit_due_at,created_at)
                values(?,?,?,?,?,?,?,?,?,?)
                """).params(c.project(),c.status(),actor,now,reason).param(c.revision()).param(c.requirement())
                .param(c.notified()).param(c.due()).param(now).update();
        db.sql("update supervisor_assignments set ended_at=?,updated_at=? where project_id=? and ended_at is null")
                .params(now,now,c.project()).update();
        checkVersion(db.sql("""
                update projects set status='NOT_COMPLETED',version=version+1,updated_at=? where id=? and version=?
                """).params(now,c.project(),c.version()).update()==1);
    }
}
