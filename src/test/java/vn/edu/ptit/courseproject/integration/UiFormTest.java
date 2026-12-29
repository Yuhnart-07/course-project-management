package vn.edu.ptit.courseproject.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import vn.edu.ptit.courseproject.shared.exception.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

@SpringBootTest(properties="spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration")
@AutoConfigureMockMvc(print = org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint.NONE)
@ExtendWith(OutputCaptureExtension.class)
@Import(UiFormTest.Editor.class)
class UiFormTest {
    @Autowired MockMvc mvc;
    @Autowired Editor editor;

    @Test void editAndRevoke(CapturedOutput logs) throws Exception {
        var session = WebSecurityTest.session(1L);
        mvc.perform(get("/ui-edit").session(session)).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("_csrf")));
        for (boolean invalid : new boolean[]{false,true}) {
            var request = post("/ui-edit").session(session).param("version","1").param("amount","2");
            if (invalid) request.with(csrf().useInvalidToken());
            mvc.perform(request).andExpect(status().isForbidden());
        }
        mvc.perform(post("/ui-edit").session(session).with(csrf()).param("version","1").param("amount","2"))
                .andExpect(status().isNoContent());
        assertThat(editor.writes).isOne();
        var bad = mvc.perform(post("/ui-edit").session(session).with(csrf()).param("amount","bad")
                .param("version","1").param("title","Nội dung <mẫu>")).andExpect(status().isBadRequest())
                .andReturn().getResponse().getContentAsString();
        assertThat(bad).contains("Nội dung &lt;mẫu&gt;","href=\"#amount\"","Số lượng không hợp lệ");
        mvc.perform(post("/ui-edit").session(session).with(csrf()).param("version","0").param("amount","2"))
                .andExpect(status().isConflict());
        editor.allowed = false;
        var result = mvc.perform(post("/ui-edit").session(session).with(csrf()).param("amount","bad")
                .param("version","0").param("title","PRIVATE-MARKER")).andExpect(status().isForbidden())
                .andExpect(flash().attributeCount(0)).andReturn();
        assertThat(result.getResponse().getContentAsString()).doesNotContain("PRIVATE-MARKER");
        assertThat(String.valueOf(result.getModelAndView())).doesNotContain("PRIVATE-MARKER");
        assertThat(logs.getAll()).doesNotContain("PRIVATE-MARKER");
        assertThat(editor.writes).isOne();
    }

    @Controller
    static class Editor {
        boolean allowed = true;
        int writes;
        record Edit(String title, Integer amount, Integer version) {}

        @GetMapping("/ui-edit")
        String open(Model model) {
            model.addAttribute("errors",Map.of());
            return "ui-test/edit";
        }

        @PostMapping("/ui-edit")
        String update(@ModelAttribute Edit edit, BindingResult binding, Model model,
                      jakarta.servlet.http.HttpServletResponse response) {
            if (!allowed) throw new ContractException(ErrorCode.ACCESS_DENIED);
            if (binding.hasErrors()) {
                response.setStatus(400);
                model.addAttribute("title",edit.title());
                model.addAttribute("errors",Map.of("amount","Số lượng không hợp lệ"));
                return "ui-test/edit";
            }
            if (!Integer.valueOf(1).equals(edit.version())) throw new ContractException(ErrorCode.VERSION_CONFLICT);
            writes++;
            response.setStatus(204);
            return null;
        }
    }
}
