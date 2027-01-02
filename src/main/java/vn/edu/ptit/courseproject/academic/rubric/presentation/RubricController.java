package vn.edu.ptit.courseproject.academic.rubric.presentation;

import jakarta.servlet.http.HttpServletResponse;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.NullMarked;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.edu.ptit.courseproject.academic.account.application.dto.FieldValidationException;
import vn.edu.ptit.courseproject.academic.account.presentation.AcademicAdminNavigation;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.contracts.dto.CriterionCode;
import vn.edu.ptit.courseproject.academic.rubric.application.RubricService;
import vn.edu.ptit.courseproject.academic.rubric.application.dto.ConfigureRubricCommand;
import vn.edu.ptit.courseproject.academic.rubric.application.dto.RubricView;
import vn.edu.ptit.courseproject.academic.rubric.presentation.form.RubricForm;
import vn.edu.ptit.courseproject.shared.web.PageShell;

@NullMarked
@Controller
@Conditional(AcademicDatabaseCondition.class)
@RequestMapping("/classes/{classId}/rubric")
public class RubricController {
    private final RubricService service;

    public RubricController(RubricService service) {
        this.service = service;
    }

    @GetMapping
    public String view(@PathVariable Long classId, Model model) {
        AccountRecord actor = service.requireActiveAccount();
        RubricView view = service.viewRubric(classId);
        RubricForm form = new RubricForm(
                view.weightOf(CriterionCode.PROGRESS),
                view.weightOf(CriterionCode.PRODUCT),
                view.weightOf(CriterionCode.REPORT));
        populate(model, actor, view, form, Map.of());
        return "academic/rubric/view";
    }

    @PostMapping
    public String configure(
            @PathVariable Long classId,
            @ModelAttribute RubricForm form,
            BindingResult binding,
            Model model,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes) {
        // Kiểm tra quyền ở máy chủ TRƯỚC khi trả lỗi nhập liệu/chuyển kiểu (AT13.4, AGENTS.md §4)
        AccountRecord actor = service.requireCoordinatorForEdit(classId);

        Map<String, String> errors = new LinkedHashMap<>();
        binding.getFieldErrors().forEach(err -> errors.put(err.getField(), "Trọng số phải là số hợp lệ."));
        if (errors.isEmpty()) {
            try {
                service.configureRubric(classId, new ConfigureRubricCommand(
                        form.progressWeight(), form.productWeight(), form.reportWeight()));
                redirectAttributes.addFlashAttribute("statusMessage", "Đã lưu bộ tiêu chí và trọng số đánh giá.");
                return "redirect:/classes/" + classId + "/rubric";
            } catch (FieldValidationException ex) {
                errors.putAll(ex.fieldErrors());
            }
        }
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        RubricView view = service.viewRubric(classId);
        populate(model, actor, view, form, errors);
        return "academic/rubric/view";
    }

    private void populate(
            Model model,
            AccountRecord actor,
            RubricView view,
            RubricForm form,
            Map<String, String> errors) {
        String currentPath = "/classes/" + view.courseClass().id() + "/rubric";
        model.addAttribute("shell", AcademicAdminNavigation.shellFor(
                actor,
                currentPath,
                List.of(
                        new PageShell.Link("Lớp " + view.courseClass().code(), null, null),
                        new PageShell.Link("Bộ tiêu chí đánh giá", null, null))).forClass(view.courseClass().id(),
                        actor.userType() != vn.edu.ptit.courseproject.academic.contracts.dto.UserType.LECTURER
                                || actor.userId().equals(view.courseClass().coordinatorId())));
        model.addAttribute("rubric", view);
        model.addAttribute("form", form);
        model.addAttribute("errors", errors);
        Map<String, String> summary = new LinkedHashMap<>();
        errors.forEach((key, value) -> summary.put("weights".equals(key) ? "" : key, value));
        model.addAttribute("summaryErrors", summary);
    }
}
