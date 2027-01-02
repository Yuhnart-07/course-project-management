package vn.edu.ptit.courseproject.registration.review.presentation;

import java.util.List;
import org.springframework.ui.Model;
import vn.edu.ptit.courseproject.registration.review.application.StaffAccess.Staff;
import vn.edu.ptit.courseproject.shared.web.PageShell;
import vn.edu.ptit.courseproject.shared.web.PageShell.Link;

public final class StaffPages {
    private StaffPages() {}

    public static void shell(Model model, Staff staff, String path, boolean office) {
        long classId = staff.course().classId();
        String root = "/registration/classes/" + classId + "/";
        var overviewLinks = List.of(
                        new Link("Bảng điều khiển", "/dashboard?classId=" + classId, "\uf201"),
                        new Link("Thông tin lớp", "/classes/" + classId + "/lifecycle", "\uf013"),
                        new Link("Bộ tiêu chí", "/classes/" + classId + "/rubric", "\uf0ae"),
                        new Link("Kết quả đã công bố", "/reports/results?classId=" + classId, "\uf080"));
        var links = office ? List.of(
                        new Link("Phân bổ sinh viên",root+"enrollment","\uf0c0"),
                        new Link("Công bố điểm","/publications","\uf058"))
                : List.of(new Link("Quản lý đề tài",root+"topic","\uf02d"),
                        new Link("Xét duyệt",root+"review/queue","\uf46d"),
                        new Link("Phân công",root+"assignment","\uf0c0"),
                        new Link("Đối chiếu",root+"closure","\uf00c"),
                        new Link("Lịch nộp","/classes/"+classId+"/milestones","\uf073"));
        var accountMenu = List.of(
                new Link("Thông tin cá nhân", "/profile", "\uf007"),
                new Link("Đổi mật khẩu", "/change-password", "\uf084"));
        var course = new Link(staff.course().code(),root+path,null);
        model.addAttribute("root",root);
        model.addAttribute("displayTime",java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
                .withZone(vn.edu.ptit.courseproject.shared.time.ServerTime.DISPLAY_ZONE));
        model.addAttribute("shell",new PageShell(staff.name(),office ? "Phòng Giáo vụ" : "Giảng viên phụ trách",
                root+path,office ? PageShell.officeGroups(classId, List.of(
                        links.get(0), overviewLinks.get(1), overviewLinks.get(2))) : List.of(
                        new PageShell.Group("Tổng quan",overviewLinks),
                        new PageShell.Group("Đồ án",links)),
                List.of(course),root+path,accountMenu,
                List.of(course,links.stream().filter(l -> l.url().equals(root+path)).findFirst().orElseThrow())));
    }
}
