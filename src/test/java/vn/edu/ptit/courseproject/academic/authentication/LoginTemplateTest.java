package vn.edu.ptit.courseproject.academic.authentication;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.assertj.core.api.Assertions.assertThat;

import org.springframework.context.annotation.Import;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import vn.edu.ptit.courseproject.support.security.TestSessions;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.securityContext;

@SpringBootTest(properties="spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration")
@AutoConfigureMockMvc(print=org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint.NONE)
@Import(LoginTemplateTest.LoginPreview.class)
class LoginTemplateTest {
    @Autowired MockMvc mvc;
    private static final String PATH = "/test/login-preview";

    @Test
    void rendersTheFourStatesWithCsrfAndWithoutSensitiveValues() throws Exception {
        for (String state : new String[]{"normal","failed","expired","temporary"}) {
            String html = mvc.perform(get(PATH).param("state",state).with(securityContext(TestSessions.forUser(1L))))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            assertThat(html).containsOnlyOnce("<h1").contains("method=\"post\"","name=\"_csrf\"")
                    .doesNotContain("PRIVATE-PASSWORD","locked-account","sidebar","Quên mật khẩu","Đăng ký tài khoản");
            switch (state) {
                case "failed" -> assertThat(html).contains("Tên đăng nhập hoặc mật khẩu không đúng");
                case "expired" -> assertThat(html).contains("Phiên đã hết hạn");
                case "temporary" -> assertThat(html).contains("name=\"currentPassword\"","name=\"newPassword\"","name=\"confirmPassword\"");
                default -> assertThat(html).contains("name=\"username\"","name=\"password\"");
            }
            if (state.equals("normal")) assertThat(html).doesNotContain("Phiên đã hết hạn","Tên đăng nhập hoặc mật khẩu không đúng");
            if (state.equals("normal") || state.equals("expired"))
                vn.edu.ptit.courseproject.support.fixtures.UiEvidence.write("login-"+state, html);
        }
    }

    @Test
    void guestGetReachesRoutingWithoutDatabaseAndPostRequiresCsrf() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isNotFound());
        mvc.perform(post("/login")).andExpect(status().isForbidden());
    }

    @Test
    void missingSubmitDestinationDoesNotRenderAnActiveForm() throws Exception {
        String html=mvc.perform(get(PATH).param("state","display")
                        .with(securityContext(TestSessions.forUser(1L))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(html).contains("<h1>Đăng nhập</h1>").doesNotContain("<form","_csrf");
    }

    @Controller
    @org.springframework.boot.test.context.TestComponent
    static class LoginPreview {
        @GetMapping(PATH)
        String view(@RequestParam String state, Model model) {
            model.addAttribute("loginState",state);
            if (!state.equals("display")) model.addAttribute("submitPath",PATH);
            model.addAttribute("password","PRIVATE-PASSWORD");
            model.addAttribute("internalReason","locked-account");
            return "academic/authentication/login";
        }
    }
}
