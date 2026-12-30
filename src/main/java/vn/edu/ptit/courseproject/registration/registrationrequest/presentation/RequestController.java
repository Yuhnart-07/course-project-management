package vn.edu.ptit.courseproject.registration.registrationrequest.presentation;

import java.util.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.edu.ptit.courseproject.registration.registrationrequest.application.RequestService;
import vn.edu.ptit.courseproject.shared.web.PageShell;
import vn.edu.ptit.courseproject.shared.web.PageShell.Link;

@Controller
@RequestMapping("/registration/classes/{classId}/registration-request")
public class RequestController {
    private final RequestService service;
    public RequestController(RequestService service) { this.service = service; }

    @GetMapping
    public String show(@PathVariable long classId, Model model) {
        var page = service.page(classId);
        var v = page.student();
        String root = "/registration/classes/" + classId;
        String url = root + "/registration-request";
        var link = new Link("Đăng ký đề tài", url, "\uf02d");
        var group = new Link("Nhóm của tôi", root+"/group","\uf0c0");
        model.addAttribute("shell", new PageShell(v.user(),"Trưởng nhóm",url,
                List.of(new PageShell.Group("Đồ án",List.of(group,link))),List.of(new Link(v.code(),url,null)),
                url,List.of(),List.of(group,link)));
        model.addAttribute("page",page);
        model.addAttribute("base",url);
        var r = page.request();
        var fields = new HashMap<String,String>();
        boolean ownProposal = Objects.equals(r.topicId(),r.lastTopic())
                && ("REJECTED".equals(r.status()) || "PROPOSED".equals(r.lastSource()));
        boolean unavailable = !ownProposal && r.topicId()!=null && page.editable()
                && page.topics().stream().noneMatch(t -> r.topicId().equals(t.id()) && !t.taken());
        model.addAttribute("unavailable",unavailable);
        fields.put("topic",unavailable ? "unavailable" : ownProposal ? "" : Objects.toString(r.topicId(),""));
        fields.put("title",r.title());
        fields.put("description",r.description());
        fields.put("objectives",r.objectives());
        fields.put("scope",r.scope());
        if (!model.containsAttribute("fields")) model.addAttribute("fields",fields);
        return "registration/registration-request/form";
    }

    @PostMapping("/{operation:draft|submit}")
    public String save(@PathVariable long classId, @PathVariable String operation,
            @RequestParam Map<String,String> fields, Model model, RedirectAttributes redirect) {
        boolean submit = operation.equals("submit");
        var result = service.save(classId,submit,fields);
        if (result.error()!=null) {
            model.addAttribute("error",result.error());
            model.addAttribute("fields",fields);
            return show(classId,model);
        }
        redirect.addFlashAttribute("notice",result.warning()
                ? "Đã gửi. Số sinh viên còn lại chưa thể chia nhóm theo sĩ số lớp."
                : submit ? "Đã gửi đăng ký." : "Đã lưu nháp.");
        return "redirect:/registration/classes/"+classId+"/registration-request";
    }
}
