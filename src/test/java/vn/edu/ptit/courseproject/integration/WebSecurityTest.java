package vn.edu.ptit.courseproject.integration;

import java.util.Set;
import java.util.HashSet;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.*;
import org.springframework.validation.BindingResult;

import vn.edu.ptit.courseproject.shared.security.CurrentUser;
import vn.edu.ptit.courseproject.shared.exception.*;
import vn.edu.ptit.courseproject.shared.web.ContractError;
import vn.edu.ptit.courseproject.support.security.TestSessions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration")
@AutoConfigureMockMvc(printOnlyOnFailure = false, print = org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint.NONE)
@ExtendWith(OutputCaptureExtension.class)
@Import({WebSecurityTest.Probe.class, WebSecurityTest.ScopeService.class})
class WebSecurityTest {
    @Autowired MockMvc mvc;
    @Autowired ApplicationContext context;
    @Autowired ScopeService probe;
    @Autowired PasswordEncoder encoder;

    final MockHttpSession member = session(1L);

    static MockHttpSession session(Long id) {
        var session = new MockHttpSession();
        session.setAttribute("SPRING_SECURITY_CONTEXT", TestSessions.forUser(id));
        return session;
    }

    @BeforeEach
    void reset() {
        probe.grants.clear();
        probe.grants.addAll(Set.of("1/group","2/class","2/supervisor"));
        probe.writes = 0;
    }

    @Test
    void noGeneratedAccount() {
        assertThat(context.getBeansOfType(UserDetailsService.class)).isEmpty();
        assertThat(encoder.matches("example123", encoder.encode("example123"))).isTrue();
        assertThat(context.getEnvironment().getProperty("server.servlet.session.timeout")).isEqualTo("30m");
    }

    @Test
    void rejectsForeignPrincipalBeforeDispatch() throws Exception {
        mvc.perform(get("/private").with(user("1"))).andExpect(status().isForbidden());
        mvc.perform(get("/probe/group").with(anonymous())).andExpect(status().isForbidden());
        mvc.perform(get("/probe/group").session(session(null))).andExpect(status().isForbidden());
        mvc.perform(get("/error").session(member)).andExpect(status().isForbidden());
        mvc.perform(get("/login")).andExpect(status().isNotFound()); // no datasource in this context
        mvc.perform(post("/login")).andExpect(status().isForbidden());
    }

    @Test
    void noWriteWithMissingOrInvalidTokenWrongScopeOrGuest() throws Exception {
        mvc.perform(post("/probe/group").with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post("/probe/group").session(member)).andExpect(status().isForbidden())
                .andExpect(content().string(containsString("Truy cập bị từ chối")));
        mvc.perform(post("/probe/group").session(member).with(csrf().useInvalidToken()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/probe/class").session(member).with(csrf()).param("userId","2")
                .header("X-Role","LECTURER")).andExpect(status().isForbidden());
        mvc.perform(post("/probe/group").session(session(2L)).with(csrf())).andExpect(status().isForbidden());
        assertThat(probe.writes).isZero();
    }

    @Test
    void serverIdentityWinsAndIndependentScopesExpire() throws Exception {
        var lecturer = session(2L);
        mvc.perform(get("/probe/supervisor").session(lecturer)).andExpect(status().isOk());
        probe.grants.remove("2/supervisor");
        mvc.perform(get("/probe/supervisor").session(lecturer)).andExpect(status().isForbidden());
        mvc.perform(get("/probe/class").session(lecturer)).andExpect(content().string("2"));
        mvc.perform(post("/probe/group").session(member).with(csrf().asHeader())
                .param("userId","2").param("role","ADMIN").header("X-User-Id","2"))
                .andExpect(content().string("1"));
        assertThat(probe.writes).isOne();
    }

    @Test
    void bindingFailureCannotRedisplayRevokedData(CapturedOutput logs) throws Exception {
        mvc.perform(post("/probe/group").session(member).with(csrf()).param("version","bad"))
                .andExpect(status().isBadRequest());
        probe.grants.clear();
        mvc.perform(post("/probe/group").session(member).with(csrf()).param("version","bad")
                .param("title","PRIVATE-MARKER").param("version","0")).andExpect(status().isForbidden())
                .andExpect(flash().attributeCount(0))
                .andExpect(content().string(not(containsString("PRIVATE-MARKER"))));
        assertThat(logs.getAll()).doesNotContain("PRIVATE-MARKER");
        assertThat(probe.writes).isZero();
    }

    @Test
    void revokedBeforeRedisplayWinsOverValidationAndStaleVersion() throws Exception {
        mvc.perform(get("/probe/group").session(member)).andExpect(status().isOk());
        probe.grants.clear();
        mvc.perform(post("/probe/group").session(member).with(csrf())
                .param("title","PRIVATE-MARKER").param("version","0"))
                .andExpect(status().isForbidden()).andExpect(flash().attributeCount(0))
                .andExpect(content().string(not(containsString("PRIVATE-MARKER"))));
        assertThat(probe.writes).isZero();
    }

    @ParameterizedTest
    @EnumSource(ErrorCode.class)
    void safeContractResponses(ErrorCode code) throws Exception {
        int expected = Map.of(ErrorCode.ACCESS_DENIED,403, ErrorCode.RESOURCE_NOT_FOUND,404,
                ErrorCode.FILE_STORAGE_FAILED,500, ErrorCode.VALIDATION_FAILED,400).getOrDefault(code,409);
        mvc.perform(get("/failure/" + code).session(member).flashAttr("old","PRIVATE-MARKER"))
                .andExpect(status().is(expected))
                .andExpect(content().string(containsString(ContractError.from(new ContractException(code)).message())))
                .andExpect(content().string(not(containsString("PRIVATE-MARKER"))));
    }

    @Test
    void technicalErrorsAndMissingResourcesDoNotReflectDetails(CapturedOutput output) throws Exception {
        mvc.perform(get("/failure/crash").session(member)).andExpect(status().isInternalServerError())
                .andExpect(content().string(not(containsString("PRIVATE-MARKER"))));
        mvc.perform(get("/submissions/PRIVATE-MARKER").session(member)).andExpect(status().isNotFound())
                .andExpect(content().string(not(containsString("PRIVATE-MARKER"))));
        assertThat(output.getAll()).doesNotContain("PRIVATE-MARKER");
        assertThat(probe.writes).isZero();
    }

    static class ScopeService {
        final Set<String> grants = new HashSet<>();
        int writes;
        private final CurrentUser user;

        ScopeService(CurrentUser user) { this.user = user; }

        String authorize(String scope) {
            long id = user.requireUserId();
            if (!grants.contains(id + "/" + scope)) throw new ContractException(ErrorCode.ACCESS_DENIED);
            return Long.toString(id);
        }

        String save(String scope, Integer version) {
            String actor = authorize(scope);
            if (Integer.valueOf(0).equals(version)) throw new ContractException(ErrorCode.VERSION_CONFLICT);
            writes++;
            return actor;
        }
    }

    @RestController
    static class Probe {
        private final ScopeService service;

        Probe(ScopeService service) { this.service = service; }

        @GetMapping("/probe/{scope}")
        String read(@PathVariable String scope) {
            return service.authorize(scope);
        }

        record Form(String title, Integer version) {}

        @PostMapping("/probe/{scope}")
        String write(@PathVariable String scope, @ModelAttribute Form form, BindingResult binding) {
            service.authorize(scope);
            if (binding.hasErrors() || "PRIVATE-MARKER".equals(form.title())) {
                throw new ContractException(ErrorCode.VALIDATION_FAILED);
            }
            return service.save(scope, form.version());
        }

        @GetMapping("/failure/{code}")
        void fail(@PathVariable String code) {
            if ("crash".equals(code)) throw new IllegalStateException("PRIVATE-MARKER");
            throw new ContractException(ErrorCode.valueOf(code));
        }
    }
}
