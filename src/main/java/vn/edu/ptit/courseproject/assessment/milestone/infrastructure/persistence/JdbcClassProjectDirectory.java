package vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.edu.ptit.courseproject.assessment.milestone.application.ClassProjectDirectory;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.ProjectBrief;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;

/** Adapter chỉ đọc danh sách hồ sơ của lớp (không ghi, không import lớp nội bộ registration). */
public class JdbcClassProjectDirectory implements ClassProjectDirectory {

    private final JdbcTemplate jdbc;

    public JdbcClassProjectDirectory(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<ProjectBrief> findByClassId(Long classId) {
        return jdbc.query("""
                select p.id, g.name, p.status
                from projects p
                join student_groups g on g.id = p.group_id
                where g.class_id = ? and g.dissolved_at is null
                order by g.name asc, p.id asc
                """,
                (rs, rowNum) -> new ProjectBrief(
                        rs.getLong("id"),
                        rs.getString("name"),
                        ProjectStatus.valueOf(rs.getString("status"))),
                classId);
    }
}
