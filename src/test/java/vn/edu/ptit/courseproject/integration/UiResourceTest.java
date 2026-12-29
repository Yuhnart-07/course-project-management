package vn.edu.ptit.courseproject.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.assertj.core.api.Assertions.assertThat;
@SpringBootTest(properties="spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration")
@AutoConfigureMockMvc
class UiResourceTest {
    @Autowired MockMvc mvc;
    @Test void publicAssets() throws Exception {
        for (String path : java.util.List.of("/css/app.css","/images/brand/logo.svg","/fonts/latin.woff2",
                "/fonts/vietnamese.woff2","/fonts/latin-ext.woff2","/icons/solid.woff2")) {
            var result=mvc.perform(get(path)).andExpect(status().isOk()).andReturn();
            assertThat(result.getResponse().getContentAsByteArray()).isNotEmpty();
            mvc.perform(head(path)).andExpect(status().isOk());
            mvc.perform(post(path)).andExpect(status().isForbidden());
        }
    }
    @Test void restricted() throws Exception {
        var session = WebSecurityTest.session(1L);
        mvc.perform(get("/js/shared/main.js").session(session)).andExpect(status().isOk());
        for (String path : java.util.List.of("/preview.html","/submissions/file","/temporary/file",
                "/test/examples/semesters","/test/login-preview",
                "/db/seed/manifest.json","/target/generated-resources/static/css/app.css","/.env"))
            mvc.perform(get(path).session(session)).andExpect(status().isNotFound());
        for (String path : java.util.List.of("/login","/error","/js/shared/main.js","/css/other.css",
                "/preview.html","/submissions/report","/temporary/file","/db/seed/manifest.json"))
            mvc.perform(get(path)).andExpect(status().isForbidden());
    }
}
