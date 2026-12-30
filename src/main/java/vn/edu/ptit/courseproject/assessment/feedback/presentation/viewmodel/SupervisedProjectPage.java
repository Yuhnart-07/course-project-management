package vn.edu.ptit.courseproject.assessment.feedback.presentation.viewmodel;

import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import vn.edu.ptit.courseproject.assessment.feedback.application.dto.SupervisedProjectView;
import vn.edu.ptit.courseproject.shared.web.PageLinks;
import vn.edu.ptit.courseproject.shared.web.PageShell;
import vn.edu.ptit.courseproject.shared.web.StatusBadge;

public record SupervisedProjectPage(
        SupervisedProjectView view,
        StatusBadge projectBadge,
        String classStatusLabel,
        @Nullable StatusBadge sheetBadge,
        Map<String, String> projectDetails,
        Map<String, String> assignmentDetails,
        PageLinks historyPaging,
        List<PageShell.Link> tabs,
        boolean submissionAvailable) {
}
