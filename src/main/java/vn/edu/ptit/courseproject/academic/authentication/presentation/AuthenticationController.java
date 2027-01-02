package vn.edu.ptit.courseproject.academic.authentication.presentation;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.edu.ptit.courseproject.academic.account.presentation.AcademicAdminNavigation;
import vn.edu.ptit.courseproject.academic.authentication.application.AuthenticationService;
import vn.edu.ptit.courseproject.academic.authentication.application.dto.InvalidPasswordChangeException;
import vn.edu.ptit.courseproject.academic.authentication.application.dto.LoginOutcome;
import vn.edu.ptit.courseproject.academic.authentication.application.dto.UserProfileView;
import vn.edu.ptit.courseproject.academic.authentication.domain.AcademicPrincipal;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.authentication.presentation.form.ChangePasswordForm;
import vn.edu.ptit.courseproject.academic.authentication.presentation.form.LoginForm;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;
import vn.edu.ptit.courseproject.shared.web.PageShell;

@NullMarked
@Controller
@Conditional(AcademicDatabaseCondition.class)
public class AuthenticationController {
    public static final String LOGIN_PATH = "/login";
    public static final String CHANGE_PASSWORD_PATH = "/change-password";
    public static final String PROFILE_PATH = "/profile";
    public static final String LOGOUT_PATH = "/logout";

    private final AuthenticationService authenticationService;
    private final CurrentUser currentUser;
    private final HttpSessionSecurityContextRepository securityContextRepository =
            new HttpSessionSecurityContextRepository();

    public AuthenticationController(
            AuthenticationService authenticationService,
            CurrentUser currentUser) {
        this.authenticationService = authenticationService;
        this.currentUser = currentUser;
    }

    @GetMapping("/")
    public String home(HttpServletRequest request) {
        if (currentUser.userId().isEmpty()) {
            return "redirect:" + LOGIN_PATH;
        }
        try {
            AccountRecord account = authenticationService.requireActiveAccount();
            return "redirect:" + (account.mustChangePassword()
                    ? CHANGE_PASSWORD_PATH
                    : AcademicAdminNavigation.DASHBOARD_PATH);
        } catch (ContractException ignored) {
            clearSession(request);
            return "redirect:" + LOGIN_PATH + "?expired=1";
        }
    }

    @GetMapping(LOGIN_PATH)
    public String loginPage(
            @RequestParam(name = "expired", required = false) @Nullable String expired,
            @RequestParam(name = "loggedOut", required = false) @Nullable String loggedOut,
            HttpServletRequest request,
            Model model) {
        if (currentUser.userId().isPresent()) {
            try {
                AccountRecord account = authenticationService.requireActiveAccount();
                return "redirect:" + (account.mustChangePassword()
                        ? CHANGE_PASSWORD_PATH
                        : AcademicAdminNavigation.DASHBOARD_PATH);
            } catch (ContractException ignored) {
                clearSession(request);
            }
        }
        String loginState = "normal";
        if (expired != null) {
            loginState = "expired";
        } else if (loggedOut != null) {
            loginState = "loggedOut";
        }
        populateLoginModel(model, loginState, LOGIN_PATH, Map.of());
        return "academic/authentication/login";
    }

    @PostMapping(LOGIN_PATH)
    public String login(
            @ModelAttribute LoginForm form,
            BindingResult binding,
            HttpServletRequest request,
            HttpServletResponse response,
            Model model) {
        LoginOutcome outcome = authenticationService.authenticate(form.username(), form.password());
        if (!outcome.authenticated() || outcome.principal() == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            populateLoginModel(model, "failed", LOGIN_PATH, Map.of());
            return "academic/authentication/login";
        }
        establishSession(outcome.principal(), request, response, true, true);
        return "redirect:" + (outcome.mustChangePassword()
                ? CHANGE_PASSWORD_PATH
                : AcademicAdminNavigation.DASHBOARD_PATH);
    }

    @GetMapping(CHANGE_PASSWORD_PATH)
    public String changePasswordPage(Model model) {
        AccountRecord account = authenticationService.requireActiveAccount();
        if (account.mustChangePassword()) {
            populateLoginModel(model, "temporary", CHANGE_PASSWORD_PATH, Map.of());
            return "academic/authentication/login";
        }
        populateChangePasswordModel(model, AuthenticationService.toProfileView(account), Map.of());
        return "academic/authentication/change-password";
    }

    @PostMapping(CHANGE_PASSWORD_PATH)
    public String changePassword(
            @ModelAttribute ChangePasswordForm form,
            BindingResult binding,
            HttpServletRequest request,
            HttpServletResponse response,
            Model model,
            RedirectAttributes redirectAttributes) {
        AccountRecord account = authenticationService.requireActiveAccount();
        try {
            AcademicPrincipal updatedPrincipal = authenticationService.changePassword(
                    form.currentPassword(),
                    form.newPassword(),
                    form.confirmPassword());
            establishSession(updatedPrincipal, request, response, true, false);
            if (account.mustChangePassword()) {
                redirectAttributes.addFlashAttribute("statusMessage", "Đổi mật khẩu thành công.");
                return "redirect:" + AcademicAdminNavigation.DASHBOARD_PATH;
            }
            return "redirect:" + PROFILE_PATH + "?passwordChanged=1";
        } catch (InvalidPasswordChangeException ex) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            if (account.mustChangePassword()) {
                populateLoginModel(model, "temporary", CHANGE_PASSWORD_PATH, ex.fieldErrors());
                return "academic/authentication/login";
            }
            populateChangePasswordModel(model, AuthenticationService.toProfileView(account), ex.fieldErrors());
            return "academic/authentication/change-password";
        }
    }

    @GetMapping(PROFILE_PATH)
    public String profile(
            @RequestParam(name = "passwordChanged", required = false) @Nullable String passwordChanged,
            Model model) {
        AccountRecord account = authenticationService.requireActiveAccount();
        if (account.mustChangePassword()) {
            return "redirect:" + CHANGE_PASSWORD_PATH;
        }
        UserProfileView profile = AuthenticationService.toProfileView(account);
        model.addAttribute("shell", buildShell(profile, PROFILE_PATH, "Thông tin cá nhân"));
        model.addAttribute("profile", profile);
        model.addAttribute("details", buildProfileDetails(profile));
        model.addAttribute("passwordChanged", passwordChanged != null);
        model.addAttribute("changePasswordPath", CHANGE_PASSWORD_PATH);
        model.addAttribute("logoutPath", LOGOUT_PATH);
        return "academic/authentication/profile";
    }

    @PostMapping(LOGOUT_PATH)
    public String logout(HttpServletRequest request) {
        clearSession(request);
        return "redirect:" + LOGIN_PATH + "?loggedOut=1";
    }

    private void establishSession(
            AcademicPrincipal principal,
            HttpServletRequest request,
            HttpServletResponse response,
            boolean rotateSessionId,
            boolean invalidateExisting) {
        HttpSession existing = request.getSession(false);
        if (invalidateExisting && existing != null) {
            existing.invalidate();
            request.getSession(true);
        } else if (rotateSessionId && existing != null) {
            request.changeSessionId();
        } else if (existing == null) {
            request.getSession(true);
        }
        var authentication = UsernamePasswordAuthenticationToken.authenticated(
                principal,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + principal.userType().name())));
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
    }

    private void clearSession(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
    }

    private static void populateLoginModel(
            Model model,
            String loginState,
            String submitPath,
            Map<String, String> errors) {
        model.addAttribute("loginState", loginState);
        model.addAttribute("submitPath", submitPath);
        model.addAttribute("errors", errors);
    }

    private static void populateChangePasswordModel(
            Model model,
            UserProfileView profile,
            Map<String, String> errors) {
        model.addAttribute("shell", buildShell(profile, CHANGE_PASSWORD_PATH, "Đổi mật khẩu"));
        model.addAttribute("submitPath", CHANGE_PASSWORD_PATH);
        model.addAttribute("profilePath", PROFILE_PATH);
        model.addAttribute("errors", errors);
    }

    private static PageShell buildShell(UserProfileView profile, String currentPath, String pageLabel) {
        return AcademicAdminNavigation.shellFor(
                profile.fullName(),
                profile.userType(),
                currentPath,
                List.of(new PageShell.Link(pageLabel, null, null)));
    }

    private static Map<String, String> buildProfileDetails(UserProfileView profile) {
        Map<String, String> details = new LinkedHashMap<>();
        details.put("Họ và tên", profile.fullName());
        details.put("Tên đăng nhập", profile.username());
        details.put("Email", profile.email());
        details.put("Vai trò", profile.roleLabel());
        if (profile.studentCode() != null) {
            details.put("Mã sinh viên", profile.studentCode());
        }
        return details;
    }
}
