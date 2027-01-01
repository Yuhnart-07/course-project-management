package vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence;

import java.util.List;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import vn.edu.ptit.courseproject.assessment.milestone.application.ClassProjectDirectory;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.ProjectBrief;

/** Adapter chỉ đọc danh sách hồ sơ của lớp (không ghi, không import lớp nội bộ registration). */
public class JdbcClassProjectDirectory implements ClassProjectDirectory {

    private final ProjectQuery projects;

    public JdbcClassProjectDirectory(ProjectQuery projects) {
        this.projects = projects;
    }

    @Override
    public List<ProjectBrief> findByClassId(Long classId) {
        return projects.getAssessmentProjects(classId).stream()
                .map(p -> new ProjectBrief(p.projectId(), p.groupName(), p.status())).toList();
    }
}
