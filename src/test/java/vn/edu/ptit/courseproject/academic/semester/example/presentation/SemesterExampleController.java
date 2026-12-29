package vn.edu.ptit.courseproject.academic.semester.example.presentation;

import jakarta.servlet.http.HttpServletResponse;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import vn.edu.ptit.courseproject.academic.semester.example.application.SemesterExampleService;
import vn.edu.ptit.courseproject.academic.semester.example.application.SemesterExampleService.InvalidFields;
import vn.edu.ptit.courseproject.shared.web.PageShell;

@Controller
@org.springframework.boot.test.context.TestComponent
@RequestMapping(SemesterExampleController.PATH)
public class SemesterExampleController {
    public static final String PATH="/test/examples/semesters";
    private final SemesterExampleService service;

    public SemesterExampleController(SemesterExampleService service) { this.service=service; }

    @GetMapping
    String list(Model model) {
        common(model);
        model.addAttribute("semesters",service.list());
        return "examples/semester/list";
    }

    @GetMapping("/new")
    String add(Model model) {
        common(model);
        return form(model,null,new SemesterForm(null,null,null,null),Map.of());
    }

    @GetMapping("/{id}/edit")
    String edit(@PathVariable Long id,Model model) {
        common(model);
        var view=service.get(id);
        return form(model,id,new SemesterForm(view.code(),view.name(),view.startsOn(),view.endsOn()),Map.of());
    }

    @PostMapping
    String create(@ModelAttribute SemesterForm input,BindingResult binding,Model model,HttpServletResponse response) {
        return save(null,input,binding,model,response);
    }

    @PostMapping("/{id}")
    String update(@PathVariable Long id,@ModelAttribute SemesterForm input,BindingResult binding,
                  Model model,HttpServletResponse response) {
        return save(id,input,binding,model,response);
    }

    private String save(Long id,SemesterForm input,BindingResult binding,Model model,HttpServletResponse response) {
        common(model);
        if (id!=null) service.get(id);
        Map<String,String> errors=new LinkedHashMap<>();
        binding.getFieldErrors().forEach(error->errors.put(error.getField(),"Giá trị không hợp lệ."));
        if (errors.isEmpty()) {
            try {
                if (id==null) service.create(input.toInput());
                else service.update(id,input.toInput());
                return "redirect:"+PATH;
            } catch (InvalidFields invalid) {
                errors.putAll(invalid.errors());
            } catch (DataIntegrityViolationException failure) {
                if (!duplicateCode(failure)) throw failure;
                errors.put("code","Mã học kỳ đã tồn tại.");
            }
        }
        common(model);
        response.setStatus(400);
        return form(model,id,input,errors);
    }

    private static boolean duplicateCode(Throwable failure) {
        for (Throwable cause=failure;cause!=null;cause=cause.getCause()) {
            if (cause instanceof org.hibernate.exception.ConstraintViolationException constraint
                    && "uq_semesters_code".equals(constraint.getConstraintName())) return true;
        }
        return false;
    }

    private void common(Model model) {
        var link=new PageShell.Link("Học kỳ",PATH,"\uf073");
        model.addAttribute("shell",new PageShell(service.requireOffice(),"Giáo vụ",PATH,
                List.of(new PageShell.Group("Danh mục đào tạo",List.of(link))),
                List.of(),null,List.of(),List.of()));
        model.addAttribute("listPath",PATH);
    }

    private static String form(Model model,Long id,SemesterForm form,Map<String,String> errors) {
        model.addAttribute("heading",id==null?"Thêm học kỳ":"Sửa học kỳ");
        model.addAttribute("submitPath",id==null?PATH:PATH+"/"+id);
        model.addAttribute("form",form);
        model.addAttribute("errors",errors);
        return "examples/semester/form";
    }
}
