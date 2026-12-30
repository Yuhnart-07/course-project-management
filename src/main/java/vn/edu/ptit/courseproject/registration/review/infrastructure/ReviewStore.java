package vn.edu.ptit.courseproject.registration.review.infrastructure;

import java.sql.Timestamp;
import static vn.edu.ptit.courseproject.registration.group.infrastructure.GroupStore.lockClass;
import java.time.Duration;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Repository;
import vn.edu.ptit.courseproject.shared.exception.*;
import static vn.edu.ptit.courseproject.registration.review.application.StaffAccess.checkVersion;

@Repository
public class ReviewStore {
    private final JdbcClient db;
    public ReviewStore(@Lazy JdbcClient db) { this.db=db; }

    public record Entry(long project,int version,String status,String team,long revision,int number,long topic,
            String title,String description,String objectives,String scope,boolean taken,boolean active,
            Long decision,Timestamp due) {}
    public record History(long project,int number,String title,String outcome,String reason,Timestamp due) {}

    public List<Entry> queue(long classroom) {
        return db.sql("""
                select p.id project,p.version,p.status,g.name team,r.id revision,r.revision_no number,
                  r.topic_id topic,r.title_snapshot title,r.description_snapshot description,
                  r.objectives_snapshot objectives,r.scope_snapshot scope,t.active,
                  exists(select 1 from topic_approvals a where a.topic_id=t.id) taken,d.id decision,
                  coalesce((select max(due_after) from registration_extensions e
                    where e.decision_id=d.id),d.resubmit_due_at) due
                from projects p join student_groups g on p.group_id=g.id
                join lateral (select * from registrations where project_id=p.id
                  order by revision_no desc limit 1) r on true
                join topics t on r.topic_id=t.id and t.class_id=g.class_id
                left join lateral (select * from review_decisions where registration_id=r.id
                  order by id desc limit 1) d on true
                where g.class_id=? and g.dissolved_at is null
                  and p.status in ('SUBMITTED','REVISION_REQUIRED','REJECTED')
                order by r.submitted_at,p.id
                """).param(classroom).query(Entry.class).list();
    }

    public List<History> history(long classroom) {
        return db.sql("""
                select p.id project,r.revision_no number,r.title_snapshot title,d.decision outcome,d.reason,
                  d.resubmit_due_at due from student_groups g join projects p on p.group_id=g.id
                  join registrations r on r.project_id=p.id join review_decisions d on d.registration_id=r.id
                  where g.class_id=? order by d.id desc
                """).param(classroom).query(History.class).list();
    }

    public Entry lock(long classroom,long project) {
        // Approval also records exceptions for competing projects. Lock their common
        // roster before individual projects so a foreign key check cannot invert locks.
        lockClass(db,classroom);
        var topic=db.sql("""
                select r.topic_id from projects p join student_groups g on g.id=p.group_id
                join lateral (select topic_id from registrations where project_id=p.id
                  order by revision_no desc limit 1) r on true
                where p.id=? and g.class_id=? and g.dissolved_at is null
                for update of p
                """).params(project,classroom).query(Long.class).optional()
                .orElseThrow(() -> new ContractException(ErrorCode.ACCESS_DENIED));
        db.sql("select id from topics where id=? and class_id=? for update")
                .params(topic,classroom).query(Long.class).single();
        return queue(classroom).stream().filter(e -> e.project()==project).findFirst()
                .orElseThrow(() -> new ContractException(ErrorCode.VERSION_CONFLICT));
    }

    public void blocked(long classroom,Entry e,long actor,String reason,Timestamp now) {
        db.sql("""
                insert into business_exceptions(class_id,project_id,exception_type,reason,recorded_by,
                    recorded_at,created_at,updated_at)
                select ?,?,'RESUBMISSION_OPPORTUNITY',?,?,?,?,?
                where not exists (select 1 from business_exceptions where project_id=?
                    and exception_type='RESUBMISSION_OPPORTUNITY' and resolved_at is null)
                """).params(classroom,e.project(),reason,actor,now,now,now,e.project()).update();
    }

    public void resolve(Entry e,long actor,Timestamp now,String note) {
        db.sql("""
                update business_exceptions set resolved_at=?,resolved_by=?,resolution_note=?,updated_at=?
                where project_id=? and exception_type='RESUBMISSION_OPPORTUNITY' and resolved_at is null
                """).params(now,actor,note,now,e.project()).update();
    }

    public long decide(Entry e,long staff,String outcome,String reason,Timestamp now,Timestamp due,Duration duration) {
        long decision = db.sql("""
                insert into review_decisions(registration_id,reviewer_id,decision,reason,decided_at,
                  previous_decision_id,notified_at,resubmit_due_at,required_resend_duration,created_at)
                values(?,?,?,?,?,?,?,?,? * interval '1 second',?) returning id
                """).params(e.revision(),staff,outcome,reason,now).param(e.decision()).param(now)
                .param(due).param(duration.toSeconds()).param(now).query(Long.class).single();
        if (outcome.equals("APPROVED")) {
            checkVersion(db.sql("""
                    insert into topic_approvals(topic_id,project_id,decision_id,created_at)
                    values(?,?,?,?) on conflict do nothing
                    """).params(e.topic(),e.project(),decision,now).update()==1);
        }
        update(e,outcome,now);
        resolve(e,staff,now,due==null ? "Hồ sơ đã được duyệt" : "Đã thông báo hạn gửi lại " + due);
        return decision;
    }

    public void extend(Entry e,long actor,Timestamp now,Timestamp due,String reason) {
        logExtension(e.project(),e.decision(),e.due(),actor,now,due,reason);
        update(e,e.status(),now);
        resolve(e,actor,now,"Gia hạn gửi lại đến " + due);
    }

    public void logExtension(long project,long decision,Timestamp before,long actor,Timestamp now,Timestamp due,String reason) {
        db.sql("""
                insert into registration_extensions(project_id,decision_id,due_before,due_after,
                    changed_by,changed_at,reason,created_at) values(?,?,?,?,?,?,?,?)
                """).params(project,decision).param(before).params(due,actor,now,reason,now).update();
    }

    private void update(Entry e,String status,Timestamp at) {
        checkVersion(db.sql("update projects set status=?,version=version+1,updated_at=? where id=? and version=?")
                .params(status,at,e.project(),e.version()).update()==1);
    }
}
