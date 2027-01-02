package vn.edu.ptit.courseproject.shared.web;

import java.util.*;

/** Chỉ nhận liên kết nội bộ đã được phía máy chủ cho phép trong phạm vi hiện hành. */
public record PageShell(String user, String role, String current, List<Group> groups,
                        List<Link> classes, String selected, List<Link> account, List<Link> crumbs) {
    public record Link(String label, String url, String icon) {
        public Link {
            if (url != null && (!url.startsWith("/") || url.startsWith("//")
                    || url.contains("\\") || url.chars().anyMatch(Character::isISOControl)))
                throw new IllegalArgumentException("Cần đường dẫn nội bộ");
        }
    }

    public record Group(String title, List<Link> links) {}

    /** Chỉ gọi sau khi máy chủ đã xác minh vai trò Phòng Giáo vụ. */
    public static List<Group> officeGroups(Long classId, List<Link> context) {
        String suffix = classId == null ? "" : "?classId=" + classId;
        var overviewGroup = new Group(
                null,
                List.of(
                        new Link("Bảng điều khiển", "/dashboard" + suffix, "\uf201"),
                        new Link("Kiểm tra & công bố điểm", "/publications" + suffix, "\uf058"),
                        new Link("Kết quả đã công bố", "/reports/results" + suffix, "\uf080")));
        var managementGroup = new Group(
                "Quản lý đào tạo",
                List.of(
                        new Link("Tài khoản", "/admin/accounts", "\uf0c0"),
                        new Link("Học kỳ", "/admin/semesters", "\uf073"),
                        new Link("Môn học", "/admin/courses", "\uf02d"),
                        new Link("Lớp học phần", "/admin/classes", "\uf19d")));
        var coordinationGroup = new Group(
                "Điều phối",
                List.of(new Link("Nguồn lực hướng dẫn", "/admin/coordination", "\uf0ae")));
        return List.of(overviewGroup, managementGroup, coordinationGroup, new Group("Lớp đang xem", context));
    }

    public PageShell forClass(Long classId, boolean allowTopics) {
        return forClass(classId, allowTopics, true);
    }

    public PageShell forClass(Long classId, boolean allowTopics, boolean allowResults) {
        if (classId == null) return this;
        var scoped = groups.stream().map(group -> new Group(group.title(), group.links().stream()
                .filter(link -> allowResults || !"/reports/results".equals(link.url()))
                .filter(link -> allowTopics || !"/lookup/topics".equals(link.url()))
                .map(link -> switch (link.url()) {
                    case "/dashboard", "/publications", "/reports/results", "/lookup/topics" ->
                            new Link(link.label(), link.url() + "?classId=" + classId, link.icon());
                    default -> link;
                }).toList())).toList();
        return new PageShell(user, role, current, scoped, classes, selected, account, crumbs);
    }

    public PageShell {
        Set<String> visited = new HashSet<>();
        groups = groups.stream().map(group -> new Group(group.title(), group.links().stream()
                .filter(link -> link.url() != null && visited.add(link.url())).toList()))
                .filter(group -> !group.links().isEmpty()).toList();
        classes = List.copyOf(classes);
        account = List.copyOf(account);
        crumbs = List.copyOf(crumbs);
    }
}
