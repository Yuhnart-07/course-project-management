package vn.edu.ptit.courseproject.registration.contracts.query;

import java.util.List;
import java.util.Set;
import vn.edu.ptit.courseproject.registration.contracts.dto.AssessmentProject;
import vn.edu.ptit.courseproject.registration.contracts.dto.StudentSummary;
import org.jspecify.annotations.NullMarked;
import vn.edu.ptit.courseproject.registration.contracts.dto.ClosureReadiness;
import vn.edu.ptit.courseproject.registration.contracts.dto.HistoryItem;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectContext;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectSummary;
import vn.edu.ptit.courseproject.shared.pagination.PageRequest;
import vn.edu.ptit.courseproject.shared.pagination.PageResult;
import vn.edu.ptit.courseproject.shared.pagination.ReportFilter;

/** Lấy ngữ cảnh từ máy chủ và lọc theo quyền trước khi trả dữ liệu. */
@NullMarked
public interface ProjectQuery {
    List<AssessmentProject> getAssessmentProjects(Long classId);
    List<StudentSummary> getAssessmentStudents(Long classId, Set<Long> projectIds);


    /** Đọc hồ sơ theo quyền. Các lệnh đánh giá so lại version và phân công. */
    ProjectContext getProject(Long projectId);

    /** Bản sao và quyết định đã cung cấp trong phạm vi được phép. */
    PageResult<HistoryItem> getProjectHistory(Long projectId, PageRequest page);

    /** Lọc trước khi đếm, giữ hồ sơ chờ quá hạn. */
    ProjectSummary getClassProjectSummary(Long classId, ReportFilter filter);

    /** Đối chiếu toàn lớp theo §3.15, loại Nháp đã giải tán. Chỉ người có quyền đối chiếu mới nhận danh sách định danh. */
    ClosureReadiness getClosureReadiness(Long classId);
}
