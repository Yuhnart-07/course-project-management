package vn.edu.ptit.courseproject.registration.group.infrastructure;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class GroupStore {
    private final JdbcClient sql;

    public GroupStore(@org.springframework.context.annotation.Lazy JdbcClient sql) {
        this.sql = sql;
    }

    public record Team(long id, String name, long leaderId, boolean locked) {}
    public record Invite(long id, long groupId, String name, long studentId) {}

    public boolean enrolled(long classroom, long user) {
        return sql.sql("""
                select exists(select 1 from class_students where class_id=? and student_id=?
                    and in_scope and non_participation_at is null)
                """).params(classroom, user).query(Boolean.class).single();
    }

    public List<Long> candidates(long classroom) {
        return sql.sql("""
                select s.student_id from class_students s
                where s.class_id=? and s.in_scope and s.non_participation_at is null
                and not exists (select 1 from group_members m where m.class_id=s.class_id
                    and m.student_id=s.student_id and m.ended_at is null)
                order by s.student_id
                """).param(classroom).query(Long.class).list();
    }

    public void lockRoster(long classroom) {
        lockClass(sql,classroom);
    }

    public static void lockClass(JdbcClient sql,long classroom) {
        // The transaction lock also covers an empty roster. Acquire it before
        // locking any individual membership, project, assignment or exception.
        sql.sql("select pg_advisory_xact_lock(hashtextextended('registration:' || cast(? as text),0))")
                .param(classroom).query((rs,i) -> true).single();
        // All competing membership operations in the class lock the same rows in order.
        sql.sql("select student_id from class_students where class_id=? order by student_id for update")
                .param(classroom).query(Long.class).list();
    }

    public Optional<Team> team(long classroom, long student) {
        return sql.sql("""
                select g.id, g.name, g.leader_id, (g.membership_locked_at is not null or p.status <> 'DRAFT') locked
                from group_members m join student_groups g on g.id=m.group_id
                join projects p on p.group_id=g.id
                where m.class_id=? and m.student_id=? and m.ended_at is null and g.dissolved_at is null
                """).params(classroom, student).query(Team.class).optional();
    }

    public List<Long> members(long group) {
        return sql.sql("select student_id from group_members where group_id=? and ended_at is null order by id")
                .param(group).query(Long.class).list();
    }

    public List<Invite> pending(long classroom, long student, long group) {
        return sql.sql("""
                select i.id, g.id group_id, g.name, i.invited_student_id student_id
                from group_invitations i join student_groups g on g.id=i.group_id
                join projects p on p.group_id=g.id
                where g.class_id=? and g.dissolved_at is null and g.membership_locked_at is null
                  and p.status='DRAFT' and i.status='PENDING'
                  and (i.invited_student_id=? or g.id=?) order by i.id
                """).params(classroom, student, group).query(Invite.class).list();
    }

    public long create(long classroom, long user, String name, Instant now) {
        var ts = Timestamp.from(now);
        long id = sql.sql("""
                insert into student_groups(class_id,name,leader_id,created_at,updated_at)
                values(?,?,?,?,?) on conflict (class_id,name) do nothing returning id
                """).params(classroom, name, user, ts, ts).query(Long.class).optional().orElse(0L);
        if (id != 0) {
            join(classroom, id, user, now);
            sql.sql("insert into projects(group_id,created_at,updated_at) values(?,?,?)")
                    .params(id, ts, ts).update();
        }
        return id;
    }

    public void join(long classroom, long group, long user, Instant now) {
        var ts = Timestamp.from(now);
        sql.sql("""
                insert into group_members(class_id,group_id,student_id,joined_at,created_at,updated_at)
                values(?,?,?,?,?,?)
                """).params(classroom, group, user, ts, ts, ts).update();
        sql.sql("""
                update group_invitations set status='EXPIRED', updated_at=?
                where status='PENDING' and invited_student_id=?
                and group_id in (select id from student_groups where class_id=?)
                """).params(ts, user, classroom).update();
    }

    public long invite(long group, long actor, long target, Instant now) {
        var ts = Timestamp.from(now);
        return sql.sql("""
                insert into group_invitations(group_id,invited_student_id,invited_by,status,created_at,updated_at)
                values(?,?,?,'PENDING',?,?) returning id
                """).params(group, target, actor, ts, ts).query(Long.class).single();
    }

    public int respond(long id, String status, Instant now) {
        var ts = Timestamp.from(now);
        return sql.sql("""
                update group_invitations set status=?,responded_at=?,updated_at=? where id=? and status='PENDING'
                """).params(status, ts, ts, id).update();
    }

    public void expire(long group, Instant now) {
        sql.sql("update group_invitations set status='EXPIRED',updated_at=? where group_id=? and status='PENDING'")
                .params(Timestamp.from(now), group).update();
    }

    public void transfer(long group, long target, Instant now) {
        sql.sql("update student_groups set leader_id=?,updated_at=? where id=?")
                .params(target, Timestamp.from(now), group).update();
    }

    public void leave(long group, long student, Instant now) {
        var ts = Timestamp.from(now);
        sql.sql("update group_members set ended_at=?,updated_at=? where group_id=? and student_id=? and ended_at is null")
                .params(ts, ts, group, student).update();
    }

    public void dissolve(long group, Instant now) {
        var ts = Timestamp.from(now);
        sql.sql("update student_groups set dissolved_at=?,updated_at=? where id=?")
                .params(ts, ts, group).update();
        sql.sql("update group_members set ended_at=?,updated_at=? where group_id=? and ended_at is null")
                .params(ts, ts, group).update();
        expire(group, now);
    }
}
