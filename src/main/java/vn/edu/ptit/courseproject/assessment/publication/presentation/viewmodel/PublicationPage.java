package vn.edu.ptit.courseproject.assessment.publication.presentation.viewmodel;

import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import vn.edu.ptit.courseproject.assessment.publication.application.dto.PublicationDetailView;
import vn.edu.ptit.courseproject.assessment.publication.application.dto.PublicationQueueView;
import vn.edu.ptit.courseproject.shared.web.PageShell;
import vn.edu.ptit.courseproject.shared.web.StatusBadge;

/** View Model cho hai màn hình UI10 thuộc Phòng Giáo vụ ({@code /publications} và {@code /projects/{id}/publication}). */
public final class PublicationPage {

    public record PaginationModel(
            String range,
            int number,
            @Nullable String previous,
            @Nullable String next) {
    }

    public record QueueRowModel(
            Long projectId,
            String classCode,
            String groupName,
            StatusBadge projectBadge,
            StatusBadge sheetBadge,
            @Nullable Integer sequenceNo,
            @Nullable String finalizedLabel,
            @Nullable String finalizedByName,
            @Nullable String returnedLabel,
            @Nullable String returnedByName,
            @Nullable String publishedLabel,
            @Nullable String publishedByName,
            boolean hasReturnHistory,
            String actionLabel,
            String detailUrl) {
    }

    public record QueueModel(
            PublicationQueueView view,
            List<PageShell.Link> tabs,
            String activeTabUrl,
            List<QueueRowModel> rows,
            PaginationModel pagination) {
    }

    public record DetailModel(
            PublicationDetailView view,
            StatusBadge projectBadge,
            StatusBadge sheetBadge,
            String classStatusLabel,
            Map<String, String> projectDetails,
            @Nullable String returnRequestKey,
            @Nullable String publishRequestKey,
            String enteredReason,
            @Nullable String successMessage,
            @Nullable String errorBanner,
            Map<String, String> fieldErrors,
            boolean reasonInvalid) {
    }

    private PublicationPage() {
    }
}
