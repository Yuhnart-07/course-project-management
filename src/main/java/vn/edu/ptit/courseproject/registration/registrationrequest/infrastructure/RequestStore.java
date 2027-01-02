package vn.edu.ptit.courseproject.registration.registrationrequest.infrastructure;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Repository;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;

@Repository
public class RequestStore {
    private final JdbcClient db;

    public RequestStore(@Lazy JdbcClient db) {
        this.db = db;
    }

    public record Request(long id, int version, String status, String title, String description,
            String objectives, String scope, Long topicId, String reason, Timestamp deadline, Long lastTopic, String lastSource, String submittedTitle, String submittedDescription,
            String submittedObjectives, String submittedScope, Timestamp submittedAt) {}
    public record Topic(long id, String title, String description, boolean taken) {}

    public Request request(long group, boolean lock) {
        return db.sql("""
                select p.id,p.version,p.status,p.draft_title title,p.draft_description description,
                    p.draft_objectives objectives,p.draft_scope scope,p.topic_id,d.reason,
                    coalesce((select max(e.due_after) from registration_extensions e
                        where e.project_id=p.id and e.decision_id=d.id),d.resubmit_due_at) deadline,
                    r.title_snapshot submitted_title,r.description_snapshot submitted_description,
                    r.objectives_snapshot submitted_objectives,r.scope_snapshot submitted_scope,r.submitted_at,
                    r.topic_id last_topic, (select source from topics where id=r.topic_id) last_source
                from projects p
                left join lateral (select id,topic_id,title_snapshot,description_snapshot,objectives_snapshot,scope_snapshot,submitted_at from registrations where project_id=p.id
                    order by revision_no desc limit 1) r on true
                left join lateral (select id,reason,resubmit_due_at from review_decisions
                    where registration_id=r.id order by id desc limit 1) d on true
                where p.group_id=?
                """ + (lock ? " for update of p" : "")).param(group).query(Request.class).single();
    }

    public List<Topic> topics(long classroom, boolean lock) {
        return db.sql("""
                select t.id,t.title,t.description,exists(select 1 from topic_approvals a where a.topic_id=t.id) taken
                from topics t where t.class_id=? and t.source='CATALOG' and t.active order by t.id
                """ + (lock ? " for update of t" : "")).param(classroom).query(Topic.class).list();
    }

    public long propose(long classroom, long group, String title, String description, Instant now) {
        var at = Timestamp.from(now);
        return db.sql("""
                insert into topics(class_id,title,description,source,owner_group_id,created_at,updated_at)
                values(?,?,?,'PROPOSED',?,?,?) returning id
                """).params(classroom,title,description,group,at,at).query(Long.class).single();
    }

    public int waiting(long classroom) {
        return db.sql("""
                select count(*) from student_groups g join projects p on p.group_id=g.id
                where g.class_id=? and g.dissolved_at is null and g.membership_locked_at is not null
                  and p.status in ('SUBMITTED','REVISION_REQUIRED','REJECTED')
                """).param(classroom).query(Integer.class).single();
    }

    public int remaining(long classroom) {
        return db.sql("""
                select count(*) from class_students s where s.class_id=? and s.in_scope
                and s.non_participation_at is null and not exists (
                  select 1 from group_members m join student_groups g on g.id=m.group_id
                  where m.class_id=s.class_id and m.student_id=s.student_id and m.ended_at is null
                    and (g.membership_locked_at is not null or exists (
                      select 1 from projects p where p.group_id=g.id and p.status='NOT_COMPLETED')))
                """).param(classroom).query(Integer.class).single();
    }

    public void save(Request r, Long topic, String title, String description, String objectives,
            String scope, boolean submit, long group, long actor, Instant now) {
        var at = Timestamp.from(now);
        // A rejected project must retain a topic FK. Its last rejected topic
        // cannot be chosen again, so it unambiguously represents a new proposal draft.
        Long storedTopic = topic==null && r.status().equals("REJECTED") ? r.lastTopic() : topic;
        if (submit && r.status().equals("REVISION_REQUIRED") && "PROPOSED".equals(r.lastSource())) {
            if (db.sql("""
                    update topics set title=?,description=?,updated_at=?
                    where id=? and owner_group_id=? and source='PROPOSED' and active
                    """).params(title,description,at,topic,group).update()!=1)
                throw new ContractException(ErrorCode.INVALID_STATE);
        }
        int count = db.sql("""
                update projects set topic_id=?,draft_title=?,draft_description=?,draft_objectives=?,
                    draft_scope=?,status=?,version=version+1,updated_at=? where id=? and version=?
                """).param(storedTopic).param(title).param(description).param(objectives).param(scope)
                .param(submit ? "SUBMITTED" : r.status()).param(at).param(r.id()).param(r.version()).update();
        if (count != 1) throw new ContractException(ErrorCode.VERSION_CONFLICT);
        if (!submit) return;
        db.sql("""
                insert into registrations(project_id,revision_no,topic_id,title_snapshot,description_snapshot,
                    objectives_snapshot,scope_snapshot,submitted_by,submitted_at,created_at)
                select ?,coalesce(max(revision_no),0)+1,?,?,?,?,?,?,?,? from registrations where project_id=?
                """).params(r.id(),topic,title,description,objectives,scope,actor,at,at,r.id()).update();
        if (r.status().equals("DRAFT")) {
            int locked = db.sql("""
                    update student_groups set membership_locked_at=?,updated_at=?
                    where id=? and membership_locked_at is null and dissolved_at is null
                    """).params(at,at,group).update();
            if (locked != 1) throw new ContractException(ErrorCode.VERSION_CONFLICT);
        }
    }
}
