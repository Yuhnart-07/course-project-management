package vn.edu.ptit.courseproject.assessment.feedback.presentation.viewmodel;

import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import vn.edu.ptit.courseproject.assessment.feedback.application.dto.FeedbackItem;
import vn.edu.ptit.courseproject.assessment.feedback.application.dto.SubmissionFeedbackView;
import vn.edu.ptit.courseproject.shared.web.PageShell;

public record FeedbackPage(
        SubmissionFeedbackView view,
        String projectStatusLabel,
        String projectStatusTone,
        @Nullable FeedbackItem recordedFeedback,
        String formContent,
        @Nullable String requestKey,
        Map<String, String> errors,
        @Nullable String conflictMessage,
        @Nullable String contentError,
        List<PageShell.Link> tabs,
        boolean submissionAvailable) {
}
