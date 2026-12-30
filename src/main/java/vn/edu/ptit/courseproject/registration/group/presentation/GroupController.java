package vn.edu.ptit.courseproject.registration.group.presentation;

import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.edu.ptit.courseproject.registration.group.application.GroupService;
import vn.edu.ptit.courseproject.shared.web.PageShell;
import vn.edu.ptit.courseproject.shared.web.PageShell.Link;

@Controller
@RequestMapping("/registration/classes/{classId}/group")
public class GroupController {
    private final GroupService service;

    public GroupController(GroupService service) {
        this.service = service;
    }

    @GetMapping
    public String show(@PathVariable long classId, Model model) {
        var view = service.view(classId);
        String url = "/registration/classes/" + classId + "/group";
        var link = new Link("Nhóm của tôi", url, "\uf0c0");
        var course = new Link(view.code(), url, null);
        model.addAttribute("shell", new PageShell(view.user(), view.leader() ? "Trưởng nhóm" : "Sinh viên",
                url, List.of(new PageShell.Group("Đồ án", List.of(link))), List.of(course), url,
                List.of(), List.of(course, link)));
        model.addAttribute("base", url);
        model.addAttribute("v", view);
        return "registration/group/detail";
    }

    @PostMapping("/{action:create|invite|cancel|accept|decline|leave|remove|transfer|dissolve}")
    public String change(@PathVariable long classId, @PathVariable String action,
            @RequestParam(required = false) String group, @RequestParam(required = false) String target,
            @RequestParam(required = false) String name, Model model, RedirectAttributes redirect) {
        String error = service.change(classId, action, group, target, name);
        if (error != null) {
            model.addAttribute("name", name);
            model.addAttribute("nameError", error);
            return show(classId, model);
        }
        redirect.addFlashAttribute("notice", "Đã cập nhật thông tin nhóm.");
        return "redirect:/registration/classes/" + classId + "/group";
    }
}
