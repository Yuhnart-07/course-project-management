package vn.edu.ptit.courseproject.assessment.publication.presentation;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.Conditional;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.view.RedirectView;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus;
import vn.edu.ptit.courseproject.assessment.publication.application.PublicationAccess;
import vn.edu.ptit.courseproject.assessment.publication.application.PublicationService;
import vn.edu.ptit.courseproject.assessment.publication.application.PublicationViewService;
import vn.edu.ptit.courseproject.assessment.publication.application.dto.PublicationDetailView;
import vn.edu.ptit.courseproject.assessment.publication.application.dto.PublicationQueueItem;
import vn.edu.ptit.courseproject.assessment.publication.application.dto.PublicationQueueView;
import vn.edu.ptit.courseproject.assessment.publication.domain.PublicationPolicy;
import vn.edu.ptit.courseproject.assessment.publication.infrastructure.PublicationConfiguration;
import vn.edu.ptit.courseproject.assessment.publication.presentation.viewmodel.PublicationPage;
import vn.edu.ptit.courseproject.assessment.publication.presentation.viewmodel.PublicationPage.DetailModel;
import vn.edu.ptit.courseproject.assessment.publication.presentation.viewmodel.PublicationPage.PaginationModel;
import vn.edu.ptit.courseproject.assessment.publication.presentation.viewmodel.PublicationPage.QueueModel;
import vn.edu.ptit.courseproject.assessment.publication.presentation.viewmodel.PublicationPage.QueueRowModel;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.time.ServerTime;
import vn.edu.ptit.courseproject.shared.web.ContractError;
import vn.edu.ptit.courseproject.shared.web.PageShell;
import vn.edu.ptit.courseproject.shared.web.StatusBadge;

/**
 * UI10 (phần Huy · Phòng Giáo vụ): Hàng chờ & lịch sử công bố/trả lại toàn hệ thống ({@code /publications})
 * và kiểm tra, trả lại trước công bố, công bố toàn bảng ({@code UC-055}, {@code UC-056}, {@code UC-038}).
 */
@Controller
@Conditional(PublicationConfiguration.RegisteredViaBeansOnly.class)
public class PublicationController {

    private static final Set<String> RETURN_FIELDS = Set.of(
            "finalizationId", "expectedProjectVersion", "expectedSheetVersion", "requestKey", "reason", "_csrf");
    // AT12.6: whitelist nghiêm ngặt — từ chối mọi tham số công bố một phần (studentId, studentIds, partial...).
    private static final Set<String> PUBLISH_FIELDS = Set.of(
            "finalizationId", "expectedAssignmentId", "expectedProjectVersion", "expectedSheetVersion", "requestKey", "_csrf");

    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
            .withZone(ServerTime.DISPLAY_ZONE);
    private static final int DEFAULT_PAGE_SIZE = 20;

    private final PublicationAccess access;
    private final PublicationViewService viewService;
    private final PublicationService publicationService;

    public PublicationController(PublicationAccess access,
                                 PublicationViewService viewService,
                                 PublicationService publicationService) {
        this.access = access;
        this.viewService = viewService;
        this.publicationService = publicationService;
    }

    @GetMapping("/publications")
    public String list(@RequestParam(required = false, defaultValue = "pending") String tab,
                       @RequestParam(required = false) String classId,
                       @RequestParam(required = false) String page,
                       @RequestParam(required = false) String size,
                       HttpServletResponse response,
                       Model model) {
        // K_P1: kiểm tra quyền ADMIN trước khi chuyển kiểu page/size/classId (403 trước 400).
        var account = access.requireAdmin();
        Long parsedClassId = (classId == null || classId.isBlank()) ? null : parsePositiveId(classId);
        int parsedPage = (page == null || page.isBlank()) ? 0 : parseNonNegativeInt(page);
        int parsedSize = (size == null || size.isBlank()) ? DEFAULT_PAGE_SIZE : parsePositiveInt(size);
        int safeSize = Math.min(100, parsedSize);
        PublicationQueueView view = viewService.queue(tab, parsedClassId, parsedPage, safeSize);

        String baseClassParam = view.selectedClassId() == null ? "" : "&classId=" + view.selectedClassId();
        List<PageShell.Link> tabs = List.of(
                new PageShell.Link("Chờ kiểm tra & công bố (" + view.pendingCount() + ")",
                        "/publications?tab=pending" + baseClassParam, null),
                new PageShell.Link("Đã công bố (" + view.publishedCount() + ")",
                        "/publications?tab=published" + baseClassParam, null),
                new PageShell.Link("Đã trả lại (" + view.returnedCount() + ")",
                        "/publications?tab=returned" + baseClassParam, null),
                new PageShell.Link("Tất cả",
                        "/publications?tab=all" + baseClassParam, null));
        String activeTabUrl = "/publications?tab=" + view.tab() + baseClassParam;

        String origin = view.tab() + ":" + (view.selectedClassId() == null ? "" : view.selectedClassId())
                + ":" + view.page() + ":" + view.size();
        List<QueueRowModel> rows = view.items().stream()
                .map(item -> toQueueRow(item, origin))
                .toList();

        long from = view.totalItems() == 0 ? 0 : (long) view.page() * view.size() + 1;
        long to = Math.min(view.totalItems(), (long) (view.page() + 1) * view.size());
        String range = view.totalItems() == 0
                ? "0 bản ghi"
                : "Hiển thị " + from + "–" + to + " / " + view.totalItems() + " bảng điểm";
        String prev = view.page() > 0
                ? "/publications?tab=" + view.tab() + baseClassParam + "&page=" + (view.page() - 1) + "&size=" + view.size()
                : null;
        String next = to < view.totalItems()
                ? "/publications?tab=" + view.tab() + baseClassParam + "&page=" + (view.page() + 1) + "&size=" + view.size()
                : null;

        PageShell shell = buildShell(account.fullName(), view.selectedClassId(), "/publications",
                List.of(new PageShell.Link("Kiểm tra và công bố điểm", "/publications", null)));
        model.addAttribute("shell", shell);
        model.addAttribute("queue", new QueueModel(view, tabs, activeTabUrl, rows,
                new PaginationModel(range, view.page() + 1, prev, next)));
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        return "assessment/publication/list";
    }

    private static String queueUrl(String origin, Long classId) {
        if (origin == null || !origin.matches("(pending|published|returned|all):[0-9]{0,19}:[0-9]{1,10}:[0-9]{1,3}")) {
            return "/publications?classId=" + classId;
        }
        String[] parts = origin.split(":");
        if (!parts[1].isEmpty() && !parts[1].equals(classId.toString())) return "/publications?classId=" + classId;
        return "/publications?tab=" + parts[0] + (parts[1].isEmpty() ? "" : "&classId=" + classId)
                + "&page=" + parts[2] + "&size=" + parts[3];
    }

    @GetMapping("/projects/{projectId}/publication")
    public String detail(@PathVariable String projectId,
                         HttpServletRequest request,
                         @RequestParam(required = false) String returned,
                         @RequestParam(required = false) String published,
                         HttpServletResponse response,
                         Model model) {
        var account = access.requireAdmin();
        Long pid = parsePositiveId(projectId);
        PublicationDetailView view = viewService.detail(pid);

        var session = request.getSession();
        String key = "publicationQueue." + pid;
        if (returned == null && published == null) {
            session.setAttribute(key, queueUrl(request.getParameter("origin"), view.classInfo().classId()));
        }
        model.addAttribute("queueUrl", session.getAttribute(key));
        String success = null;
        if ("1".equals(returned) && view.returnedDraftOnly()) {
            success = "Đã trả lại bảng điểm cho Giảng viên hướng dẫn. Phiên bản bài cuối kỳ đã khóa và phân công hướng dẫn vẫn được giữ nguyên.";
        } else if ("1".equals(published) && view.publishedReadOnly()) {
            success = "Đã công bố toàn bộ bảng điểm đồ án. Kết quả đã được lưu bất biến và mở quyền tra cứu cá nhân cho sinh viên trong nhóm.";
        }

        populateDetail(model, account.fullName(), view,
                view.canDecide() ? UUID.randomUUID().toString() : null,
                view.canDecide() ? UUID.randomUUID().toString() : null,
                "", success, null, Map.of(), false);
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        return "assessment/publication/detail";
    }

    @PostMapping("/projects/{projectId}/publication/return")
    public Object returnSheet(@PathVariable String projectId,
                              HttpServletRequest request,
                              HttpServletResponse response,
                              Model model) {
        // Kiểm tra quyền ADMIN trước khi đọc/phân tích tham số (403 trước 400).
        var account = access.requireAdmin();
        Long pid = parsePositiveId(projectId);
        String rawReason = request.getParameter("reason") == null ? "" : request.getParameter("reason");
        String rawRequestKey = request.getParameter("requestKey");

        boolean reasonError = false;
        try {
            rejectUnexpectedParams(request.getParameterMap(), RETURN_FIELDS);
            Long finalizationId = parsePositiveId(singleParam(request, "finalizationId"));
            Integer expectedProjectVersion = parseNonNegativeInt(singleParam(request, "expectedProjectVersion"));
            Integer expectedSheetVersion = parseNonNegativeInt(singleParam(request, "expectedSheetVersion"));
            String requestKey = PublicationPolicy.validateRequestKey(singleParam(request, "requestKey"));
            String reason;
            try {
                reason = PublicationPolicy.validateReason(rawReason);
            } catch (ContractException reasonEx) {
                reasonError = true;
                throw reasonEx;
            }

            publicationService.returnGradeSheet(pid, finalizationId, expectedProjectVersion,
                    expectedSheetVersion, reason, requestKey);
            RedirectView redirect = new RedirectView("/projects/" + pid + "/publication?returned=1", true);
            redirect.setStatusCode(HttpStatus.SEE_OTHER);
            return redirect;
        } catch (ContractException ex) {
            if (ex.code() == ErrorCode.ACCESS_DENIED) {
                throw ex;
            }
            PublicationDetailView view = viewService.detail(pid);
            model.addAttribute("queueUrl", request.getSession().getAttribute("publicationQueue." + pid));
            boolean validation = ex.code() == ErrorCode.VALIDATION_FAILED;
            Map<String, String> fieldErrors = reasonError
                    ? Map.of("return-reason", "Vui lòng nhập lý do trả lại (bắt buộc, không chứa ký tự điều khiển NUL, tối đa 2.000 ký tự).")
                    : Map.of();
            String errorBanner = reasonError ? null : ContractError.from(ex).message();
            String nextReturnKey = validation
                    ? UUID.randomUUID().toString()
                    : safeKeyOrNew(rawRequestKey, view.canDecide());
            populateDetail(model, account.fullName(), view,
                    view.canDecide() ? nextReturnKey : null,
                    view.canDecide() ? UUID.randomUUID().toString() : null,
                    validation ? rawReason : "",
                    null, errorBanner, fieldErrors, reasonError);
            response.setStatus(httpStatusFor(ex.code()));
            response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
            return "assessment/publication/detail";
        }
    }

    @PostMapping("/projects/{projectId}/publication/publish")
    public Object publishSheet(@PathVariable String projectId,
                               HttpServletRequest request,
                               HttpServletResponse response,
                               Model model) {
        // Kiểm tra quyền ADMIN trước khi đọc/phân tích tham số (403 trước 400).
        var account = access.requireAdmin();
        Long pid = parsePositiveId(projectId);
        String rawRequestKey = request.getParameter("requestKey");

        try {
            rejectUnexpectedParams(request.getParameterMap(), PUBLISH_FIELDS);
            Long finalizationId = parsePositiveId(singleParam(request, "finalizationId"));
            Long expectedAssignmentId = parsePositiveId(singleParam(request, "expectedAssignmentId"));
            Integer expectedProjectVersion = parseNonNegativeInt(singleParam(request, "expectedProjectVersion"));
            Integer expectedSheetVersion = parseNonNegativeInt(singleParam(request, "expectedSheetVersion"));
            String requestKey = PublicationPolicy.validateRequestKey(singleParam(request, "requestKey"));

            publicationService.publishGradeSheet(pid, finalizationId, expectedAssignmentId,
                    expectedProjectVersion, expectedSheetVersion, requestKey);
            RedirectView redirect = new RedirectView("/projects/" + pid + "/publication?published=1", true);
            redirect.setStatusCode(HttpStatus.SEE_OTHER);
            return redirect;
        } catch (ContractException ex) {
            if (ex.code() == ErrorCode.ACCESS_DENIED) {
                throw ex;
            }
            PublicationDetailView view = viewService.detail(pid);
            model.addAttribute("queueUrl", request.getSession().getAttribute("publicationQueue." + pid));
            boolean validation = ex.code() == ErrorCode.VALIDATION_FAILED;
            String errorBanner = validation
                    ? "Yêu cầu công bố không hợp lệ. Hệ thống chỉ cho phép công bố toàn bộ bảng điểm đồ án."
                    : ContractError.from(ex).message();
            String nextPublishKey = validation
                    ? UUID.randomUUID().toString()
                    : safeKeyOrNew(rawRequestKey, view.canDecide());
            populateDetail(model, account.fullName(), view,
                    view.canDecide() ? UUID.randomUUID().toString() : null,
                    view.canDecide() ? nextPublishKey : null,
                    "", null, errorBanner, Map.of(), false);
            response.setStatus(httpStatusFor(ex.code()));
            response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
            return "assessment/publication/detail";
        }
    }

    private void populateDetail(Model model,
                                String actorName,
                                PublicationDetailView view,
                                @Nullable String returnRequestKey,
                                @Nullable String publishRequestKey,
                                String enteredReason,
                                @Nullable String successMessage,
                                @Nullable String errorBanner,
                                Map<String, String> fieldErrors,
                                boolean reasonInvalid) {
        String detailPath = "/projects/" + view.project().projectId() + "/publication";
        String classStatusLabel = switch (view.classInfo().status()) {
            case PREPARING -> "Chuẩn bị";
            case ACTIVE -> "Đang hoạt động";
            case CLOSED -> "Đã kết thúc";
        };
        Map<String, String> details = new LinkedHashMap<>();
        details.put("Lớp học phần", view.classInfo().code() + " (" + classStatusLabel + ")");
        details.put("Nhóm", view.group().name());
        details.put("Thành viên đã khóa", view.lockedMembers().size() + " sinh viên");
        details.put("Giảng viên hướng dẫn", view.supervisorName() == null ? "Chưa có phân công" : view.supervisorName());
        details.put("Lần chốt đang xem", view.activeSequenceNo() == null
                ? "Đang chờ giảng viên hướng dẫn chốt lại"
                : "#" + view.activeSequenceNo());
        details.put("Phiên bản bảng điểm", "v" + view.sheetVersion());
        if (view.finalizedAt() != null) {
            details.put("Thời điểm chốt", DISPLAY.format(view.finalizedAt()) + " (giờ Việt Nam)");
        }
        if (view.publishedAt() != null) {
            details.put("Thời điểm công bố", DISPLAY.format(view.publishedAt()) + " (giờ Việt Nam)");
            if (view.publishedByName() != null) {
                details.put("Người công bố", view.publishedByName());
            }
        }

        String back = model.getAttribute("queueUrl") instanceof String url ? url : "/publications?classId=" + view.classInfo().classId();
        model.addAttribute("queueUrl", back);
        PageShell shell = buildShell(actorName, view.classInfo().classId(), "/publications",
                List.of(
                        new PageShell.Link("Kiểm tra và công bố điểm", back, null),
                        new PageShell.Link(view.classInfo().code() + " · " + view.group().name(), detailPath, null)));

        model.addAttribute("shell", shell);
        model.addAttribute("detailPath", detailPath);
        model.addAttribute("display", DISPLAY);
        model.addAttribute("page", new DetailModel(
                view,
                StatusBadge.project(view.project().status().name()),
                StatusBadge.sheet(view.sheetStatus().name()),
                classStatusLabel,
                details,
                returnRequestKey,
                publishRequestKey,
                enteredReason,
                successMessage,
                errorBanner,
                fieldErrors,
                reasonInvalid));
    }

    private static QueueRowModel toQueueRow(PublicationQueueItem item, String origin) {
        String actionLabel = item.pendingAction() ? "Kiểm tra & xử lý" : "Xem chi tiết";
        return new QueueRowModel(
                item.projectId(),
                item.classCode(),
                item.groupName(),
                StatusBadge.project(item.projectStatus().name()),
                StatusBadge.sheet(item.sheetStatus().name()),
                item.latestSequenceNo(),
                formatTime(item.finalizedAt()),
                item.finalizedByName(),
                formatTime(item.returnedAt()),
                item.returnedByName(),
                formatTime(item.publishedAt()),
                item.publishedByName(),
                item.hasReturnHistory(),
                actionLabel,
                "/projects/" + item.projectId() + "/publication?origin=" + origin);
    }

    private static PageShell buildShell(String userName,
                                        @Nullable Long classId,
                                        String current,
                                        List<PageShell.Link> crumbs) {
        List<PageShell.Link> pubLinks = new java.util.ArrayList<>();
        if (classId != null) {
            pubLinks.add(new PageShell.Link("Phân bổ sinh viên",
                    "/registration/classes/" + classId + "/enrollment", "\uf0c0"));
        }
        List<PageShell.Group> groups = PageShell.officeGroups(classId, List.copyOf(pubLinks));
        List<PageShell.Link> accountMenu = List.of(
                new PageShell.Link("Thông tin cá nhân", "/profile", "\uf007"),
                new PageShell.Link("Đổi mật khẩu", "/change-password", "\uf084"));
        return new PageShell(userName, "Phòng Giáo vụ", current, groups, List.of(), null, accountMenu, crumbs);
    }

    private static @Nullable String formatTime(@Nullable Instant instant) {
        return instant == null ? null : DISPLAY.format(instant);
    }

    private static void rejectUnexpectedParams(Map<String, String[]> params, Set<String> allowed) {
        for (Map.Entry<String, String[]> entry : params.entrySet()) {
            if (!allowed.contains(entry.getKey()) || entry.getValue().length != 1) {
                throw new ContractException(ErrorCode.VALIDATION_FAILED);
            }
        }
    }

    private static String singleParam(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        if (value == null) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        return value;
    }

    private static Long parsePositiveId(String value) {
        if (value == null || value.isBlank()) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        try {
            long id = Long.parseLong(value);
            if (id > 0) {
                return id;
            }
        } catch (NumberFormatException ignored) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        throw new ContractException(ErrorCode.VALIDATION_FAILED);
    }

    private static Integer parseNonNegativeInt(String value) {
        if (value == null || value.isBlank()) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        try {
            int parsed = Integer.parseInt(value);
            if (parsed >= 0) {
                return parsed;
            }
        } catch (NumberFormatException ignored) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        throw new ContractException(ErrorCode.VALIDATION_FAILED);
    }

    private static Integer parsePositiveInt(String value) {
        int parsed = parseNonNegativeInt(value);
        if (parsed <= 0) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        return parsed;
    }

    private static @Nullable String safeKeyOrNew(@Nullable String previous, boolean allowed) {
        if (!allowed) {
            return null;
        }
        if (previous != null) {
            try {
                return PublicationPolicy.validateRequestKey(previous);
            } catch (ContractException ignored) {
                // Cấp khóa UUID mới khi khóa cũ không hợp lệ.
            }
        }
        return UUID.randomUUID().toString();
    }

    private static int httpStatusFor(ErrorCode code) {
        return switch (code) {
            case VALIDATION_FAILED -> 400;
            case ACCESS_DENIED -> 403;
            case RESOURCE_NOT_FOUND -> 404;
            case FILE_STORAGE_FAILED -> 500;
            default -> 409;
        };
    }
}
