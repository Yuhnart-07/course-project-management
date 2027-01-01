package vn.edu.ptit.courseproject.registration.assignment.presentation;

import java.util.Map;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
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
    public String list(@PathVariable("id") String rawId,Model model) {
        access.requireRole(false);
        long id=StaffAccess.id(rawId);
        var staff=access.check(id,false,false);
        model.addAttribute("active",staff.course().status().name().equals("ACTIVE"));
        StaffPages.shell(model,staff,"assignment",false);
        model.addAttribute("page",service.page(id));
        return "registration/assignment/list";
    }

    @PostMapping("/{action:assign|replace}")
    public String assign(@PathVariable("id") String rawId,@PathVariable String action,@RequestParam Map<String,String> form,
            Model model,RedirectAttributes redirect) {
        access.requireRole(false);
        long id=StaffAccess.id(rawId);
        var result=service.assign(id,action.equals("replace"),form);
        // The service has already committed the coordination request when no slots remain.
        if (result.capacityExceeded()) throw new ContractException(ErrorCode.CAPACITY_EXCEEDED);
        if (result.error()!=null) {
            model.addAttribute("error",result.error());
            model.addAttribute("input",form);
            return list(rawId,model);
        }
        redirect.addFlashAttribute("notice",result.notice()==null?"Đã cập nhật phân công.":result.notice());
        return "redirect:/registration/classes/"+id+"/assignment";
    }
}
