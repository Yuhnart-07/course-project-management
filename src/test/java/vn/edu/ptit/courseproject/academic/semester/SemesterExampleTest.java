package vn.edu.ptit.courseproject.academic.semester;

import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.*;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;

import vn.edu.ptit.courseproject.academic.semester.example.SemesterExampleConfig;
import vn.edu.ptit.courseproject.support.containers.PostgresTestContainer;
import vn.edu.ptit.courseproject.support.fixtures.SemesterFixture;
import vn.edu.ptit.courseproject.support.fixtures.UiEvidence;
import vn.edu.ptit.courseproject.support.security.TestSessions;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties="DEMO_SEED=false")
@AutoConfigureMockMvc(print=org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint.NONE)
@org.junit.jupiter.api.extension.ExtendWith(org.springframework.boot.test.system.OutputCaptureExtension.class)
@ActiveProfiles("test")
@Testcontainers
@Import(SemesterExampleConfig.class)
class SemesterExampleTest {
    private static final String PATH = "/test/examples/semesters";
    @Container static final PostgreSQLContainer POSTGRES = PostgresTestContainer.create();
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate db;
    @Autowired SemesterExampleConfig.ExampleAudit audit;
    SemesterFixture data;
    private static final java.util.TimeZone ORIGINAL_ZONE=java.util.TimeZone.getDefault();

    @BeforeAll static void useCanonicalZone() {
        java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
    }

    @AfterAll static void restoreZone() { java.util.TimeZone.setDefault(ORIGINAL_ZONE); }

    @DynamicPropertySource
    static void connection(DynamicPropertyRegistry properties) {
        properties.add("spring.datasource.url",POSTGRES::getJdbcUrl);
        properties.add("spring.datasource.username",POSTGRES::getUsername);
        properties.add("spring.datasource.password",POSTGRES::getPassword);
        properties.add("spring.datasource.hikari.connection-init-sql",()->"SET TIME ZONE 'Asia/Ho_Chi_Minh'");
        properties.add("spring.flyway.url",POSTGRES::getJdbcUrl);
        properties.add("spring.flyway.user",POSTGRES::getUsername);
        properties.add("spring.flyway.password",POSTGRES::getPassword);
    }

    @BeforeEach void setup() {
        data = SemesterFixture.reset(db);
        audit.fail = false;
    }

    @Test void listCreateEditAndPreserveReference() throws Exception {
        String empty=mvc.perform(as(get(PATH),data.admin())).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(empty).contains("Chưa có học kỳ");
        String form=mvc.perform(as(get(PATH+"/new"),data.admin())).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(form).contains("name=\"_csrf\"","Ngày bắt đầu");
        UiEvidence.write("semester-form",form);
        var code="M".repeat(30);
        var name="<Học kỳ>"+"ế".repeat(92);
        mvc.perform(as(form(PATH,code,name),data.admin())).andExpect(redirectedUrl(PATH));
        Long id=data.id(code);
        data.reference(id);
        String html=mvc.perform(as(get(PATH),data.admin())).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(html).contains("&lt;Học kỳ&gt;",code);
        UiEvidence.write("semester-list",html);
        mvc.perform(as(get(PATH+"/"+id+"/edit"),data.admin())).andExpect(status().isOk());
        Map<String,Object> original=db.queryForMap("select * from semesters where id=?",id);
        mvc.perform(as(form(PATH+"/"+id,code,"Tên mới"),data.admin())).andExpect(redirectedUrl(PATH));
        assertThat(data.id(code)).isEqualTo(id);
        assertThat(db.queryForMap("select * from semesters where id=?",id))
                .containsEntry("created_at",original.get("created_at")).containsEntry("name","Tên mới");
        assertThat(db.queryForObject("select semester_id from course_classes",Long.class)).isEqualTo(id);
        assertThatThrownBy(()->db.update("delete from semesters where id=?",id))
                .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
        assertThat(data.auditCount()).isEqualTo(2);
        assertThat(db.queryForList("select distinct actor_id from audit_logs",Long.class)).containsExactly(data.admin());
        assertThat(db.queryForObject("select details->'after'->>'name' from audit_logs where action='UPDATE'",String.class))
                .isEqualTo("Tên mới");
        assertThat(db.queryForObject("select details->'before'->>'name' from audit_logs where action='UPDATE'",String.class))
                .isEqualTo(name);
        assertThat(db.queryForObject("select count(*) from audit_logs where occurred_at=?::timestamptz",Integer.class,
                Instant.parse("2026-12-29T03:00:00Z").toString())).isEqualTo(2);
    }

    @Test void validatesRequiredLengthAndDates() throws Exception {
        String[][] invalid={{"","Name","2026-01-01","2026-01-02","code"},
                {"X","","2026-01-01","2026-01-02","name"},
                {"X","Name","","2026-01-02","startsOn"},
                {"X","Name","2026-01-01","","endsOn"},
                {"X".repeat(31),"Name","2026-01-01","2026-01-02","code"},
                {"X","ế".repeat(101),"2026-01-01","2026-01-02","name"},
                {"X","Name","bad","2026-01-02","startsOn"},
                {"X","Name","2026-01-02","2026-01-02","endsOn"},
                {"X","Name","2026-01-03","2026-01-02","endsOn"}};
        for (var values : invalid) {
            String html=mvc.perform(as(post(PATH).with(csrf()).param("code",values[0]).param("name",values[1])
                            .param("startsOn",values[2]).param("endsOn",values[3]),data.admin()))
                    .andExpect(status().isBadRequest()).andReturn().getResponse().getContentAsString();
            assertThat(html).contains("href=\"#"+values[4]+"\"");
            if(values[2].equals("bad")) UiEvidence.write("semester-error",html);
        }
        assertThat(data.count()).isZero();
        assertThat(data.auditCount()).isZero();
    }

    @Test void deniesBeforeRenderingAndChecksCsrf(org.springframework.boot.test.system.CapturedOutput logs) throws Exception {
        mvc.perform(get(PATH)).andExpect(status().isForbidden());
        for(Long actor : new Long[]{data.lecturer(),data.student(),data.locked(),data.temporary()}) {
            mvc.perform(as(get(PATH),actor)).andExpect(status().isForbidden());
            mvc.perform(as(form(PATH,"X","PRIVATE-MARKER").param("startsOn","bad"),actor))
                    .andExpect(status().isForbidden());
        }
        mvc.perform(as(post(PATH),data.admin())).andExpect(status().isForbidden());
        mvc.perform(as(post(PATH).with(csrf().useInvalidToken()),data.admin())).andExpect(status().isForbidden());
        mvc.perform(as(get(PATH+"/999999/edit"),data.admin())).andExpect(status().isNotFound());
        mvc.perform(as(get(PATH+"/new"),data.admin())).andExpect(status().isOk());
        db.update("update accounts set enabled=false where user_id=?",data.admin());
        var denied=mvc.perform(as(post(PATH).with(csrf()).param("name","PRIVATE-MARKER")
                        .param("startsOn","bad"),data.admin())).andExpect(status().isForbidden())
                .andExpect(flash().attributeCount(0)).andReturn();
        assertThat(denied.getResponse().getContentAsString()).doesNotContain("PRIVATE-MARKER");
        assertThat(denied.getModelAndView()).isNull();
        assertThat(logs.getAll()).doesNotContain("PRIVATE-MARKER");
        assertThat(data.count()).isZero();
        assertThat(data.auditCount()).isZero();
    }

    @Test void rejectsDuplicateOnCreateAndUpdateAndRollsBackAuditFailure() throws Exception {
        for (String code : new String[]{"ONE","TWO"})
            mvc.perform(as(form(PATH,code,"Kỳ "+code),data.admin())).andExpect(redirectedUrl(PATH));
        mvc.perform(as(form(PATH,"ONE","Trùng"),data.admin())).andExpect(status().isBadRequest());
        mvc.perform(as(form(PATH+"/"+data.id("TWO"),"ONE","Trùng"),data.admin())).andExpect(status().isBadRequest());
        assertThat(data.id("TWO")).isNotNull();
        audit.fail=true;
        mvc.perform(as(form(PATH,"THREE","Không lưu"),data.admin())).andExpect(status().isInternalServerError());
        assertThat(data.count()).isEqualTo(2);
        assertThat(data.auditCount()).isEqualTo(2);
    }

    @Test void concurrentDuplicateCommitsOnce() throws Exception {
        var pool=java.util.concurrent.Executors.newFixedThreadPool(2);
        var start=new java.util.concurrent.CountDownLatch(1);
        java.util.concurrent.Callable<Integer> submit=()->{
            start.await();
            return mvc.perform(as(form(PATH,"RACE","Học kỳ"),data.admin())).andReturn().getResponse().getStatus();
        };
        try {
            var first=pool.submit(submit);
            var second=pool.submit(submit);
            start.countDown();
            assertThat(java.util.List.of(first.get(15,java.util.concurrent.TimeUnit.SECONDS),
                    second.get(15,java.util.concurrent.TimeUnit.SECONDS))).containsExactlyInAnyOrder(302,400);
        } finally { pool.shutdownNow(); }
        assertThat(data.count()).isOne();
        assertThat(data.auditCount()).isOne();
    }

    private static MockHttpServletRequestBuilder as(MockHttpServletRequestBuilder request,Long actor) {
        return request.with(securityContext(TestSessions.forUser(actor)));
    }

    private static MockHttpServletRequestBuilder form(String path,String code,String name) {
        return post(path).with(csrf()).param("code",code).param("name",name)
                .param("startsOn","2026-01-01").param("endsOn","2026-01-02");
    }
}
