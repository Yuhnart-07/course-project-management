package vn.edu.ptit.courseproject.assessment.contracts.query;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;

/** Xác minh chứng cứ đã khóa trong chính giao dịch chuyển trạng thái của M2. */
@NullMarked
public interface AssessmentEvidenceQuery {
    void verify(Long projectId, Long assignmentId, ProjectStatus target, @Nullable Long submissionId,
                @Nullable Long sheetId, @Nullable Integer sheetVersion, @Nullable Long finalizationId);
}
