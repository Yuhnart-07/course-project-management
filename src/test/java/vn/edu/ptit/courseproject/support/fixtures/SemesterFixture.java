package vn.edu.ptit.courseproject.support.fixtures;

import org.springframework.jdbc.core.JdbcTemplate;

public record SemesterFixture(JdbcTemplate db,Long admin,Long lecturer,Long student,Long locked,Long temporary) {
    public static SemesterFixture reset(JdbcTemplate db) {
        db.execute("truncate users,courses,semesters,audit_logs cascade");
        return new SemesterFixture(db,
                account(db,"office","ADMIN",true,false),
                account(db,"lecturer","LECTURER",true,false),
                account(db,"student","STUDENT",true,false),
                account(db,"locked","ADMIN",false,false),
                account(db,"temporary","ADMIN",true,true));
    }

    private static Long account(JdbcTemplate db,String name,String type,boolean enabled,boolean temporary) {
        var id=db.queryForObject("""
                insert into users(email,full_name,user_type,created_at,updated_at)
                values (?,?,?,now(),now()) returning id
                """,Long.class,name+"@example.invalid",name,type);
        db.update("""
                insert into accounts(user_id,username,password_hash,must_change_password,enabled,created_at,updated_at)
                values (?,?,'test-only',?,?,now(),now())
                """,id,name,temporary,enabled);
        return id;
    }

    public Long id(String code) { return db.queryForObject("select id from semesters where code=?",Long.class,code); }

    public void reference(Long id) {
        var course=db.queryForObject("""
                insert into courses(code,name,active,created_at,updated_at)
                values ('TEST','Môn thử',true,now(),now()) returning id
                """,Long.class);
        db.update("""
                insert into course_classes(course_id,semester_id,code,created_at,updated_at)
                values (?,?,'LTEST',now(),now())
                """,course,id);
    }

    public int count() { return db.queryForObject("select count(*) from semesters",Integer.class); }
    public int auditCount() { return db.queryForObject("select count(*) from audit_logs",Integer.class); }
}
