package vn.edu.ptit.courseproject.assessment.publication.infrastructure.persistence;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import vn.edu.ptit.courseproject.academic.contracts.dto.AccountSummary;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.contracts.query.LecturerQuery;
import vn.edu.ptit.courseproject.assessment.publication.application.PublicationProjectScope;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.registration.contracts.dto.StudentSummary;

/**
 * Adapter chỉ đọc phạm vi hồ sơ lớp cho {@link PublicationProjectScope}, hỗ trợ lọc quyền lịch sử
 * GVHD cuối cùng (AT21.1), nạp sinh viên theo lô (tránh N+1) và liệt kê lớp cho Phòng Giáo vụ trên {@code /publications}.
 */
public class JdbcPublicationProjectScope implements PublicationProjectScope {

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;
    private final LecturerQuery lecturers;

    public JdbcPublicationProjectScope(JdbcTemplate jdbc, LecturerQuery lecturers) {
        this.jdbc = jdbc;
        this.namedJdbc = new NamedParameterJdbcTemplate(jdbc);
        this.lecturers = lecturers;
    }

    @Override
    public List<ProjectEntry> visibleProjectsInClass(Long classId, AccountSummary actor) {
        boolean monitor = actor.userType() == UserType.ADMIN
                || (actor.userType() == UserType.LECTURER
                && lecturers.isCurrentCoordinator(classId, actor.userId()));
        record Row(ProjectEntry entry, Long lecturerId) {}
        return jdbc.query("""
                select p.id, p.status, g.class_id, sa.id as assignment_id, sa.lecturer_id
                from projects p
                join student_groups g on g.id = p.group_id
                left join lateral (
                    select a.id, a.lecturer_id
                    from supervisor_assignments a
                    where a.project_id = p.id
                      and (
                          (p.status in ('COMPLETED', 'NOT_COMPLETED') and a.ended_at is not null
                           and not exists (select 1 from supervisor_assignments cur where cur.project_id = p.id and cur.ended_at is null))
                          or (p.status not in ('COMPLETED', 'NOT_COMPLETED') and a.ended_at is null)
                      )
                    order by a.ended_at desc nulls first, a.started_at desc, a.id desc
                    limit 1
                ) sa on true
                where g.class_id = ? and g.dissolved_at is null
                order by p.id asc
                """, (rs, row) -> new Row(
                new ProjectEntry(
                        rs.getLong("id"),
                        rs.getLong("class_id"),
                        ProjectStatus.valueOf(rs.getString("status")),
                        rs.getObject("assignment_id", Long.class)),
                rs.getObject("lecturer_id", Long.class)), classId).stream()
                .filter(row -> monitor || actor.userId().equals(row.lecturerId()))
                .map(Row::entry)
                .toList();
    }

    @Override
    public Map<Long, StudentSummary> resolveStudents(Long classId,
                                                     Collection<Long> projectIds,
                                                     AccountSummary actor) {
        if (projectIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, StudentSummary> result = new HashMap<>();
        namedJdbc.query("""
                select distinct sp.user_id, sp.student_code, u.full_name, cs.in_scope
                from projects p
                join student_groups g on g.id = p.group_id
                join group_members gm on gm.group_id = g.id and gm.ended_at is null
                join student_profiles sp on sp.user_id = gm.student_id
                join users u on u.id = sp.user_id
                join class_students cs on cs.class_id = g.class_id and cs.student_id = sp.user_id
                where g.class_id = :classId and g.dissolved_at is null and p.id in (:projectIds)
                """, new MapSqlParameterSource()
                .addValue("classId", classId)
                .addValue("projectIds", projectIds), rs -> {
            long id = rs.getLong("user_id");
            result.put(id, new StudentSummary(
                    id,
                    rs.getString("student_code"),
                    rs.getString("full_name"),
                    rs.getBoolean("in_scope")));
        });
        return result;
    }

    @Override
    public List<Long> listAdminClassIds() {
        return jdbc.queryForList("select id from course_classes order by code asc", Long.class);
    }
}
