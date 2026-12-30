package vn.edu.ptit.courseproject.registration.enrollment.infrastructure;

import java.sql.Timestamp;
import java.util.List;
import org.springframework.context.annotation.Lazy;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class RosterStore {
    private final JdbcClient db;
    public RosterStore(@Lazy JdbcClient db) { this.db=db; }

    public record Row(long student,String stamp,boolean absent,Long groupId,String team,Long leader,
            boolean locked,String status) {}

    public List<Row> roster(long classroom) {
        return db.sql("""
                select s.student_id student,s.updated_at::text stamp,s.non_participation_at is not null absent,
                  g.id group_id,g.name team,g.leader_id leader,g.membership_locked_at is not null locked,
                  p.status from class_students s left join group_members m on m.student_id=s.student_id
                  and s.class_id=m.class_id and m.ended_at is null
                left join student_groups g on g.id=m.group_id left join projects p on p.group_id=g.id
                where s.class_id=? and s.in_scope order by s.student_id
                """).param(classroom).query(Row.class).list();
    }

    public void include(long classroom,long student,Timestamp at) {
        db.sql("""
                insert into class_students(class_id,student_id,created_at,updated_at) values(?,?,?,?)
                on conflict(class_id,student_id) do update set in_scope=true,updated_at=excluded.updated_at
                """).params(classroom,student,at,at).update();
    }

    public void exclude(long classroom,long student,Timestamp at) {
        db.sql("update class_students set in_scope=false,updated_at=? where class_id=? and student_id=?")
                .params(at,classroom,student).update();
        db.sql("""
                update group_invitations set status='EXPIRED',updated_at=? where status='PENDING'
                and invited_student_id=? and group_id in (select id from student_groups where class_id=?)
                """).params(at,student,classroom).update();
    }

    public void resolveRoster(long classroom,long actor,Timestamp at) {
        db.sql("""
                update business_exceptions set resolved_by=?,resolved_at=?,updated_at=?,
                    resolution_note='Danh sách đã có thể chia nhóm theo cấu hình lớp.'
                where class_id=? and project_id is null and student_id is null
                  and exception_type='ACADEMIC_ROSTER_CHANGE' and resolved_at is null
                """).params(actor,at,at,classroom).update();
    }

    public void exception(long classroom,long actor,String reason,Timestamp at) {
        db.sql("""
                insert into business_exceptions(class_id,exception_type,reason,recorded_by,recorded_at,
                   created_at,updated_at) values(?,'ACADEMIC_ROSTER_CHANGE',?,?,?,?,?) on conflict do nothing
                """).params(classroom,reason,actor,at,at,at).update();
    }
}
