package vn.edu.ptit.courseproject.assessment.grading.presentation;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.GradeEntryInput;
import vn.edu.ptit.courseproject.assessment.grading.support.GradingTestSupport;
import vn.edu.ptit.courseproject.support.security.TestSessions;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.securityContext;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport.*;

import org.springframework.context.annotation.Import;
import vn.edu.ptit.courseproject.assessment.grading.support.GradingTestDependencies;
import vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport;

@AutoConfigureMockMvc
@Import({MilestoneTestSupport.class, GradingTestDependencies.class})
class GradingWebMvcTest extends GradingTestSupport {

    @Autowired
    private MockMvc mvc;

    @BeforeEach
    void clearBeforeMvc() {
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
    }

    @Test
    void enforcesRoleMatrixAndProtectsDraftScoresFromNonSupervisors() throws Exception {
        // Start grading and save a secret draft score
        as(ADVISOR_ID);
        gradingService.beginGrading(PROJECT_A_ID, ASSIGNMENT_A_ID, projectVersion(PROJECT_A_ID), "mvc-start");
        gradingService.saveDraft(PROJECT_A_ID, ASSIGNMENT_A_ID, 0, List.of(
                new GradeEntryInput(SV1_ID, progressCriterionId, "9.75", "Bí mật nháp", false)));

        // Active supervisor can view UI09 with draft score
        mvc.perform(get("/projects/{pid}/grading", PROJECT_A_ID)
                        .with(securityContext(TestSessions.forUser(ADVISOR_ID))))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(content().string(containsString("9.75")))
                .andExpect(content().string(containsString("Bí mật nháp")));

        // ADMIN, coordinator (not supervisor), student, outsider, locked lecturer all get 403
        for (long forbiddenId : new long[]{ADMIN_ID, COORD_ID, OTHER_LECTURER_ID, SV1_ID, SV_OUTSIDE_ID, LOCKED_LECTURER_ID}) {
            mvc.perform(get("/projects/{pid}/grading", PROJECT_A_ID)
                            .with(securityContext(TestSessions.forUser(forbiddenId))))
                    .andExpect(status().isForbidden())
                    .andExpect(content().string(not(containsString("9.75"))))
                    .andExpect(content().string(not(containsString("Bí mật nháp"))));
        }

        // Unauthenticated gets 403
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
        mvc.perform(get("/projects/{pid}/grading", PROJECT_A_ID)
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous()))
                .andExpect(status().isForbidden());
    }

    @Test
    void enforcesCsrfAndChecksAuthorizationBeforeFormValidation() throws Exception {
        // Missing CSRF token -> 403
        mvc.perform(post("/projects/{pid}/grading/start", PROJECT_A_ID)
                        .with(securityContext(TestSessions.forUser(ADVISOR_ID)))
                        .param("assignmentId", String.valueOf(ASSIGNMENT_A_ID))
                        .param("expectedProjectVersion", String.valueOf(projectVersion(PROJECT_A_ID)))
                        .param("requestKey", "mvc-no-csrf"))
                .andExpect(status().isForbidden());

        // Unauthorized user sending malformed payload gets 403, NOT 400
        mvc.perform(post("/projects/{pid}/grading/draft", PROJECT_A_ID)
                        .with(securityContext(TestSessions.forUser(SV1_ID)))
                        .with(csrf())
                        .param("assignmentId", "not-a-number")
                        .param("expectedSheetVersion", "bad")
                        .param("score_1_1", "999"))
                .andExpect(status().isForbidden());

        mvc.perform(post("/projects/{pid}/grading/finalize", PROJECT_A_ID)
                        .with(securityContext(TestSessions.forUser(ADMIN_ID)))
                        .with(csrf())
                        .param("unknown", "xss"))
                .andExpect(status().isForbidden());
    }

    @Test
    void supportsStartDraftValidationPreserveEscapingReturnReasonAndFinalize() throws Exception {
        // Start via MVC POST -> 303 redirect
        mvc.perform(post("/projects/{pid}/grading/start", PROJECT_A_ID)
                        .with(securityContext(TestSessions.forUser(ADVISOR_ID)))
                        .with(csrf())
                        .param("assignmentId", String.valueOf(ASSIGNMENT_A_ID))
                        .param("expectedProjectVersion", String.valueOf(projectVersion(PROJECT_A_ID)))
                        .param("requestKey", "mvc-start-ok"))
                .andExpect(status().isSeeOther())
                .andExpect(redirectedUrlPattern("/projects/" + PROJECT_A_ID + "/grading?started=1"));

        // Invalid score preserves entered values and shows error summary (400)
        mvc.perform(post("/projects/{pid}/grading/draft", PROJECT_A_ID)
                        .with(securityContext(TestSessions.forUser(ADVISOR_ID)))
                        .with(csrf())
                        .param("assignmentId", String.valueOf(ASSIGNMENT_A_ID))
                        .param("expectedSheetVersion", "0")
                        .param("score_" + SV1_ID + "_" + progressCriterionId, "8.125")
                        .param("comment_" + SV1_ID + "_" + progressCriterionId, "<script>alert(1)</script>"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("8.125")))
                .andExpect(content().string(containsString("&lt;script&gt;alert(1)&lt;/script&gt;")))
                .andExpect(content().string(not(containsString("<script>alert(1)</script>"))));

        // Save valid full draft with XSS comment escaped
        mvc.perform(post("/projects/{pid}/grading/draft", PROJECT_A_ID)
                        .with(securityContext(TestSessions.forUser(ADVISOR_ID)))
                        .with(csrf())
                        .param("assignmentId", String.valueOf(ASSIGNMENT_A_ID))
                        .param("expectedSheetVersion", "0")
                        .param("score_" + SV1_ID + "_" + progressCriterionId, "8")
                        .param("comment_" + SV1_ID + "_" + progressCriterionId, "<script>xss()</script>")
                        .param("score_" + SV1_ID + "_" + productCriterionId, "9")
                        .param("score_" + SV1_ID + "_" + reportCriterionId, "7")
                        .param("score_" + SV2_ID + "_" + progressCriterionId, "8")
                        .param("score_" + SV2_ID + "_" + productCriterionId, "8.01")
                        .param("score_" + SV2_ID + "_" + reportCriterionId, "8"))
                .andExpect(status().isSeeOther())
                .andExpect(redirectedUrlPattern("/projects/" + PROJECT_A_ID + "/grading?saved=1"));

        // Verify XSS comment escaped & computed totals rendered on GET
        mvc.perform(get("/projects/{pid}/grading", PROJECT_A_ID)
                        .with(securityContext(TestSessions.forUser(ADVISOR_ID))))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("&lt;script&gt;xss()&lt;/script&gt;")))
                .andExpect(content().string(not(containsString("<script>xss()</script>"))))
                .andExpect(content().string(containsString("8.20")))
                .andExpect(content().string(containsString("8.01")));

        // Verify 2-way tab link on UI07 (/submissions) for supervisor only
        mvc.perform(get("/projects/{pid}/submissions", PROJECT_A_ID)
                        .with(securityContext(TestSessions.forUser(ADVISOR_ID))))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/projects/" + PROJECT_A_ID + "/grading")));
        mvc.perform(get("/projects/{pid}/submissions", PROJECT_A_ID)
                        .with(securityContext(TestSessions.forUser(SV1_ID))))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("/projects/" + PROJECT_A_ID + "/grading"))));

        // Finalize via MVC POST
        mvc.perform(post("/projects/{pid}/grading/finalize", PROJECT_A_ID)
                        .with(securityContext(TestSessions.forUser(ADVISOR_ID)))
                        .with(csrf())
                        .param("assignmentId", String.valueOf(ASSIGNMENT_A_ID))
                        .param("expectedProjectVersion", String.valueOf(projectVersion(PROJECT_A_ID)))
                        .param("expectedSheetVersion", "1")
                        .param("requestKey", "mvc-fin-1"))
                .andExpect(status().isSeeOther())
                .andExpect(redirectedUrlPattern("/projects/" + PROJECT_A_ID + "/grading?finalized=1"));

        long sheetId = jdbc.queryForObject("select id from grade_sheets where project_id = ?", Long.class, PROJECT_A_ID);
        long fin1Id = jdbc.queryForObject("select current_finalization_id from grade_sheets where id = ?", Long.class, sheetId);
        simulateReturn(fin1Id, sheetId, PROJECT_A_ID, "<img src=x onerror=alert(1)> Xem lại điểm", control.now.plusSeconds(10));

        // Return reason displayed & HTML-escaped on GET
        mvc.perform(get("/projects/{pid}/grading", PROJECT_A_ID)
                        .with(securityContext(TestSessions.forUser(ADVISOR_ID))))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("&lt;img src=x onerror=alert(1)&gt; Xem lại điểm")))
                .andExpect(content().string(not(containsString("<img src=x onerror=alert(1)>"))));
    }

    @Test
    void suppressesForgedStartedBannerAndMarksClearedHandoverCellInvalid() throws Exception {
        // H4: ?started=1 on a project with no grade sheet must NOT show success banner
        mvc.perform(get("/projects/{pid}/grading", PROJECT_A_ID)
                        .param("started", "1")
                        .with(securityContext(TestSessions.forUser(ADVISOR_ID))))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Đã bắt đầu chấm điểm"))));

        // H3: Clearing an existing cell when review_required = true returns 400 with field error & aria-invalid="true"
        as(ADVISOR_ID);
        var started = gradingService.beginGrading(PROJECT_A_ID, ASSIGNMENT_A_ID, projectVersion(PROJECT_A_ID), "h3-start");
        var draft = gradingService.saveDraft(PROJECT_A_ID, ASSIGNMENT_A_ID, 0, List.of(
                new GradeEntryInput(SV1_ID, progressCriterionId, "8.00", null, false)));
        long a2 = replaceAssignment(PROJECT_A_ID, ASSIGNMENT_A_ID, OTHER_LECTURER_ID, 520L, control.now.plusSeconds(10));
        as(COORD_ID);
        var ctx2 = gradingAssignmentCommand.transferGradingResponsibility(
                PROJECT_A_ID, ASSIGNMENT_A_ID, a2, draft.newVersion(), "Bàn giao H3");

        mvc.perform(post("/projects/{pid}/grading/draft", PROJECT_A_ID)
                        .with(securityContext(TestSessions.forUser(OTHER_LECTURER_ID)))
                        .with(csrf())
                        .param("assignmentId", String.valueOf(a2))
                        .param("expectedSheetVersion", String.valueOf(ctx2.version()))
                        .param("score_" + SV1_ID + "_" + progressCriterionId, ""))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Không được xóa trắng điểm đã nhập")))
                .andExpect(content().string(containsString("aria-invalid=\"true\"")));
    }
}
