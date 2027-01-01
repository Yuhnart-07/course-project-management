package vn.edu.ptit.courseproject.assessment.milestone.presentation;

import java.time.Instant;
import java.util.TimeZone;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.OpportunityReview;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport;
import vn.edu.ptit.courseproject.support.containers.PostgresTestContainer;
import vn.edu.ptit.courseproject.support.security.TestSessions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.securityContext;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport.*;

@SpringBootTest(classes = vn.edu.ptit.courseproject.assessment.AssessmentTestContext.class,
        properties = {"DEMO_SEED=false", "courseproject.integration.registration-providers.enabled=false"})
@AutoConfigureMockMvc(print = org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint.NONE)
@ActiveProfiles({"test", "assessment-isolated"})
@Testcontainers
@Import(MilestoneTestSupport.class)
class MilestoneWebMvcTest {

    @Container
    static final PostgreSQLContainer POSTGRES = PostgresTestContainer.create();
    private static final TimeZone ORIGINAL_ZONE = TimeZone.getDefault();

    @BeforeAll
    static void useCanonicalZone() {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
    }

    @AfterAll
    static void restoreZone() {
        TimeZone.setDefault(ORIGINAL_ZONE);
    }

    @DynamicPropertySource
    static void db(DynamicPropertyRegistry props) {
        props.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        props.add("spring.datasource.username", POSTGRES::getUsername);
        props.add("spring.datasource.password", POSTGRES::getPassword);
        props.add("spring.datasource.hikari.connection-init-sql", () -> "SET TIME ZONE 'Asia/Ho_Chi_Minh'");
        props.add("spring.flyway.url", POSTGRES::getJdbcUrl);
        props.add("spring.flyway.user", POSTGRES::getUsername);
        props.add("spring.flyway.password", POSTGRES::getPassword);
    }

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired TestControl control;

    private String base;

    @BeforeEach
    void setUp() {
        resetAndSeed(jdbc);
        control.failAudit = false;
        control.now = FIXED_NOW;
        base = "/classes/" + CLASS_ID + "/milestones";
    }

    @Test
    void coordinatorCanCreateViewTrackExtendAndDelete_UC028_029_030_064_069() throws Exception {
        String empty = mvc.perform(as(get(base), COORD_ID))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(empty).contains("Chưa có mốc nộp nào");

        String form = mvc.perform(as(get(base + "/new"), COORD_ID))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(form).contains("name=\"_csrf\"");

        // Create XSS-safe PROGRESS milestone
        mvc.perform(as(post(base).with(csrf())
                        .param("name", "<Tiến độ 1>")
                        .param("type", "PROGRESS")
                        .param("opensAt", "2026-10-25T08:00")
                        .param("dueAt", "2026-11-10T18:00")
                        .param("allowLate", "true")
                        .param("closesAt", "2026-11-12T18:00"), COORD_ID))
                .andExpect(redirectedUrl(base));

        Long mid = jdbc.queryForObject("select id from milestones limit 1", Long.class);
        String listHtml = mvc.perform(as(get(base), COORD_ID))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(listHtml).contains("&lt;Tiến độ 1&gt;").doesNotContain("<Tiến độ 1>");

        // Detail (UC-030)
        String detailHtml = mvc.perform(as(get(base + "/" + mid), COORD_ID))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(detailHtml).contains("Nhóm A", "Chưa nộp");

        // Extend (UC-064)
        mvc.perform(as(get(base + "/" + mid + "/extend"), COORD_ID))
                .andExpect(status().isOk());
        mvc.perform(as(post(base + "/" + mid + "/extend").with(csrf())
                        .param("kind", "LATE_WINDOW")
                        .param("closesAfter", "2026-11-15T18:00")
                        .param("reason", "Mở rộng nhận bài trễ"), COORD_ID))
                .andExpect(redirectedUrl(base + "/" + mid));

        // Student view (UC-069)
        String studHtml = mvc.perform(as(get("/projects/" + PROJECT_A_ID + "/milestones"), SV1_ID))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(studHtml).contains("&lt;Tiến độ 1&gt;", "Đã gia hạn");
    }

    @Test
    void coordinatorCanReviewAndConfirmExistingScheduleWithoutExtending() throws Exception {
        jdbc.update("""
                insert into milestones(id,class_id,name,type,opens_at,due_at,closes_at,created_at,updated_at)
                overriding system value values (81, ?, 'Cuối kỳ', 'FINAL',
                    '2026-11-15T00:00:00Z', '2026-12-23T00:00:00Z', '2026-12-24T00:00:00Z', now(), now())
                """, CLASS_ID);
        jdbc.update("""
                insert into business_exceptions(id,class_id,project_id,exception_type,reason,recorded_by,recorded_at,
                    created_at,updated_at)
                values (50, ?, ?, 'LATE_ASSIGNMENT_SUBMISSION', 'Chờ đối chiếu', ?,
                        '2026-12-09T00:00:00Z', '2026-12-09T00:00:00Z', '2026-12-09T00:00:00Z')
                """, CLASS_ID, PROJECT_A_ID, COORD_ID);
        String detail = base + "/81";
        String action = base + "/projects/" + PROJECT_A_ID + "/verify-opportunity";
        String reviewPage = detail + "/projects/" + PROJECT_A_ID + "/verify-opportunity";
        String html = mvc.perform(as(get(detail), COORD_ID)).andReturn().getResponse().getContentAsString();
        assertThat(html).contains(reviewPage, "Xác minh lịch hiện hành");
        var page = mvc.perform(as(get(reviewPage), COORD_ID)).andExpect(status().isOk())
                .andExpect(model().attributeExists("review")).andReturn();
        var review = (OpportunityReview) page.getModelAndView().getModel().get("review");
        assertThat(review.canResolve()).isTrue();
        String extendHtml = mvc.perform(as(get(detail + "/extend").param("projectId", PROJECT_A_ID + ""), COORD_ID))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(extendHtml).contains("name=\"reviewRevision\"", review.revision());

        mvc.perform(as(post(action).param("returnMilestoneId", "81"), COORD_ID))
                .andExpect(status().isForbidden());
        mvc.perform(as(post(action).with(csrf()).param("returnMilestoneId", "bad"), OTHER_LECTURER_ID))
                .andExpect(status().isForbidden());
        mvc.perform(as(post(action).with(csrf()).param("returnMilestoneId", "81")
                .param("revision", review.revision()).param("reason", "  "), COORD_ID))
                .andExpect(status().isBadRequest());
        jdbc.update("update projects set version = version + 1 where id = ?", PROJECT_A_ID);
        mvc.perform(as(post(action).with(csrf()).param("returnMilestoneId", "81")
                .param("revision", review.revision()).param("reason", "Còn đủ thời gian"), COORD_ID))
                .andExpect(status().isBadRequest());
        var refreshed = mvc.perform(as(get(reviewPage), COORD_ID)).andExpect(status().isOk()).andReturn();
        var freshReview = (OpportunityReview) refreshed.getModelAndView().getModel().get("review");
        assertThat(freshReview.revision()).isNotEqualTo(review.revision());
        mvc.perform(as(post(action).with(csrf()).param("returnMilestoneId", "81")
                .param("revision", freshReview.revision()).param("reason", "Còn đủ thời gian"), COORD_ID))
                .andExpect(redirectedUrl(detail));
        assertThat(jdbc.queryForObject("select resolved_at is not null from business_exceptions where id=50",
                Boolean.class)).isTrue();
        assertThat(jdbc.queryForObject("select count(*) from milestone_extensions", Integer.class)).isZero();
    }

    @Test
    void checksAuthorizationBeforeBindingErrorsAndBlocksUnauthorizedActors_AT13_1_AT13_3() throws Exception {
        // Guest denied
        mvc.perform(get(base)).andExpect(status().isForbidden());

        // ADMIN, advisor, other lecturer, student, locked lecturer denied on UI08
        for (long userId : new long[]{ADMIN_ID, ADVISOR_ID, OTHER_LECTURER_ID, SV1_ID, LOCKED_LECTURER_ID}) {
            mvc.perform(as(get(base), userId)).andExpect(status().isForbidden());
            String resp = mvc.perform(as(post(base).with(csrf())
                            .param("name", "PRIVATE-MARKER")
                            .param("opensAt", "not-a-date"), userId))
                    .andExpect(status().isForbidden())
                    .andReturn().getResponse().getContentAsString();
            assertThat(resp).doesNotContain("PRIVATE-MARKER");
        }

        // Missing or invalid CSRF rejected
        mvc.perform(as(post(base), COORD_ID)).andExpect(status().isForbidden());
        mvc.perform(as(post(base).with(csrf().useInvalidToken()), COORD_ID)).andExpect(status().isForbidden());

        // Validation failure returns 400 and preserves allowed input
        String bad = mvc.perform(as(post(base).with(csrf())
                        .param("name", "Mốc lỗi")
                        .param("type", "PROGRESS")
                        .param("opensAt", "bad-date")
                        .param("dueAt", "2026-11-10T18:00"), COORD_ID))
                .andExpect(status().isBadRequest())
                .andReturn().getResponse().getContentAsString();
        assertThat(bad).contains("Mốc lỗi", "href=\"#opensAt\"");

        // Outside student denied on UC-069
        mvc.perform(as(get("/projects/" + PROJECT_A_ID + "/milestones"), SV2_ID))
                .andExpect(status().isForbidden());

        // Pre-binding 403 before 400 checks on non-numeric IDs
        mvc.perform(as(get("/classes/abc/milestones"), SV1_ID)).andExpect(status().isForbidden());
        mvc.perform(as(get("/classes/abc/milestones"), ADMIN_ID)).andExpect(status().isForbidden());
        mvc.perform(as(get("/classes/abc/milestones"), LOCKED_LECTURER_ID)).andExpect(status().isForbidden());
        mvc.perform(as(get(base + "/abc"), OTHER_LECTURER_ID)).andExpect(status().isForbidden());
        mvc.perform(as(get("/projects/abc/milestones"), ADMIN_ID)).andExpect(status().isForbidden());
        mvc.perform(as(get("/projects/abc/milestones"), COORD_ID)).andExpect(status().isForbidden());

        // Authorized coordinator sending non-numeric milestoneId gets 400
        mvc.perform(as(get(base + "/abc"), COORD_ID)).andExpect(status().isBadRequest());
    }

    private static MockHttpServletRequestBuilder as(MockHttpServletRequestBuilder req, Long userId) {
        return req.with(securityContext(TestSessions.forUser(userId)));
    }
}
