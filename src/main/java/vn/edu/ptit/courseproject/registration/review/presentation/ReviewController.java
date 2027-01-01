package vn.edu.ptit.courseproject.registration.review.presentation;

import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import vn.edu.ptit.courseproject.registration.review.application.*;
import vn.edu.ptit.courseproject.registration.review.infrastructure.ReviewStore;

@Controller
@RequestMapping("/registration/classes/{id}/review")
public record ReviewController(StaffAccess access,ReviewStore store,ReviewService service,vn.edu.ptit.courseproject.shared.time.ServerTime time) {
    @GetMapping("/queue")
    public String queue(@PathVariable("id") String rawId,Model model) {
        access.requireRole(false);
        long id=StaffAccess.id(rawId);
        var staff=access.check(id,false,false);
        StaffPages.shell(model,staff,"review/queue",false);
        model.addAttribute("entries",store.queue(id));
        model.addAttribute("history",store.history(id));
        var policy=access.classes().orElseThrow().getRegistrationPolicy(id);
        boolean overdue=policy.reviewDueAt()!=null && time.now().isAfter(policy.reviewDueAt());
        model.addAttribute("overdue",overdue);
        model.addAttribute("active",staff.course().status().name().equals("ACTIVE")
                && policy.actualOpenAt()!=null && policy.reviewDueAt()!=null);
        return "registration/review/list";
    }

    @PostMapping("/{action:decide|extend}")
    public String decide(@PathVariable("id") String rawId,@PathVariable String action,@RequestParam Map<String,String> form,Model model,RedirectAttributes redirect) {
        access.requireRole(false);
        long id=StaffAccess.id(rawId);
        String error=service.decide(id,form,action.equals("extend"));
        if (error==null) {
            redirect.addFlashAttribute("notice","Đã cập nhật xét duyệt.");
            return "redirect:/registration/classes/"+id+"/review/queue";
        }
        model.addAttribute("error",error);
        model.addAttribute("input",form);
        return queue(rawId,model);
    }
}
