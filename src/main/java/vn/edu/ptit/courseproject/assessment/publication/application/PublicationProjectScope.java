package vn.edu.ptit.courseproject.assessment.publication.application;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import vn.edu.ptit.courseproject.academic.contracts.dto.AccountSummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.registration.contracts.dto.StudentSummary;

/**
 * Cổng đọc tập hồ sơ lớp đã lọc theo quyền người xem phục vụ {@code PublishedResultQuery}
 * và bộ lọc lớp trên trang {@code /publications} (quyết định P6).
 */
public interface PublicationProjectScope {

    record ProjectEntry(
            Long projectId,
            Long classId,
            ProjectStatus status,
            @Nullable Long assignmentId) {
    }

    List<ProjectEntry> visibleProjectsInClass(Long classId, AccountSummary actor);

    default Map<Long, StudentSummary> resolveStudents(Long classId,
                                                      Collection<Long> projectIds,
                                                      AccountSummary actor) {
        return Map.of();
    }

    default List<Long> listAdminClassIds() {
        return List.of();
    }
}
