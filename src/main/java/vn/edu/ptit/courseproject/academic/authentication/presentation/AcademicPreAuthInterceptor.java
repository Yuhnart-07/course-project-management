package vn.edu.ptit.courseproject.academic.authentication.presentation;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.Conditional;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.security.core.context.SecurityContextHolder;
import vn.edu.ptit.courseproject.academic.authentication.domain.AcademicPrincipal;
import vn.edu.ptit.courseproject.academic.account.presentation.AcademicAdminNavigation;
import vn.edu.ptit.courseproject.shared.web.PageShell;
import vn.edu.ptit.courseproject.academic.account.application.AccountManagementService;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import vn.edu.ptit.courseproject.academic.authentication.application.AcademicActorGuard;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.lecturer.domain.LecturerAllocationRepository;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;

/**
 * Kiểm tra quyền máy chủ trước khi Spring MVC bind {@code @PathVariable}/{@code @RequestParam}/{@code @ModelAttribute},
 * đảm bảo trả về 403 thay vì 400 khi người dùng không đủ quyền gửi tham số sai kiểu.
 */
@NullMarked
@Component
@Conditional(AcademicDatabaseCondition.class)
public class AcademicPreAuthInterceptor implements HandlerInterceptor {
    private final AccountManagementService accountManagementService;
    private final AcademicActorGuard actorGuard;
    private final LecturerAllocationRepository lecturerAllocationRepository;

    public AcademicPreAuthInterceptor(
            AccountManagementService accountManagementService,
            AcademicActorGuard actorGuard,
            LecturerAllocationRepository lecturerAllocationRepository) {
        this.accountManagementService = Objects.requireNonNull(accountManagementService, "accountManagementService");
        this.actorGuard = Objects.requireNonNull(actorGuard, "actorGuard");
        this.lecturerAllocationRepository = Objects.requireNonNull(lecturerAllocationRepository, "lecturerAllocationRepository");
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String uri = request.getRequestURI();
        String contextPath = request.getContextPath();
        String path = (contextPath != null && !contextPath.isEmpty() && uri.startsWith(contextPath))
                ? uri.substring(contextPath.length())
                : uri;

        if (path.startsWith("/admin/")) {
            accountManagementService.requireAdmin();
            return true;
        }

        if (path.startsWith("/classes/")
                || path.startsWith("/dashboard")
                || path.startsWith("/lookup/")
                || path.startsWith("/reports/")) {
            AccountRecord actor = actorGuard.requireActiveActor();
            if (("/reports/results/export".equals(path) && actor.userType() != UserType.LECTURER)
                    || (path.startsWith("/reports/results/personal/") && actor.userType() != UserType.STUDENT)) {
                throw new ContractException(ErrorCode.ACCESS_DENIED);
            }
            if (path.startsWith("/classes/")) {
                if ("GET".equalsIgnoreCase(request.getMethod()) && path.endsWith("/lifecycle")) {
                    enforceLifecycleViewAuthorization(path, actor);
                } else if ("GET".equalsIgnoreCase(request.getMethod()) && path.endsWith("/rubric")) {
                    Long id = extractClassId(path);
                    if (id != null) {
                        actorGuard.requireRubricScope(id);
                    }
                } else if ("POST".equalsIgnoreCase(request.getMethod())) {
                    enforceClassPostAuthorization(path, actor);
                }
            }
            return true;
        }

        return true;
    }

    @Override
    public void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler,
            @Nullable ModelAndView view) {
        if (view == null || !(view.getModel().get("shell") instanceof PageShell shell)) {
            return;
        }
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AcademicPrincipal actor
                && actor.userType() == UserType.LECTURER && !lecturerAllocationRepository.coordinatesAnyClass(actor.userId())) {
            view.addObject("shell", AcademicAdminNavigation.withoutTopicLookup(shell));
        }
    }

    private void enforceLifecycleViewAuthorization(String path, AccountRecord actor) {
        if (actor.userType() == UserType.ADMIN) {
            return;
        }
        if (actor.userType() != UserType.LECTURER) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        Long classId = extractClassId(path);
        if (classId != null && !lecturerAllocationRepository.isCurrentCoordinator(classId, actor.userId())) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
    }

    private void enforceClassPostAuthorization(String path, AccountRecord actor) {
        // Các thao tác vòng đời chỉ dành cho Phòng Giáo vụ
        if (path.endsWith("/lifecycle/plan-adjustment")
                || path.endsWith("/lifecycle/close")) {
            if (actor.userType() != UserType.ADMIN) {
                throw new ContractException(ErrorCode.ACCESS_DENIED);
            }
            return;
        }
        // Mở đăng ký thực tế: Phòng Giáo vụ hoặc GV phụ trách hiện hành
        if (path.endsWith("/lifecycle/open-registration")) {
            if (actor.userType() == UserType.ADMIN) {
                return;
            }
            if (actor.userType() != UserType.LECTURER) {
                throw new ContractException(ErrorCode.ACCESS_DENIED);
            }
            Long classId = extractClassId(path);
            if (classId != null && !lecturerAllocationRepository.isCurrentCoordinator(classId, actor.userId())) {
                throw new ContractException(ErrorCode.ACCESS_DENIED);
            }
            return;
        }
        // Cấu hình chính sách / kích hoạt lớp / chỉnh sửa rubric: chỉ GV phụ trách hiện hành
        if (path.endsWith("/lifecycle/plan-adjustment-request")
                || path.endsWith("/lifecycle/policy")
                || path.endsWith("/lifecycle/activate")
                || path.endsWith("/rubric")) {
            if (actor.userType() != UserType.LECTURER) {
                throw new ContractException(ErrorCode.ACCESS_DENIED);
            }
            Long classId = extractClassId(path);
            if (classId != null && !lecturerAllocationRepository.isCurrentCoordinator(classId, actor.userId())) {
                throw new ContractException(ErrorCode.ACCESS_DENIED);
            }
        }
    }

    private static @Nullable Long extractClassId(String path) {
        // "/classes/{id}/..."
        String[] parts = path.split("/");
        if (parts.length < 3) {
            return null;
        }
        try {
            return Long.valueOf(parts[2]);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
