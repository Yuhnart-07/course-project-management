package vn.edu.ptit.courseproject.registration.topic.presentation;

import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import vn.edu.ptit.courseproject.registration.review.application.StaffAccess;
import vn.edu.ptit.courseproject.registration.review.presentation.StaffPages;
import vn.edu.ptit.courseproject.registration.topic.application.TopicService;
import vn.edu.ptit.courseproject.registration.topic.infrastructure.TopicStore;

@Controller
@RequestMapping("/registration/classes/{id}/topic")
public record TopicController(StaffAccess access, TopicStore store, TopicService service) {
    @GetMapping
    public String list(@PathVariable("id") String rawId,Model model) {
        access.requireRole(false);
        long id = StaffAccess.id(rawId);
        var staff = access.check(id,false,false);
        StaffPages.shell(model,staff,"topic",false);
        model.addAttribute("topics",store.list(id,false));
        model.addAttribute("closed",staff.course().status().name().equals("CLOSED"));
        return "registration/topic/list";
    }

    @PostMapping("/save")
    public String save(@PathVariable("id") String rawId,@RequestParam Map<String,String> form,Model model,RedirectAttributes redirect) {
        access.requireRole(false);
        long id = StaffAccess.id(rawId);
        var error=service.save(id,form);
        if (error==null) {
            redirect.addFlashAttribute("notice","Đã cập nhật đề tài.");
            return "redirect:/registration/classes/"+id+"/topic";
        }
        model.addAttribute("error",error);
        model.addAttribute("input",form);
        return list(rawId,model);
    }
}
