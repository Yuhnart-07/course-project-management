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
