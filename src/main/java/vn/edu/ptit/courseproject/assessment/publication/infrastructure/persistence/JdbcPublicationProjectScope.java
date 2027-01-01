package vn.edu.ptit.courseproject.assessment.publication.infrastructure.persistence;

import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import java.util.Collection;
import java.util.List;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import java.util.Map;
import vn.edu.ptit.courseproject.academic.contracts.dto.AccountSummary;
import vn.edu.ptit.courseproject.assessment.publication.application.PublicationProjectScope;
import vn.edu.ptit.courseproject.registration.contracts.dto.StudentSummary;

/**
 * Adapter chỉ đọc phạm vi hồ sơ lớp cho {@link PublicationProjectScope}, hỗ trợ lọc quyền lịch sử
 * GVHD cuối cùng (AT21.1), nạp sinh viên theo lô (tránh N+1) và liệt kê lớp cho Phòng Giáo vụ trên {@code /publications}.
 */
public class JdbcPublicationProjectScope implements PublicationProjectScope {

    private final ProjectQuery projects;
    private final ClassQuery classes;

    public JdbcPublicationProjectScope(ProjectQuery projects, ClassQuery classes) {
        this.projects = projects;
        this.classes = classes;
    }

    @Override
    public List<ProjectEntry> visibleProjectsInClass(Long classId, AccountSummary actor) {
        return projects.getAssessmentProjects(classId).stream()
                .map(p -> new ProjectEntry(p.projectId(), classId, p.status(), p.assignmentId()))
                .sorted(java.util.Comparator.comparing(ProjectEntry::projectId)).toList();
    }

    @Override
    public Map<Long, StudentSummary> resolveStudents(Long classId, Collection<Long> projectIds, AccountSummary actor) {
        if (projectIds.isEmpty()) return Map.of();
        return projects.getAssessmentStudents(classId, java.util.Set.copyOf(projectIds)).stream()
                .collect(java.util.stream.Collectors.toMap(StudentSummary::studentId, s -> s));
    }

    @Override
    public List<Long> listAdminClassIds() {
        return classes.listAdminClassIds();
    }
}
