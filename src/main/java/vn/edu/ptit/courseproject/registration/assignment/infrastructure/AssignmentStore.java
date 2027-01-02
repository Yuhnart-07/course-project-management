package vn.edu.ptit.courseproject.registration.assignment.infrastructure;

import java.sql.Timestamp;
import static vn.edu.ptit.courseproject.registration.group.infrastructure.GroupStore.lockClass;
import java.util.List;
import org.springframework.context.annotation.Lazy;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import static vn.edu.ptit.courseproject.registration.review.application.StaffAccess.checkVersion;

@Repository
public class AssignmentStore {
    private final JdbcClient db;
    public AssignmentStore(@Lazy JdbcClient db) { this.db=db; }
    public record Entry(long project,String team,String status,int version,Long assignment,Long lecturer,String title) {}

    public List<Entry> list(long classroom,boolean lock) {
        if (lock) lockClass(db,classroom);
        return db.sql("""
                select p.id project,g.name team,p.status,p.version,a.id assignment,a.lecturer_id lecturer,
                    (select r.title_snapshot from registrations r where r.project_id=p.id
                     order by r.revision_no desc limit 1) title
                from projects p join student_groups g on p.group_id=g.id
                left join supervisor_assignments a on a.project_id=p.id and a.ended_at is null
                where g.class_id=? and g.dissolved_at is null
                and p.status in ('APPROVED','IN_PROGRESS','FINAL_SUBMITTED','GRADING','GRADED')
                order by p.id
                """+(lock?" for update of p":"")).param(classroom).query(Entry.class).list();
    }

    public long assign(Entry e,long lecturer,long actor,String reason,Timestamp now) {
        if (e.assignment()!=null) checkVersion(db.sql("""
                update supervisor_assignments set ended_at=?,updated_at=? where id=? and ended_at is null
                """).params(now,now,e.assignment()).update()==1);
        long id=db.sql("""
                insert into supervisor_assignments(project_id,lecturer_id,assigned_by,started_at,reason,created_at,updated_at)
                values(?,?,?,?,?,?,?) returning id
                """).params(e.project(),lecturer,actor,now,reason,now,now).query(Long.class).single();
        checkVersion(db.sql("""
                update projects set status=case when status='APPROVED' then 'IN_PROGRESS' else status end,
                   version=version+1,updated_at=? where id=? and version=?
                """).params(now,e.project(),e.version()).update()==1);
        return id;
    }

    public void exception(long classroom,long project,long actor,String type,String reason,Timestamp now) {
        db.sql("""
                insert into business_exceptions(class_id,project_id,exception_type,reason,recorded_by,recorded_at,
                    created_at,updated_at)
                select ?,?,?,?,?,?,?,? where not exists (select 1 from business_exceptions
                  where project_id=? and exception_type=? and resolved_at is null)
                """).params(classroom,project,type,reason,actor,now,now,now,project,type).update();
    }

    public boolean resolved(long project,long actor,Timestamp now) {
        return db.sql("""
                update business_exceptions set resolved_at=?,updated_at=?,resolved_by=?,
                    resolution_note='Đã ghi phân công hợp lệ'
                where project_id=? and exception_type='SUPERVISOR_CAPACITY' and resolved_at is null
                """).params(now,now,actor,project).update() > 0;
    }
}
