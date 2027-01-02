package vn.edu.ptit.courseproject.assessment.publication.presentation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport;
import vn.edu.ptit.courseproject.assessment.publication.support.PublicationTestDependencies;
import vn.edu.ptit.courseproject.assessment.publication.support.PublicationTestSupport;
import vn.edu.ptit.courseproject.support.security.TestSessions;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.securityContext;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport.*;

@AutoConfigureMockMvc
@Import({MilestoneTestSupport.class, PublicationTestDependencies.class})
class PublicationWebMvcTest extends PublicationTestSupport {

    @Autowired
    private MockMvc mvc;

    @Test
    void rendersWarningsAndMemberCountAfterReturnAndRefinalization() throws Exception {
        as(ADMIN_ID);
        publicationService.returnGradeSheet(PROJECT_A_ID, finalizationA1Id, projectAVersion, sheetAVersion,
                "Kiểm tra điểm", "detail-return");
        as(ADVISOR_ID);
        gradingService.finalizeGradeSheet(PROJECT_A_ID, ASSIGNMENT_A_ID, projectVersion(PROJECT_A_ID),
                sheetVersion(PROJECT_A_ID), "detail-refinalize");
        as(ADMIN_ID);
        mvc.perform(get("/projects/{pid}/publication", PROJECT_A_ID)
                        .with(securityContext(TestSessions.forUser(ADMIN_ID))))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Lịch sử bàn giao chấm hoặc trả lại bảng điểm")))
                .andExpect(content().string(containsString("Lần chốt #2 đang có hiệu lực và chưa bị trả lại.")))
                .andExpect(content().string(containsString("Công bố toàn bộ 2 sinh viên thuộc lần chốt #2")));
    }

    @BeforeEach
    void clearBeforeMvc() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void enforcesAdminOnlyRoleMatrixCsrfAndAuthBeforeValidationAt12_1() throws Exception {
        // Non-ADMIN roles rejected on queue and detail
        for (long forbidden : new long[]{COORD_ID, ADVISOR_ID, OTHER_LECTURER_ID, SV1_ID, SV_OUTSIDE_ID, LOCKED_LECTURER_ID}) {
            mvc.perform(get("/publications").with(securityContext(TestSessions.forUser(forbidden))))
                    .andExpect(status().isForbidden());
            mvc.perform(get("/projects/{pid}/publication", PROJECT_A_ID).with(securityContext(TestSessions.forUser(forbidden))))
                    .andExpect(status().isForbidden());
            // 403 before 400 even with invalid payload
            mvc.perform(post("/projects/{pid}/publication/return", PROJECT_A_ID)
                            .with(securityContext(TestSessions.forUser(forbidden)))
                            .with(csrf())
                            .param("finalizationId", "bad")
                            .param("reason", ""))
                    .andExpect(status().isForbidden());
            mvc.perform(post("/projects/{pid}/publication/publish", PROJECT_A_ID)
                            .with(securityContext(TestSessions.forUser(forbidden)))
                            .with(csrf())
                            .param("studentId", "999"))
                    .andExpect(status().isForbidden());
        }

        // Anonymous rejected
        mvc.perform(get("/publications").with(anonymous())).andExpect(status().isForbidden());

        // Missing CSRF rejected
        mvc.perform(post("/projects/{pid}/publication/publish", PROJECT_A_ID)
                        .with(securityContext(TestSessions.forUser(ADMIN_ID)))
                        .param("finalizationId", String.valueOf(finalizationA1Id))
                        .param("expectedAssignmentId", String.valueOf(ASSIGNMENT_A_ID))
                        .param("expectedProjectVersion", String.valueOf(projectAVersion))
                        .param("expectedSheetVersion", String.valueOf(sheetAVersion))
                        .param("requestKey", "no-csrf"))
                .andExpect(status().isForbidden());
    }

    @Test
    void hidesNeverFinalizedDraftAndRejectsPartialStudentPublishAt12_2And12_6() throws Exception {
        // Queue lists Group A, hides never-finalized Group C and secret draft text
        mvc.perform(get("/publications").with(securityContext(TestSessions.forUser(ADMIN_ID))))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(content().string(containsString("Kiểm tra và công bố điểm")))
                .andExpect(content().string(not(containsString("Diem nhap bi mat"))))
                .andExpect(content().string(not(containsString("4.25"))));

        // Group C detail -> 409 and NO draft score leaked
        mvc.perform(get("/projects/{pid}/publication", PROJECT_C_ID)
                        .with(securityContext(TestSessions.forUser(ADMIN_ID))))
                .andExpect(status().isConflict())
                .andExpect(content().string(not(containsString("Diem nhap bi mat"))))
                .andExpect(content().string(not(containsString("4.25"))));

        // AT12.6: sending extra studentId param on /publish -> 400
        mvc.perform(post("/projects/{pid}/publication/publish", PROJECT_A_ID)
                        .with(securityContext(TestSessions.forUser(ADMIN_ID)))
                        .with(csrf())
                        .param("finalizationId", String.valueOf(finalizationA1Id))
                        .param("expectedAssignmentId", String.valueOf(ASSIGNMENT_A_ID))
                        .param("expectedProjectVersion", String.valueOf(projectAVersion))
                        .param("expectedSheetVersion", String.valueOf(sheetAVersion))
                        .param("requestKey", "partial-attempt")
                        .param("studentId", String.valueOf(SV1_ID)))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("chỉ cho phép công bố toàn bộ bảng điểm đồ án")));
    }

    @Test
    void validatesReturnFormEscapesXssAndHandlesReturnThenPublishPrg() throws Exception {
        // Invalid blank reason -> 400 with field error
        mvc.perform(post("/projects/{pid}/publication/return", PROJECT_A_ID)
                        .with(securityContext(TestSessions.forUser(ADMIN_ID)))
                        .with(csrf())
                        .param("finalizationId", String.valueOf(finalizationA1Id))
                        .param("expectedProjectVersion", String.valueOf(projectAVersion))
                        .param("expectedSheetVersion", String.valueOf(sheetAVersion))
                        .param("requestKey", "mvc-ret-bad")
                        .param("reason", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("aria-invalid=\"true\"")))
                .andExpect(content().string(containsString("Vui lòng nhập lý do trả lại")));

        // XSS string exceeding limit is preserved safely escaped
        String xssLong = "<script>alert(1)</script>" + "a".repeat(2000);
        mvc.perform(post("/projects/{pid}/publication/return", PROJECT_A_ID)
                        .with(securityContext(TestSessions.forUser(ADMIN_ID)))
                        .with(csrf())
                        .param("finalizationId", String.valueOf(finalizationA1Id))
                        .param("expectedProjectVersion", String.valueOf(projectAVersion))
                        .param("expectedSheetVersion", String.valueOf(sheetAVersion))
                        .param("requestKey", "mvc-ret-xss")
                        .param("reason", xssLong))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(not(containsString("<script>alert(1)</script>"))))
                .andExpect(content().string(containsString("&lt;script&gt;alert(1)&lt;/script&gt;")));

        // Valid publish via MVC -> 303 PRG redirect & detail shows immutable published state
        mvc.perform(post("/projects/{pid}/publication/publish", PROJECT_A_ID)
                        .with(securityContext(TestSessions.forUser(ADMIN_ID)))
                        .with(csrf())
                        .param("finalizationId", String.valueOf(finalizationA1Id))
                        .param("expectedAssignmentId", String.valueOf(ASSIGNMENT_A_ID))
                        .param("expectedProjectVersion", String.valueOf(projectAVersion))
                        .param("expectedSheetVersion", String.valueOf(sheetAVersion))
                        .param("requestKey", "mvc-pub-ok"))
                .andExpect(status().isSeeOther())
                .andExpect(redirectedUrlPattern("/projects/" + PROJECT_A_ID + "/publication?published=1"));

        mvc.perform(get("/projects/{pid}/publication?published=1", PROJECT_A_ID)
                        .with(securityContext(TestSessions.forUser(ADMIN_ID))))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Đã công bố toàn bộ bảng điểm đồ án")))
                .andExpect(content().string(containsString("8.20")))
                .andExpect(content().string(containsString("8.01")));
    }

    @Test
    void checksAdminBeforeQueueTypeConversionAndRendersFontAwesomeAndHidesEmptyPagination_TP1() throws Exception {
        // K_P1: non-ADMIN sending malformed page/size/classId gets 403, NOT 400
        for (long forbidden : new long[]{SV1_ID, ADVISOR_ID, COORD_ID}) {
            mvc.perform(get("/publications")
                            .with(securityContext(TestSessions.forUser(forbidden)))
                            .param("page", "abc")
                            .param("size", "xyz")
                            .param("classId", "abc"))
                    .andExpect(status().isForbidden());
        }

        // ADMIN sending malformed page gets 400
        mvc.perform(get("/publications")
                        .with(securityContext(TestSessions.forUser(ADMIN_ID)))
                        .param("page", "abc"))
                .andExpect(status().isBadRequest());

        // K_P3: empty tab uses Font Awesome codepoints (no 📋 emoji) and hides pagination
        mvc.perform(get("/publications")
                        .with(securityContext(TestSessions.forUser(ADMIN_ID)))
                        .param("tab", "published"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("📋"))))
                .andExpect(content().string(containsString("\uf328")))
                .andExpect(content().string(containsString("\uf00c")))
                .andExpect(content().string(containsString("\uf0e2")))
                .andExpect(content().string(not(containsString("aria-label=\"Phân trang\""))));
    }

    @Test
    void separatesStructuralReturnErrorsFromReasonErrorAndRotatesRequestKey_TP2() throws Exception {
        // K_P4: unexpected param studentId on /return with valid reason -> 400 banner, reason NOT aria-invalid
        mvc.perform(post("/projects/{pid}/publication/return", PROJECT_A_ID)
                        .with(securityContext(TestSessions.forUser(ADMIN_ID)))
                        .with(csrf())
                        .param("finalizationId", String.valueOf(finalizationA1Id))
                        .param("expectedProjectVersion", String.valueOf(projectAVersion))
                        .param("expectedSheetVersion", String.valueOf(sheetAVersion))
                        .param("requestKey", "mvc-ret-struct")
                        .param("reason", "Lý do hợp lệ")
                        .param("studentId", String.valueOf(SV1_ID)))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Vui lòng kiểm tra lại dữ liệu đã nhập.")))
                .andExpect(content().string(containsString("aria-invalid=\"false\"")));

        // Blank reason -> 400, aria-invalid="true", and old requestKey is replaced with a fresh UUID
        String oldKey = "mvc-ret-old-key";
        mvc.perform(post("/projects/{pid}/publication/return", PROJECT_A_ID)
                        .with(securityContext(TestSessions.forUser(ADMIN_ID)))
                        .with(csrf())
                        .param("finalizationId", String.valueOf(finalizationA1Id))
                        .param("expectedProjectVersion", String.valueOf(projectAVersion))
                        .param("expectedSheetVersion", String.valueOf(sheetAVersion))
                        .param("requestKey", oldKey)
                        .param("reason", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("aria-invalid=\"true\"")))
                .andExpect(content().string(not(containsString("value=\"" + oldKey + "\""))));
    }

    @Test
    void returns409OnVersionConflictAnd403CleanWhenAdminIsLocked_TP3() throws Exception {
        // Stale expectedSheetVersion -> 409 conflict banner
        mvc.perform(post("/projects/{pid}/publication/publish", PROJECT_A_ID)
                        .with(securityContext(TestSessions.forUser(ADMIN_ID)))
                        .with(csrf())
                        .param("finalizationId", String.valueOf(finalizationA1Id))
                        .param("expectedAssignmentId", String.valueOf(ASSIGNMENT_A_ID))
                        .param("expectedProjectVersion", String.valueOf(projectAVersion))
                        .param("expectedSheetVersion", "99")
                        .param("requestKey", "mvc-pub-conflict"))
                .andExpect(status().isConflict())
                .andExpect(content().string(containsString("Dữ liệu đã thay đổi")));

        mvc.perform(post("/projects/{pid}/publication/return", PROJECT_A_ID)
                        .with(securityContext(TestSessions.forUser(ADMIN_ID)))
                        .with(csrf())
                        .param("finalizationId", String.valueOf(finalizationA1Id))
                        .param("expectedProjectVersion", String.valueOf(projectAVersion))
                        .param("expectedSheetVersion", "99")
                        .param("requestKey", "mvc-ret-conflict")
                        .param("reason", "Lý do hợp lệ"))
                .andExpect(status().isConflict())
                .andExpect(content().string(containsString("Dữ liệu đã thay đổi")));

        // Locked ADMIN account -> 403 clean without leaking scores
        jdbc.update("update accounts set enabled = false where user_id = ?", ADMIN_ID);
        mvc.perform(get("/publications").with(securityContext(TestSessions.forUser(ADMIN_ID))))
                .andExpect(status().isForbidden())
                .andExpect(content().string(not(containsString("8.20"))));
        mvc.perform(get("/projects/{pid}/publication", PROJECT_A_ID)
                        .with(securityContext(TestSessions.forUser(ADMIN_ID))))
                .andExpect(status().isForbidden())
                .andExpect(content().string(not(containsString("8.20"))))
                .andExpect(content().string(not(containsString("8.01"))));
        mvc.perform(post("/projects/{pid}/publication/return", PROJECT_A_ID)
                        .with(securityContext(TestSessions.forUser(ADMIN_ID)))
                        .with(csrf())
                        .param("finalizationId", String.valueOf(finalizationA1Id))
                        .param("reason", "x"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/projects/{pid}/publication/publish", PROJECT_A_ID)
                        .with(securityContext(TestSessions.forUser(ADMIN_ID)))
                        .with(csrf())
                        .param("finalizationId", String.valueOf(finalizationA1Id)))
                .andExpect(status().isForbidden());
    }
}
