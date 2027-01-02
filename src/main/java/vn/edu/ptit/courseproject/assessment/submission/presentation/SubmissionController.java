package vn.edu.ptit.courseproject.assessment.submission.presentation;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Conditional;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartHttpServletRequest;
import org.springframework.web.util.WebUtils;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.contracts.query.GradingQuery;
import vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery;
import vn.edu.ptit.courseproject.assessment.milestone.domain.MilestoneSchedulePolicy;
import vn.edu.ptit.courseproject.assessment.submission.application.*;
import vn.edu.ptit.courseproject.assessment.submission.application.dto.SubmissionInput;
import vn.edu.ptit.courseproject.assessment.submission.domain.SubmissionPolicy;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.SubmissionConfiguration;
import vn.edu.ptit.courseproject.assessment.submission.presentation.form.SubmissionForm;
import vn.edu.ptit.courseproject.assessment.submission.presentation.viewmodel.SubmissionPage;
import vn.edu.ptit.courseproject.shared.exception.*;
import vn.edu.ptit.courseproject.shared.time.ServerTime;
import vn.edu.ptit.courseproject.shared.web.*;

@Controller
@Conditional(SubmissionConfiguration.RegisteredViaBeansOnly.class)
@RequestMapping("/projects/{projectId}/submissions")
public class SubmissionController {
    private static final Set<String> FIELDS = Set.of("milestoneId", "milestoneType", "projectVersion",
            "expectedAssignmentId", "milestoneVersion", "requestKey", "description", "repositoryUrl", "_csrf");
    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
            .withZone(ServerTime.DISPLAY_ZONE);
    private final SubmissionAccess access;
    private final SubmissionHistoryService history;
    private final SubmissionService writer;
    private final MilestoneQuery schedules;
    private final ClassQuery classes;
    private final ServerTime time;
    private ObjectProvider<SubmissionFeedbackCounter> feedbackCounter;
    private ObjectProvider<GradingQuery> gradingQuery;

    public SubmissionController(SubmissionAccess access, SubmissionHistoryService history,
            SubmissionService writer, MilestoneQuery schedules, ClassQuery classes, ServerTime time) {
        this.access = access;
        this.history = history;
        this.writer = writer;
        this.schedules = schedules;
        this.classes = classes;
        this.time = time;
    }

    @Autowired
    void setFeedbackCounter(ObjectProvider<SubmissionFeedbackCounter> feedbackCounter) {
        this.feedbackCounter = feedbackCounter;
    }

    @Autowired
    void setGradingQuery(ObjectProvider<GradingQuery> gradingQuery) {
        this.gradingQuery = gradingQuery;
    }

    @GetMapping
    public String view(@PathVariable String projectId, @RequestParam(required = false) String received,
            HttpServletResponse response, Model model) {
        var account = access.requireAccount();
        Long id = parseId(projectId);
        var data = history.history(id);
        boolean student = account.userType() == UserType.STUDENT;
        boolean accepts = student && SubmissionPolicy.maySubmit(data.project().status())
                && data.advisor() != null && writer.isAvailable()
                && classes.getClassInfo(data.project().classId()).status()
                == vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus.ACTIVE;
        var now = time.now().truncatedTo(ChronoUnit.MICROS);
        var rows = data.milestones().stream().map(row -> {
            var timing = MilestoneSchedulePolicy.classifySubmissionTime(now, row.schedule());
            String window = row.schedule().gradingLocked() ? "Đã khóa chấm" : switch (timing) {
                case BEFORE_OPEN -> "Chưa mở nộp";
                case ON_TIME -> "Đang nhận đúng hạn";
                case LATE -> "Đang nhận trễ";
                case CLOSED -> "Đã đóng nhận bài";
            };
            boolean showForm = accepts && !row.schedule().gradingLocked()
                    && (timing == MilestoneSchedulePolicy.SubmissionTiming.ON_TIME
                    || timing == MilestoneSchedulePolicy.SubmissionTiming.LATE);
            return new SubmissionPage.MilestoneRow(row, window, showForm ? "v2." + UUID.randomUUID().toString() : null);
        }).toList();
        var receipt = received == null ? null : data.milestones().stream().flatMap(row -> row.versions().stream())
                .filter(row -> row.receipt().submissionId().toString().equals(received)).findFirst().orElse(null);
        var path = "/projects/" + id + "/submissions";
        var counter = feedbackCounter == null ? null : feedbackCounter.getIfAvailable();
        boolean feedbackAvailable = counter != null;
        Map<Long, Long> feedbackCounts = Map.of();
        if (counter != null) {
            var ids = data.milestones().stream()
                    .flatMap(m -> m.versions().stream())
                    .map(v -> v.receipt().submissionId())
                    .toList();
            if (!ids.isEmpty()) {
                feedbackCounts = counter.countBySubmissionIds(ids);
            }
        }
        var link = new PageShell.Link("Bài nộp", path, null);
        var navLinks = (!student && feedbackAvailable)
                ? List.of(new PageShell.Link("Hồ sơ hướng dẫn", "/projects/" + id + "/supervision", null), link)
                : List.of(link);
        var overviewLinks = List.of(
                new PageShell.Link("Bảng điều khiển", "/dashboard", "\uf201"),
                new PageShell.Link(student ? "Kết quả cá nhân" : "Kết quả đã công bố", "/reports/results", "\uf080"));
        var accountMenu = List.of(
                new PageShell.Link("Thông tin cá nhân", "/profile", "\uf007"),
                new PageShell.Link("Đổi mật khẩu", "/change-password", "\uf084"));
        model.addAttribute("shell", new PageShell(account.fullName(), student ? "Sinh viên" : "Giảng viên hướng dẫn",
                path, List.of(
                        new PageShell.Group("Tổng quan", overviewLinks),
                        new PageShell.Group("Thực hiện đồ án", navLinks)),
                List.of(), null, accountMenu, List.of()).forClass(data.project().classId(), student));
        model.addAttribute("page", new SubmissionPage(data, rows, receipt, student,
                StatusBadge.project(data.project().status().name()).label(),
                feedbackAvailable, feedbackCounts));
        var tabs = new java.util.ArrayList<PageShell.Link>();
        tabs.add(link);
        if (student) tabs.add(new PageShell.Link("Mốc nộp của nhóm", "/projects/" + id + "/milestones", null));
        else {
            if (feedbackAvailable) tabs.add(navLinks.get(0));
            if (gradingQuery != null && gradingQuery.getIfAvailable() != null) {
                tabs.add(new PageShell.Link("Chấm điểm", "/projects/" + id + "/grading", null));
            }
        }
        model.addAttribute("submissionTabs", tabs);
        model.addAttribute("projectBadge", StatusBadge.project(data.project().status().name()));
        model.addAttribute("submissionPath", path);
        model.addAttribute("supervisionPath", "/projects/" + id + "/supervision");
        model.addAttribute("display", DISPLAY);
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        return "assessment/submission/detail";
    }

    @PostMapping(consumes = "multipart/form-data")
    @ResponseBody
    public ResponseEntity<?> submit(@PathVariable String projectId, @ModelAttribute SubmissionForm form,
            BindingResult binding, HttpServletRequest request) {
        access.requireAccount();
        Long id = parseId(projectId);
        access.requireMember(id);
        CsrfToken csrf = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
        if (csrf == null || request.getHeader(csrf.getHeaderName()) == null) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        var multipart = WebUtils.getNativeRequest(request, MultipartHttpServletRequest.class);
        try {
            Long milestoneId = parseId(form.milestoneId());
            schedules.getEffectiveSchedule(id, milestoneId);
            if (binding.hasErrors() || multipart == null || multipart.getMultiFileMap().size() != 1
                    || multipart.getFiles("file").size() != 1
                    || request.getParameterMap().entrySet().stream()
                            .anyMatch(field -> !FIELDS.contains(field.getKey()) || field.getValue().length != 1)) {
                throw new ContractException(ErrorCode.VALIDATION_FAILED);
            }
            var file = multipart.getFile("file");
            if (file == null || file.isEmpty()) {
                throw new ContractException(ErrorCode.VALIDATION_FAILED);
            }
            var input = new SubmissionInput(id, milestoneId, parseType(form.milestoneType()),
                    form.expectedAssignmentId() == null ? null : parseId(form.expectedAssignmentId()), parseVersion(form.projectVersion()), parseVersion(form.milestoneVersion()),
                    form.requestKey(), form.description(), form.repositoryUrl(),
                    file.getOriginalFilename(), file.getContentType());
            var receipt = writer.submit(input, file.getInputStream());
            return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "no-store")
                    .body(Map.of("submissionId", receipt.submissionId().toString()));
        } catch (IOException failure) {
            access.requireMember(id);
            return formError(new ContractException(ErrorCode.FILE_STORAGE_FAILED));
        } catch (ContractException failure) {
            if (failure.code() == ErrorCode.RESOURCE_NOT_FOUND || failure.code() == ErrorCode.ACCESS_DENIED) {
                throw failure;
            }
            access.requireMember(id);
            return formError(failure);
        }
    }

    @GetMapping("/{submissionId}/download")
    public void download(@PathVariable String projectId, @PathVariable String submissionId,
            HttpServletResponse response) throws IOException {
        access.requireAccount();
        Long id = parseId(projectId);
        access.requireReader(id);
        var download = history.download(id, parseId(submissionId));
        try (var input = download.input()) {
            response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
            response.setHeader("X-Content-Type-Options", "nosniff");
            response.setHeader(HttpHeaders.CONTENT_DISPOSITION,
                    ContentDisposition.attachment().filename(download.filename(), StandardCharsets.UTF_8).build().toString());
            response.setContentType(download.mediaType());
            response.setContentLengthLong(download.size());
            input.transferTo(response.getOutputStream());
        }
    }

    private static Long parseId(String value) {
        try {
            long id = Long.parseLong(value);
            if (id > 0) {
                return id;
            }
        } catch (NumberFormatException failure) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        throw new ContractException(ErrorCode.VALIDATION_FAILED);
    }

    private static MilestoneType parseType(String value) {
        if (value != null) {
            try {
                return MilestoneType.valueOf(value);
            } catch (IllegalArgumentException failure) {
                throw new ContractException(ErrorCode.VALIDATION_FAILED);
            }
        }
        throw new ContractException(ErrorCode.VALIDATION_FAILED);
    }

    private static Integer parseVersion(String value) {
        try {
            return Integer.valueOf(value);
        } catch (NumberFormatException failure) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
    }

    private static ResponseEntity<ContractError> formError(ContractException error) {
        int code = switch (error.code()) {
            case VALIDATION_FAILED -> 400;
            case FILE_STORAGE_FAILED -> 500;
            default -> 409;
        };
        return ResponseEntity.status(code).header(HttpHeaders.CACHE_CONTROL, "no-store").body(ContractError.from(error));
    }
}
