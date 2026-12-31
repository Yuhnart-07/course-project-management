package vn.edu.ptit.courseproject.academic.account.presentation;

import java.util.List;
import org.jspecify.annotations.NullMarked;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.shared.web.PageShell;

/** Menu điều hướng Phòng Giáo vụ dùng chung trong nội bộ module academic theo MASTER.md §4. */
@NullMarked
public final class AcademicAdminNavigation {
    public static final String ACCOUNTS_PATH = "/admin/accounts";
    public static final String SEMESTERS_PATH = "/admin/semesters";
    public static final String COURSES_PATH = "/admin/courses";
    public static final String CLASSES_PATH = "/admin/classes";
    public static final String COORDINATION_PATH = "/admin/coordination";
    public static final String DASHBOARD_PATH = "/dashboard";
    public static final String TOPICS_LOOKUP_PATH = "/lookup/topics";
    public static final String RESULTS_PATH = "/reports/results";

    private AcademicAdminNavigation() {
    }

    public static PageShell shellFor(AccountRecord account, String currentPath, List<PageShell.Link> crumbs) {
        return shellFor(account.fullName(), account.userType(), currentPath, crumbs);
    }

    public static PageShell shellFor(String fullName, UserType userType, String currentPath, List<PageShell.Link> crumbs) {
        return switch (userType) {
            case ADMIN -> adminShell(fullName, currentPath, crumbs);
            case LECTURER -> lecturerShell(fullName, currentPath, crumbs);
            case STUDENT -> studentShell(fullName, currentPath, crumbs);
        };
    }

    public static PageShell adminShell(AccountRecord admin, String currentPath, List<PageShell.Link> crumbs) {
        return adminShell(admin.fullName(), currentPath, crumbs);
    }

    public static PageShell adminShell(String fullName, String currentPath, List<PageShell.Link> crumbs) {
        var overviewGroup = new PageShell.Group(
                "Tổng quan",
                List.of(
                        new PageShell.Link("Bảng điều khiển", DASHBOARD_PATH, "\uf201"),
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
        var personalGroup = new PageShell.Group("Cá nhân", accountMenu());
        return new PageShell(
                fullName,
                "Phòng Giáo vụ",
                currentPath,
                List.of(overviewGroup, managementGroup, coordinationGroup, personalGroup),
                List.of(),
                null,
                accountMenu(),
                crumbs);
    }

    public static PageShell lecturerShell(String fullName, String currentPath, List<PageShell.Link> crumbs) {
        var mainGroup = new PageShell.Group(
                "Giảng dạy & Hướng dẫn",
                List.of(
                        new PageShell.Link("Bảng điều khiển", DASHBOARD_PATH, "\uf201"),
                        new PageShell.Link("Tra cứu đề tài", TOPICS_LOOKUP_PATH, "\uf02d"),
                        new PageShell.Link("Kết quả & Xuất CSV", RESULTS_PATH, "\uf080")));
        var personalGroup = new PageShell.Group("Cá nhân", accountMenu());
        return new PageShell(
                fullName,
                "Giảng viên",
                currentPath,
                List.of(mainGroup, personalGroup),
                List.of(),
                null,
                accountMenu(),
                crumbs);
    }

    public static PageShell studentShell(String fullName, String currentPath, List<PageShell.Link> crumbs) {
        var mainGroup = new PageShell.Group(
                "Học tập",
                List.of(
                        new PageShell.Link("Bảng điều khiển", DASHBOARD_PATH, "\uf201"),
                        new PageShell.Link("Tra cứu đề tài", TOPICS_LOOKUP_PATH, "\uf02d"),
                        new PageShell.Link("Kết quả cá nhân", RESULTS_PATH, "\uf080")));
        var personalGroup = new PageShell.Group("Cá nhân", accountMenu());
        return new PageShell(
                fullName,
                "Sinh viên",
                currentPath,
                List.of(mainGroup, personalGroup),
                List.of(),
                null,
                accountMenu(),
                crumbs);
    }

    private static List<PageShell.Link> accountMenu() {
        return List.of(
                new PageShell.Link("Thông tin cá nhân", "/profile", "\uf007"),
                new PageShell.Link("Đổi mật khẩu", "/change-password", "\uf084"));
    }
}
