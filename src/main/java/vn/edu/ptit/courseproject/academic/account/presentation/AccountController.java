package vn.edu.ptit.courseproject.academic.account.presentation;

import jakarta.servlet.http.HttpServletResponse;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.hibernate.exception.ConstraintViolationException;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.edu.ptit.courseproject.academic.account.application.AccountManagementService;
import vn.edu.ptit.courseproject.academic.account.application.dto.AccountCreateCommand;
import vn.edu.ptit.courseproject.academic.account.application.dto.AccountCreateResult;
import vn.edu.ptit.courseproject.academic.account.application.dto.AccountUpdateCommand;
import vn.edu.ptit.courseproject.academic.account.application.dto.FieldValidationException;
import vn.edu.ptit.courseproject.academic.account.application.dto.PasswordResetResult;
import vn.edu.ptit.courseproject.academic.account.domain.ManagedAccount;
import vn.edu.ptit.courseproject.academic.account.presentation.form.AccountCreateForm;
import vn.edu.ptit.courseproject.academic.account.presentation.form.AccountEditForm;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.shared.pagination.PageRequest;
import vn.edu.ptit.courseproject.shared.pagination.PageResult;
import vn.edu.ptit.courseproject.shared.web.PageLinks;
import vn.edu.ptit.courseproject.shared.web.PageShell;

@NullMarked
@Controller
@Conditional(AcademicDatabaseCondition.class)
@RequestMapping(AcademicAdminNavigation.ACCOUNTS_PATH)
public class AccountController {
    private static final int PAGE_SIZE = 20;

    private final AccountManagementService service;

    public AccountController(AccountManagementService service) {
        this.service = service;
    }

    @GetMapping
    public String list(
            @RequestParam(name = "q", required = false) @Nullable String keyword,
            @RequestParam(name = "type", required = false) @Nullable String type,
            @RequestParam(name = "page", defaultValue = "0") int page,
            Model model) {
        AccountRecord admin = service.requireAdmin();
        int safePage = Math.max(page, 0);
        UserType filterType = parseUserType(type);
        PageRequest pageRequest = new PageRequest(safePage, PAGE_SIZE, null, true);
        PageResult<ManagedAccount> result = service.list(keyword, filterType, pageRequest);

        model.addAttribute("shell", AcademicAdminNavigation.adminShell(
                admin,
                AcademicAdminNavigation.ACCOUNTS_PATH,
                List.of(new PageShell.Link("Tài khoản", null, null))));
        model.addAttribute("accounts", result.items());
        model.addAttribute("paging", PageLinks.of(pageRequest, result, p -> buildListUrl(keyword, filterType, p)));
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        model.addAttribute("selectedType", filterType == null ? "" : filterType.name());
        model.addAttribute("typeOptions", filterTypeOptions());
        model.addAttribute("currentAdminId", admin.userId());
        model.addAttribute("basePath", AcademicAdminNavigation.ACCOUNTS_PATH);
        return "academic/account/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        AccountRecord admin = service.requireAdmin();
        populateCreateModel(model, admin, new AccountCreateForm(null, null, null, UserType.STUDENT.name(), null), Map.of());
        return "academic/account/create-form";
    }

    @PostMapping
    public String create(
            @ModelAttribute AccountCreateForm form,
            BindingResult binding,
            Model model,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes) {
        AccountRecord admin = service.requireAdmin();
        Map<String, String> errors = new LinkedHashMap<>();
        try {
            AccountCreateResult created = service.create(new AccountCreateCommand(
                    form.username(),
                    form.email(),
                    form.fullName(),
                    form.userType(),
                    form.studentCode()));
            redirectAttributes.addFlashAttribute("issuedUsername", created.username());
            redirectAttributes.addFlashAttribute("issuedTemporaryPassword", created.temporaryPassword());
            redirectAttributes.addFlashAttribute("statusMessage", "Đã tạo tài khoản thành công.");
            return "redirect:" + AcademicAdminNavigation.ACCOUNTS_PATH;
        } catch (FieldValidationException ex) {
            errors.putAll(ex.fieldErrors());
        } catch (DataIntegrityViolationException ex) {
            mapConstraintError(ex, errors);
        }
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        populateCreateModel(model, admin, form, errors);
        return "academic/account/create-form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        AccountRecord admin = service.requireAdmin();
        ManagedAccount account = service.get(id);
        var form = new AccountEditForm(account.email(), account.fullName(), account.studentCode());
        populateEditModel(model, admin, account, form, Map.of());
        return "academic/account/edit-form";
    }

    @PostMapping("/{id}")
    public String update(
            @PathVariable Long id,
            @ModelAttribute AccountEditForm form,
            BindingResult binding,
            Model model,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes) {
        AccountRecord admin = service.requireAdmin();
        ManagedAccount existing = service.get(id);
        Map<String, String> errors = new LinkedHashMap<>();
        try {
            service.update(id, new AccountUpdateCommand(form.email(), form.fullName(), form.studentCode()));
            redirectAttributes.addFlashAttribute("statusMessage", "Đã cập nhật tài khoản thành công.");
            return "redirect:" + AcademicAdminNavigation.ACCOUNTS_PATH;
        } catch (FieldValidationException ex) {
            errors.putAll(ex.fieldErrors());
        } catch (DataIntegrityViolationException ex) {
            mapConstraintError(ex, errors);
        }
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        populateEditModel(model, admin, existing, form, errors);
        return "academic/account/edit-form";
    }

    @PostMapping("/{id}/lock")
    public String lock(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        service.setEnabled(id, false);
        redirectAttributes.addFlashAttribute("statusMessage", "Đã khóa tài khoản và vô hiệu hóa phiên hiện hành.");
        return "redirect:" + AcademicAdminNavigation.ACCOUNTS_PATH;
    }

    @PostMapping("/{id}/unlock")
    public String unlock(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        service.setEnabled(id, true);
        redirectAttributes.addFlashAttribute("statusMessage", "Đã mở khóa tài khoản.");
        return "redirect:" + AcademicAdminNavigation.ACCOUNTS_PATH;
    }

    @PostMapping("/{id}/reset-password")
    public String resetPassword(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        PasswordResetResult result = service.resetTemporaryPassword(id);
        redirectAttributes.addFlashAttribute("issuedUsername", result.username());
        redirectAttributes.addFlashAttribute("issuedTemporaryPassword", result.temporaryPassword());
        redirectAttributes.addFlashAttribute("statusMessage", "Đã cấp lại mật khẩu tạm và vô hiệu hóa phiên cũ.");
        return "redirect:" + AcademicAdminNavigation.ACCOUNTS_PATH;
    }

    private static void populateCreateModel(
            Model model,
            AccountRecord admin,
            AccountCreateForm form,
            Map<String, String> errors) {
        model.addAttribute("shell", AcademicAdminNavigation.adminShell(
                admin,
                AcademicAdminNavigation.ACCOUNTS_PATH,
                List.of(
                        new PageShell.Link("Tài khoản", AcademicAdminNavigation.ACCOUNTS_PATH, null),
                        new PageShell.Link("Tạo tài khoản", null, null))));
        model.addAttribute("form", form);
        model.addAttribute("errors", errors);
        model.addAttribute("userTypeOptions", userTypeOptions());
        model.addAttribute("basePath", AcademicAdminNavigation.ACCOUNTS_PATH);
    }

    private static void populateEditModel(
            Model model,
            AccountRecord admin,
            ManagedAccount account,
            AccountEditForm form,
            Map<String, String> errors) {
        model.addAttribute("shell", AcademicAdminNavigation.adminShell(
                admin,
                AcademicAdminNavigation.ACCOUNTS_PATH,
                List.of(
                        new PageShell.Link("Tài khoản", AcademicAdminNavigation.ACCOUNTS_PATH, null),
                        new PageShell.Link("Cập nhật tài khoản", null, null))));
        model.addAttribute("account", account);
        model.addAttribute("form", form);
        model.addAttribute("errors", errors);
        model.addAttribute("basePath", AcademicAdminNavigation.ACCOUNTS_PATH);
    }

    private static Map<String, String> userTypeOptions() {
        Map<String, String> options = new LinkedHashMap<>();
        options.put(UserType.STUDENT.name(), "Sinh viên");
        options.put(UserType.LECTURER.name(), "Giảng viên");
        options.put(UserType.ADMIN.name(), "Phòng Giáo vụ");
        return options;
    }

    private static Map<String, String> filterTypeOptions() {
        Map<String, String> options = new LinkedHashMap<>();
        options.put("", "Tất cả loại tài khoản");
        options.putAll(userTypeOptions());
        return options;
    }

    private static @Nullable UserType parseUserType(@Nullable String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return UserType.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static String buildListUrl(@Nullable String keyword, @Nullable UserType type, int page) {
        var sb = new StringBuilder(AcademicAdminNavigation.ACCOUNTS_PATH).append("?page=").append(page);
        if (keyword != null && !keyword.isBlank()) {
            sb.append("&q=").append(URLEncoder.encode(keyword.trim(), StandardCharsets.UTF_8));
        }
        if (type != null) {
            sb.append("&type=").append(type.name());
        }
        return sb.toString();
    }

    private static void mapConstraintError(DataIntegrityViolationException failure, Map<String, String> errors) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException constraint && constraint.getConstraintName() != null) {
                switch (constraint.getConstraintName()) {
                    case "uq_accounts_username" -> {
                        errors.put("username", "Tên đăng nhập đã tồn tại.");
                        return;
                    }
                    case "uq_users_email" -> {
                        errors.put("email", "Email đã tồn tại.");
                        return;
                    }
                    case "uq_student_profiles_student_code" -> {
                        errors.put("studentCode", "Mã sinh viên đã tồn tại.");
                        return;
                    }
                    default -> {
                    }
                }
            }
        }
        throw failure;
    }
}
