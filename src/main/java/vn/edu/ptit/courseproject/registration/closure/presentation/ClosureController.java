package vn.edu.ptit.courseproject.registration.closure.presentation;

import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.edu.ptit.courseproject.registration.closure.application.ClosureService;
import vn.edu.ptit.courseproject.registration.closure.infrastructure.ClosureStore;
import vn.edu.ptit.courseproject.registration.enrollment.infrastructure.RosterStore;
import vn.edu.ptit.courseproject.registration.review.application.StaffAccess;
import vn.edu.ptit.courseproject.registration.review.presentation.StaffPages;

@Controller
@RequestMapping("/registration/classes/{id}/closure")
public record ClosureController(StaffAccess access,ClosureStore store,RosterStore roster,ClosureService service) {
    @GetMapping
    public String list(@PathVariable("id") String rawId,Model model) {
        access.requireRole(false);
        long id=StaffAccess.id(rawId);
        var staff=access.check(id,false,false);
        StaffPages.shell(model,staff,"closure",false);
        model.addAttribute("cases",store.cases(id,false));
        var students=roster.roster(id).stream().filter(r -> r.groupId()==null && !r.absent()).toList();
        model.addAttribute("students",students);
        var ids=students.stream().map(RosterStore.Row::student).collect(java.util.stream.Collectors.toSet());
        Map<Long,String> names=new java.util.HashMap<>();
        if (!ids.isEmpty()) access.accounts().orElseThrow().getAccounts(ids).forEach(a -> names.put(a.userId(),a.fullName()));
        if (!ids.isEmpty()) {
            var codes = access.accounts().orElseThrow().getStudentCodes(ids);
            names.replaceAll((studentId, name) -> codes.containsKey(studentId) ? name + " · Mã sinh viên " + codes.get(studentId) : name);
        }
        model.addAttribute("names",names);
        model.addAttribute("active",staff.course().status().name().equals("ACTIVE"));
        return "registration/closure/list";
    }

    @PostMapping("/{action:student|project}")
    public String confirm(@PathVariable("id") String rawId,@PathVariable String action,
            @RequestParam Map<String,String> data,Model model,RedirectAttributes redirect) {
        access.requireRole(false);
        long id=StaffAccess.id(rawId);
        var error=service.confirm(id,action.equals("student"),data);
        if (error!=null) {
            model.addAttribute("error",error);
            model.addAttribute("input",data);
            return list(rawId,model);
        }
        redirect.addFlashAttribute("notice","Đã ghi nhận kết quả đối chiếu.");
        return "redirect:/registration/classes/"+id+"/closure";
    }
}
