package vn.edu.ptit.courseproject.registration.registrationrequest.presentation;

import java.util.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.edu.ptit.courseproject.registration.registrationrequest.application.RequestService;
import vn.edu.ptit.courseproject.registration.review.application.StaffAccess;
import vn.edu.ptit.courseproject.shared.web.PageShell;
import vn.edu.ptit.courseproject.shared.web.PageShell.Link;

@Controller
@RequestMapping("/registration/classes/{classId}/registration-request")
public class RequestController {
    private final RequestService service;
    public RequestController(RequestService service) { this.service = service; }

    @GetMapping
    public String show(@PathVariable("classId") String rawClassId, Model model) {
        service.requireStudent();
        long classId = StaffAccess.id(rawClassId);
        var page = service.page(classId);
        var v = page.student();
        String root = "/registration/classes/" + classId;
        String url = root + "/registration-request";
        var overviewLinks = List.of(
                new Link("Bảng điều khiển", "/dashboard?classId=" + classId, "\uf201"),
                new Link("Tra cứu đề tài", "/lookup/topics?classId=" + classId, "\uf02d"),
                new Link("Bộ tiêu chí", "/classes/" + classId + "/rubric", "\uf0ae"),
                new Link("Kết quả cá nhân", "/reports/results?classId=" + classId, "\uf080"));
        var link = new Link("Đăng ký đề tài", url, "\uf02d");
        var group = new Link("Nhóm của tôi", root+"/group","\uf0c0");
        var accountMenu = List.of(
                new Link("Thông tin cá nhân", "/profile", "\uf007"),
                new Link("Đổi mật khẩu", "/change-password", "\uf084"));
        model.addAttribute("shell", new PageShell(v.user(),"Trưởng nhóm",url,
                List.of(
                        new PageShell.Group("Tổng quan", overviewLinks),
                        new PageShell.Group("Đồ án",List.of(group,link))),
                List.of(new Link(v.code(),url,null)), url, accountMenu, List.of(group,link)));
        model.addAttribute("page",page);
        var r = page.request();
        if (r.deadline() != null && ("REVISION_REQUIRED".equals(r.status())
                || "REJECTED".equals(r.status()))) {
            model.addAttribute("resubmitDeadline", java.time.format.DateTimeFormatter
                    .ofPattern("dd/MM/yyyy HH:mm").withZone(vn.edu.ptit.courseproject.shared.time.ServerTime.DISPLAY_ZONE)
                    .format(r.deadline().toInstant()));
        }
        model.addAttribute("base",url);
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
    public String save(@PathVariable("classId") String rawClassId, @PathVariable String operation,
            @RequestParam Map<String,String> fields, Model model, RedirectAttributes redirect) {
        service.requireStudent();
        long classId = StaffAccess.id(rawClassId);
        boolean submit = operation.equals("submit");
        var result = service.save(classId,submit,fields);
        if (result.error()!=null) {
            model.addAttribute("error",result.error());
            model.addAttribute("fields",fields);
            return show(rawClassId,model);
        }
        redirect.addFlashAttribute("notice",result.warning()
                ? "Đã gửi. Số sinh viên còn lại chưa thể chia nhóm theo sĩ số lớp."
                : submit ? "Đã gửi đăng ký." : "Đã lưu nháp.");
        return "redirect:/registration/classes/"+classId+"/registration-request";
    }
}
