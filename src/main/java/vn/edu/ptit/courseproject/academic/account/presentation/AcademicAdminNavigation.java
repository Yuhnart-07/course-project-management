package vn.edu.ptit.courseproject.academic.account.presentation;

import java.util.List;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.shared.web.PageShell;

/** Menu điều hướng dùng chung trong nội bộ module academic theo MASTER.md §4. */
@NullMarked
public final class AcademicAdminNavigation {
    public static final String ACCOUNTS_PATH = "/admin/accounts";
    public static final String SEMESTERS_PATH = "/admin/semesters";
    public static final String COURSES_PATH = "/admin/courses";
    public static final String CLASSES_PATH = "/admin/classes";
    public static final String COORDINATION_PATH = "/admin/coordination";
    public static final String DASHBOARD_PATH = "/dashboard";
    public static final String PUBLICATIONS_PATH = "/publications";
    public static final String TOPICS_LOOKUP_PATH = "/lookup/topics";
    public static final String RESULTS_PATH = "/reports/results";

    private AcademicAdminNavigation() {
    }

    public static PageShell classShell(AccountRecord actor, String path, String title,
            List<vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassSummary> classes,
            @Nullable Long selectedId) {
        var links = classes.stream().map(c -> new PageShell.Link(c.code(), path + "?classId=" + c.id(), null)).toList();
        return shellFor(actor, path, List.of(new PageShell.Link(title, null, null)), links,
                selectedId == null ? null : path + "?classId=" + selectedId);
    }

    public static PageShell shellFor(AccountRecord account, String currentPath, List<PageShell.Link> crumbs) {
        return shellFor(account.fullName(), account.userType(), currentPath, crumbs, List.of(), null);
    }

    public static PageShell shellFor(
            AccountRecord account,
            String currentPath,
            List<PageShell.Link> crumbs,
            List<PageShell.Link> classLinks,
            @Nullable String selectedUrl) {
        return shellFor(account.fullName(), account.userType(), currentPath, crumbs, classLinks, selectedUrl);
    }

    public static PageShell shellFor(String fullName, UserType userType, String currentPath, List<PageShell.Link> crumbs) {
        return shellFor(fullName, userType, currentPath, crumbs, List.of(), null);
    }

    public static PageShell shellFor(
            String fullName,
            UserType userType,
            String currentPath,
            List<PageShell.Link> crumbs,
            List<PageShell.Link> classLinks,
            @Nullable String selectedUrl) {
        return switch (userType) {
            case ADMIN -> adminShell(fullName, currentPath, crumbs, classLinks, selectedUrl);
            case LECTURER -> lecturerShell(fullName, currentPath, crumbs, classLinks, selectedUrl);
            case STUDENT -> studentShell(fullName, currentPath, crumbs, classLinks, selectedUrl);
        };
    }

    public static PageShell adminShell(AccountRecord admin, String currentPath, List<PageShell.Link> crumbs) {
        return adminShell(admin.fullName(), currentPath, crumbs, List.of(), null);
    }

    public static PageShell adminShell(String fullName, String currentPath, List<PageShell.Link> crumbs) {
        return adminShell(fullName, currentPath, crumbs, List.of(), null);
    }

    public static PageShell adminShell(
            String fullName,
            String currentPath,
            List<PageShell.Link> crumbs,
            List<PageShell.Link> classLinks,
            @Nullable String selectedUrl) {
        var overviewGroup = new PageShell.Group(
                null,
                List.of(
                        new PageShell.Link("Bảng điều khiển", DASHBOARD_PATH, "\uf201"),
                        new PageShell.Link("Kiểm tra & công bố điểm", PUBLICATIONS_PATH, "\uf058"),
                        new PageShell.Link("Kết quả & Lịch sử", RESULTS_PATH, "\uf080")));
        var managementGroup = new PageShell.Group(
                "Quản lý đào tạo",
                List.of(
                        new PageShell.Link("Tài khoản", ACCOUNTS_PATH, "\uf0c0"),
                        new PageShell.Link("Học kỳ", SEMESTERS_PATH, "\uf073"),
                        new PageShell.Link("Môn học", COURSES_PATH, "\uf02d"),
                        new PageShell.Link("Lớp học phần", CLASSES_PATH, "\uf19d")));
        var coordinationGroup = new PageShell.Group(
                "Điều phối",
                List.of(new PageShell.Link("Nguồn lực hướng dẫn", COORDINATION_PATH, "\uf0ae")));
        return new PageShell(
                fullName,
                "Phòng Giáo vụ",
                normalizeSidebarPath(currentPath),
                List.of(overviewGroup, managementGroup, coordinationGroup),
                classLinks,
                selectedUrl,
                accountMenu(),
                crumbs);
    }

    public static PageShell lecturerShell(
            String fullName,
            String currentPath,
            List<PageShell.Link> crumbs,
            List<PageShell.Link> classLinks,
            @Nullable String selectedUrl) {
        var mainGroup = new PageShell.Group(
                null,
                List.of(
                        new PageShell.Link("Bảng điều khiển", DASHBOARD_PATH, "\uf201"),
                        new PageShell.Link("Tra cứu đề tài", TOPICS_LOOKUP_PATH, "\uf02d"),
                        new PageShell.Link("Kết quả & Xuất CSV", RESULTS_PATH, "\uf080")));
        return new PageShell(
                fullName,
                "Giảng viên",
                currentPath.startsWith("/classes/") ? DASHBOARD_PATH : currentPath,
                List.of(mainGroup),
                classLinks,
                selectedUrl,
                accountMenu(),
                crumbs);
    }

    public static PageShell studentShell(
            String fullName,
            String currentPath,
            List<PageShell.Link> crumbs,
            List<PageShell.Link> classLinks,
            @Nullable String selectedUrl) {
        var mainGroup = new PageShell.Group(
                null,
                List.of(
                        new PageShell.Link("Bảng điều khiển", DASHBOARD_PATH, "\uf201"),
                        new PageShell.Link("Tra cứu đề tài", TOPICS_LOOKUP_PATH, "\uf02d"),
                        new PageShell.Link("Kết quả cá nhân", RESULTS_PATH, "\uf080")));
        return new PageShell(
                fullName,
                "Sinh viên",
                currentPath.startsWith("/classes/") ? DASHBOARD_PATH : currentPath,
                List.of(mainGroup),
                classLinks,
                selectedUrl,
                accountMenu(),
                crumbs);
    }

    public static PageShell withoutTopicLookup(PageShell shell) {
        var groups = shell.groups().stream().map(group -> new PageShell.Group(group.title(),
                group.links().stream().filter(link -> !TOPICS_LOOKUP_PATH.equals(link.url())).toList())).toList();
        return new PageShell(shell.user(), shell.role(), shell.current(), groups, shell.classes(), shell.selected(),
                shell.account(), shell.crumbs());
    }

    private static String normalizeSidebarPath(String currentPath) {
        if (currentPath.startsWith("/classes/")) {
            return CLASSES_PATH;
        }
        return currentPath;
    }

    private static List<PageShell.Link> accountMenu() {
        return List.of(
                new PageShell.Link("Thông tin cá nhân", "/profile", "\uf007"),
                new PageShell.Link("Đổi mật khẩu", "/change-password", "\uf084"));
    }
}
