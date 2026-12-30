package vn.edu.ptit.courseproject.registration.topic.infrastructure;

import java.util.List;
import java.sql.Timestamp;
import org.springframework.context.annotation.Lazy;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class TopicStore {
    private final JdbcClient db;
    public TopicStore(@Lazy JdbcClient db) { this.db=db; }

    public record Topic(long id,String title,String description,boolean active,boolean approved,String stamp) {}

    public List<Topic> list(long classroom,boolean lock) {
        return db.sql("""
                select t.id,t.title,t.description,t.active,exists(select 1 from topic_approvals a where a.topic_id=t.id) approved,
                       t.updated_at::text stamp
                from topics t where class_id=? and source='CATALOG' order by t.id
                """ + (lock ? " for update of t" : "")).param(classroom).query(Topic.class).list();
    }

    public long create(long classroom,String title,String description,Timestamp at) {
        return db.sql("""
                insert into topics(class_id,title,description,source,created_at,updated_at)
                values(?,?,?,'CATALOG',?,?) returning id
                """).params(classroom,title,description,at,at).query(Long.class).single();
    }

    public void update(long id,String title,String description,boolean active,Timestamp at) {
        db.sql("update topics set title=?,description=?,active=?,updated_at=? where id=?")
                .params(title,description,active,at,id).update();
    }
}
