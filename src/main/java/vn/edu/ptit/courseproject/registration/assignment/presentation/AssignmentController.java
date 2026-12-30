package vn.edu.ptit.courseproject.registration.assignment.presentation;

import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.edu.ptit.courseproject.registration.review.application.StaffAccess;
import vn.edu.ptit.courseproject.registration.review.presentation.StaffPages;
import vn.edu.ptit.courseproject.registration.assignment.application.AssignmentService;

@Controller
@RequestMapping("/registration/classes/{id}/assignment")
public record AssignmentController(StaffAccess access,AssignmentService service) {
    @GetMapping({"","/capacity"})
    public String list(@PathVariable long id,Model model) {
        StaffPages.shell(model,access.check(id,false,false),"assignment",false);
        model.addAttribute("page",service.page(id));
        return "registration/assignment/list";
    }

    @PostMapping("/{action:assign|replace}")
    public String assign(@PathVariable long id,@PathVariable String action,@RequestParam Map<String,String> form,
            RedirectAttributes redirect) {
        String result=service.assign(id,action.equals("replace"),form);
        redirect.addFlashAttribute("notice",result==null?"Đã cập nhật phân công.":result);
        return "redirect:/registration/classes/"+id+"/assignment";
    }
}
