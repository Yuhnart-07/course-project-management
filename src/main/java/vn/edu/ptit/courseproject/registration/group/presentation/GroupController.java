package vn.edu.ptit.courseproject.registration.group.presentation;

import java.util.List;
import vn.edu.ptit.courseproject.registration.registrationrequest.application.RequestService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.edu.ptit.courseproject.registration.group.application.GroupService;
import vn.edu.ptit.courseproject.registration.review.application.StaffAccess;
import vn.edu.ptit.courseproject.shared.web.PageShell;
import vn.edu.ptit.courseproject.shared.web.PageShell.Link;

@Controller
@RequestMapping("/registration/classes/{classId}/group")
public class GroupController {
    private final GroupService service;

    private final RequestService requests;

    public GroupController(GroupService service, RequestService requests) {
        this.requests = requests;
        this.service = service;
    }

    @GetMapping
    public String show(@PathVariable("classId") String rawClassId, Model model) {
        service.requireStudent();
        long classId = StaffAccess.id(rawClassId);
        var view = service.view(classId);
        if (view.leader()) model.addAttribute("registrationAction", requests.registrationAction(classId, view));
        String url = "/registration/classes/" + classId + "/group";
        var overviewLinks = List.of(
                new Link("Bảng điều khiển", "/dashboard?classId=" + classId, "\uf201"),
                new Link("Tra cứu đề tài", "/lookup/topics?classId=" + classId, "\uf02d"),
                new Link("Bộ tiêu chí", "/classes/" + classId + "/rubric", "\uf0ae"),
                new Link("Kết quả cá nhân", "/reports/results?classId=" + classId, "\uf080"));
        var link = new Link("Nhóm của tôi", url, "\uf0c0");
        var accountMenu = List.of(
                new Link("Thông tin cá nhân", "/profile", "\uf007"),
                new Link("Đổi mật khẩu", "/change-password", "\uf084"));
        var course = new Link(view.code(), url, null);
        model.addAttribute("shell", new PageShell(view.user(), view.leader() ? "Trưởng nhóm" : "Sinh viên",
                url, List.of(
                        new PageShell.Group("Tổng quan", overviewLinks),
                        new PageShell.Group("Đồ án", List.of(link))),
                List.of(course), url, accountMenu, List.of(course, link)));
        model.addAttribute("base", url);
        model.addAttribute("v", view);
        return "registration/group/detail";
    }

    @PostMapping("/{action:create|invite|cancel|accept|decline|leave|remove|transfer|dissolve}")
    public String change(@PathVariable("classId") String rawClassId, @PathVariable String action,
            @RequestParam(required = false) String group, @RequestParam(required = false) String target,
            @RequestParam(required = false) String name, Model model, RedirectAttributes redirect) {
        service.requireStudent();
        long classId = StaffAccess.id(rawClassId);
        String error = service.change(classId, action, group, target, name);
        if (error != null) {
            model.addAttribute("name", name);
            model.addAttribute("nameError", error);
            return show(rawClassId, model);
        }
        redirect.addFlashAttribute("notice", "Đã cập nhật thông tin nhóm.");
        return "redirect:/registration/classes/" + classId + "/group";
    }
}
