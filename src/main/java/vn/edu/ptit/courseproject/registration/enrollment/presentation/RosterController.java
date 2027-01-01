package vn.edu.ptit.courseproject.registration.enrollment.presentation;

import java.util.*;
import org.springframework.stereotype.Controller;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.util.MultiValueMap;
import vn.edu.ptit.courseproject.registration.review.application.StaffAccess;
import vn.edu.ptit.courseproject.registration.review.presentation.StaffPages;
import vn.edu.ptit.courseproject.registration.enrollment.application.RosterService;

@Controller
@RequestMapping("/registration/classes/{id}")
public record RosterController(StaffAccess access,RosterService service) {
    @GetMapping("/enrollment")
    public String roster(@PathVariable("id") String rawId,Model model) {
        access.requireRole(true);
        long id=StaffAccess.id(rawId);
        var staff=access.check(id,true,false);
        StaffPages.shell(model,staff,"enrollment",true);
        model.addAttribute("page",service.page(id));
        model.addAttribute("closed",staff.course().status().name().equals("CLOSED"));
        return "registration/enrollment/list";
    }

    @PostMapping({"/enrollment/update","/group/replace-leader"})
    public String save(@PathVariable("id") String rawId,@RequestParam MultiValueMap<String,String> data,
            jakarta.servlet.http.HttpServletRequest request,Model model,RedirectAttributes redirect) {
        access.requireRole(true);
        long id=StaffAccess.id(rawId);
        access.check(id,true,false);
        boolean replace=request.getRequestURI().endsWith("/replace-leader");
        var remove=data.getOrDefault("remove",List.of()).stream().map(StaffAccess::id).toList();
        String error=service.update(id,replace,data.toSingleValueMap(),remove);
        if (error==null) {
            redirect.addFlashAttribute("notice","Đã cập nhật danh sách lớp.");
            return "redirect:/registration/classes/"+id+"/enrollment";
        }
        model.addAttribute("error",error);
        model.addAttribute("input",data.toSingleValueMap());
        model.addAttribute("removed",remove);
        return roster(rawId,model);
    }
}
