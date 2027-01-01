package vn.edu.ptit.courseproject.assessment.submission.infrastructure.persistence;

import java.util.List;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.edu.ptit.courseproject.academic.contracts.dto.AccountSummary;
import vn.edu.ptit.courseproject.assessment.submission.application.SubmissionProjectScope;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;

/**
 * Adapter chỉ đọc phạm vi hồ sơ trong lớp cho {@link SubmissionProjectScope},
 * lọc đúng quyền GV phụ trách/PGV, GVHD hiện hành và GVHD cuối cùng (AT21.1).
 */
public class JdbcSubmissionProjectScope implements SubmissionProjectScope {

    private final JdbcTemplate jdbc;
    private final ProjectQuery projects;

    public JdbcSubmissionProjectScope(JdbcTemplate jdbc, ProjectQuery projects) {
        this.jdbc = jdbc;
        this.projects = projects;
    }

    @Override
    public List<Entry> visibleProjects(Long classId, AccountSummary actor) {
        var visible = projects.getAssessmentProjects(classId);
        var missing = visible.stream().filter(p -> p.status() == ProjectStatus.NOT_COMPLETED && !p.everAssigned())
                .map(p -> p.projectId()).toList();
        var submitted = new java.util.HashSet<Long>();
        if (!missing.isEmpty()) {
            submitted.addAll(new org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate(jdbc)
                    .queryForList("select distinct project_id from submissions where project_id in (:ids)",
                            java.util.Map.of("ids", missing), Long.class));
        }
        return visible.stream().map(p -> {
            boolean entered = switch (p.status()) {
                case IN_PROGRESS, FINAL_SUBMITTED, GRADING, GRADED, COMPLETED -> true;
                case NOT_COMPLETED -> p.everAssigned() || submitted.contains(p.projectId());
                default -> false;
            };
            return new Entry(p.projectId(), p.status(), p.assignmentId(), entered);
        }).sorted(java.util.Comparator.comparing(Entry::projectId)).toList();
    }
}
