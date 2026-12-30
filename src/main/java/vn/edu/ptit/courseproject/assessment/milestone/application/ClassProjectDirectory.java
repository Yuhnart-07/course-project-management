package vn.edu.ptit.courseproject.assessment.milestone.application;

import java.util.List;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.ProjectBrief;

/**
 * Port nội bộ đọc danh sách hồ sơ nhóm đang hoạt động của lớp cho UC-030 và UC-064.
 * Giữ tách biệt để sau này có thể thay adapter sang ProjectQuery khi hợp đồng liên module bổ sung.
 */
public interface ClassProjectDirectory {
    List<ProjectBrief> findByClassId(Long classId);
}
