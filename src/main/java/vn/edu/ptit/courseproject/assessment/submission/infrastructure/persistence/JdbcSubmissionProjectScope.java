package vn.edu.ptit.courseproject.assessment.submission.infrastructure.persistence;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.edu.ptit.courseproject.academic.contracts.dto.AccountSummary;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.contracts.query.LecturerQuery;
import vn.edu.ptit.courseproject.assessment.submission.application.SubmissionProjectScope;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;

/**
 * Adapter chỉ đọc phạm vi hồ sơ trong lớp cho {@link SubmissionProjectScope},
 * lọc đúng quyền GV phụ trách/PGV, GVHD hiện hành và GVHD cuối cùng (AT21.1).
 */
public class JdbcSubmissionProjectScope implements SubmissionProjectScope {

    private final JdbcTemplate jdbc;
    private final LecturerQuery lecturers;

    public JdbcSubmissionProjectScope(JdbcTemplate jdbc, LecturerQuery lecturers) {
        this.jdbc = jdbc;
        this.lecturers = lecturers;
    }

    @Override
    public List<Entry> visibleProjects(Long classId, AccountSummary actor) {
        boolean monitor = actor.userType() == UserType.ADMIN
                || (actor.userType() == UserType.LECTURER
                && lecturers.isCurrentCoordinator(classId, actor.userId()));
        record Row(Entry entry, Long lecturerId) {}
        return jdbc.query("""
                select p.id, p.status, sa.id as assignment_id, sa.lecturer_id,
                       (exists(select 1 from supervisor_assignments any_sa where any_sa.project_id = p.id)
                        or exists(select 1 from submissions s where s.project_id = p.id)) as has_execution_artifact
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
                """, (rs, row) -> {
            ProjectStatus status = ProjectStatus.valueOf(rs.getString("status"));
            boolean hasArtifact = rs.getBoolean("has_execution_artifact");
            boolean entered = switch (status) {
                case IN_PROGRESS, FINAL_SUBMITTED, GRADING, GRADED, COMPLETED -> true;
                case NOT_COMPLETED -> hasArtifact;
                default -> false;
            };
            return new Row(
                    new Entry(rs.getLong("id"), status, rs.getObject("assignment_id", Long.class), entered),
                    rs.getObject("lecturer_id", Long.class));
        }, classId).stream()
                .filter(row -> monitor || actor.userId().equals(row.lecturerId()))
                .map(Row::entry)
                .toList();
    }
}
