package vn.edu.ptit.courseproject.registration.registrationrequest.infrastructure;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.registration.contracts.command.ProjectLockCommand;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;

@Transactional(propagation = Propagation.MANDATORY)
public class JdbcProjectLocks implements ProjectLockCommand {
    private final JdbcTemplate jdbc;
    private final CurrentUser current;

    public JdbcProjectLocks(JdbcTemplate jdbc, CurrentUser current) {
        this.jdbc = jdbc;
        this.current = current;
    }

    /** Khóa một hồ sơ đồ án ({@code projects FOR UPDATE}) trước khi khóa mốc nộp hoặc bảng điểm. */
    @Override
    public void lockProject(Long projectId) {
        current.requireUserId();
        jdbc.query("select id from projects where id = ? for update", rs -> { }, projectId);
    }

    /** Khóa toàn bộ hồ sơ chưa giải tán của lớp theo thứ tự ID tăng dần (dùng khi gia hạn chung toàn lớp). */
    @Override
    public void lockClassProjects(Long classId) {
        current.requireUserId();
        jdbc.query("""
                select p.id
                from projects p
                join student_groups g on g.id = p.group_id
                where g.class_id = ? and g.dissolved_at is null
                order by p.id asc
                for update of p
                """, rs -> { }, classId);
    }
}
