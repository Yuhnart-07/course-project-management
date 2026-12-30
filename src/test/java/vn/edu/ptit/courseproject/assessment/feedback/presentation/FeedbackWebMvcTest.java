package vn.edu.ptit.courseproject.assessment.feedback.presentation;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.feedback.application.dto.FeedbackInput;
import vn.edu.ptit.courseproject.assessment.feedback.support.FeedbackTestSupport;
import vn.edu.ptit.courseproject.support.security.TestSessions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.securityContext;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport.*;

@AutoConfigureMockMvc
class FeedbackWebMvcTest extends FeedbackTestSupport {

    @Autowired MockMvc mvc;

    @Test
    void enforcesCsrfAndChecksPermissionBeforeValidationErrors() throws Exception {
        String feedbackPath = "/projects/" + PROJECT_A_ID + "/submissions/" + progressV1.submissionId() + "/feedbacks";

        // Thiếu CSRF -> 403
        mvc.perform(post(feedbackPath)
                        .param("assignmentId", String.valueOf(ASSIGNMENT_A_ID))
                        .param("requestKey", "no-csrf")
                        .param("content", "Hello")
                        .with(securityContext(TestSessions.forUser(ADVISOR_ID))))
                .andExpect(status().isForbidden());

        // Người không có quyền gửi tham số sai kiểu vẫn nhận 403 (không trả 400)
        for (long userId : new long[]{SV1_ID, COORD_ID, ADMIN_ID, SV_OUTSIDE_ID, LOCKED_LECTURER_ID}) {
            mvc.perform(post(feedbackPath)
                            .param("assignmentId", "not-a-number")
                            .param("requestKey", "")
                            .param("content", "")
                            .with(csrf())
                            .with(securityContext(TestSessions.forUser(userId))))
                    .andExpect(status().isForbidden());
        }

        // GVHD xem trang UC-048 với page sai kiểu nhận 400, người ngoài nhận 403 trước lỗi page
        mvc.perform(get("/projects/" + PROJECT_A_ID + "/supervision?page=abc")
                        .with(securityContext(TestSessions.forUser(SV1_ID))))
                .andExpect(status().isForbidden());
        mvc.perform(get("/projects/" + PROJECT_A_ID + "/supervision?page=abc")
                        .with(securityContext(TestSessions.forUser(ADVISOR_ID))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void submitsEscapesXssShowsNewerVersionBannerFormerSupervisorBadgeAndTwoWayLinks() throws Exception {
        String feedbackPath = "/projects/" + PROJECT_A_ID + "/submissions/" + progressV1.submissionId() + "/feedbacks";

        // Submit nội dung trống -> 400, giữ form lỗi
        String badHtml = mvc.perform(post(feedbackPath)
                        .param("assignmentId", String.valueOf(ASSIGNMENT_A_ID))
                        .param("requestKey", "bad-empty")
                        .param("content", "   ")
                        .with(csrf())
                        .with(securityContext(TestSessions.forUser(ADVISOR_ID))))
                .andExpect(status().isBadRequest())
                .andReturn().getResponse().getContentAsString();
        assertThat(badHtml).contains("Vui lòng nhập nội dung nhận xét.");

        // Submit hợp lệ chứa script -> 303 redirect tới ?recorded=
        String xss = "<script>alert('xss')</script>";
        String location = mvc.perform(post(feedbackPath)
                        .param("assignmentId", String.valueOf(ASSIGNMENT_A_ID))
                        .param("requestKey", "mvc-ok-1")
                        .param("content", xss)
                        .with(csrf())
                        .with(securityContext(TestSessions.forUser(ADVISOR_ID))))
                .andExpect(status().isSeeOther())
                .andExpect(header().string("Location", org.hamcrest.Matchers.startsWith(feedbackPath + "?recorded=")))
                .andReturn().getResponse().getRedirectedUrl();

        // GET lại trang phản hồi sau khi lưu -> escape XSS + hiện thông báo thành công
        String afterPost = mvc.perform(get(location)
                        .with(securityContext(TestSessions.forUser(ADVISOR_ID))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(afterPost)
                .contains("Đã lưu phản hồi lúc")
                .contains("&lt;script&gt;alert(&#39;xss&#39;)&lt;/script&gt;")
                .doesNotContain(xss);

        // Sinh viên nộp thêm bản v2 và thay GVHD sang OTHER_LECTURER_ID
        as(SV1_ID);
        send(input(progressId, MilestoneType.PROGRESS, 2, 1, "mvc-v2"), 99);
        replaceSupervisor(PROJECT_A_ID, ASSIGNMENT_A_ID, OTHER_LECTURER_ID, 490L, FIXED_NOW.plusSeconds(30));

        // GVHD mới thấy banner phiên bản mới hơn (F1) và nhãn GVHD trước đó (F4)
        String newAdvisorHtml = mvc.perform(get(feedbackPath)
                        .with(securityContext(TestSessions.forUser(OTHER_LECTURER_ID))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(newAdvisorHtml)
                .contains("Nhóm đã nộp phiên bản mới hơn (v2)")
                .contains("Chuyển sang v2")
                .contains("Giảng viên hướng dẫn trước đó")
                .contains("data-feedback-form");

        // Sinh viên xem phản hồi: thấy nhãn GVHD trước đó, KHÔNG có form BM10 / assignmentId / requestKey
        String studentHtml = mvc.perform(get(feedbackPath)
                        .with(securityContext(TestSessions.forUser(SV1_ID))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(studentHtml)
                .contains("Giảng viên hướng dẫn trước đó")
                .doesNotContain("data-feedback-form", "name=\"assignmentId\"", "name=\"requestKey\"");

        // Trang Bài nộp có liên kết 2 chiều (UC-048 + số lượng phản hồi)
        String subAdvisorHtml = mvc.perform(get("/projects/" + PROJECT_A_ID + "/submissions")
                        .with(securityContext(TestSessions.forUser(OTHER_LECTURER_ID))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(subAdvisorHtml)
                .contains("/projects/" + PROJECT_A_ID + "/supervision")
                .contains("Phản hồi (1)");

        String subStudentHtml = mvc.perform(get("/projects/" + PROJECT_A_ID + "/submissions")
                        .with(securityContext(TestSessions.forUser(SV1_ID))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(subStudentHtml)
                .contains("Xem phản hồi (1)")
                .doesNotContain("/projects/" + PROJECT_A_ID + "/supervision");

        // Trang UC-048 cho GVHD mới render đầy đủ và escape đề tài
        jdbc.update("update registrations set title_snapshot = 'Đề tài <script>t</script>' where id = 2");
        String supervisionHtml = mvc.perform(get("/projects/" + PROJECT_A_ID + "/supervision")
                        .with(securityContext(TestSessions.forUser(OTHER_LECTURER_ID))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(supervisionHtml)
                .contains("Đề tài &lt;script&gt;t&lt;/script&gt;")
                .doesNotContain("Đề tài <script>t</script>")
                .contains("Trưởng nhóm")
                .contains("1 phản hồi");

        // Gửi sai submissionId thuộc đồ án khác -> 404
        mvc.perform(get("/projects/" + PROJECT_B_ID + "/submissions/" + progressV1.submissionId() + "/feedbacks")
                        .with(securityContext(TestSessions.forUser(ADVISOR_ID))))
                .andExpect(status().isNotFound());
    }

    @Test
    void hidesFormAndShowsReadOnlyAlertForFinalSupervisorAndRejectsPostWhenClosed() throws Exception {
        as(ADVISOR_ID);
        feedbackService.addFeedback(new FeedbackInput(
                PROJECT_A_ID, progressV1.submissionId(), ASSIGNMENT_A_ID, "before-close", "Góp ý trước kết thúc"));
        closeProject(PROJECT_A_ID, ASSIGNMENT_A_ID, "COMPLETED", FIXED_NOW.plusSeconds(30));

        String feedbackPath = "/projects/" + PROJECT_A_ID + "/submissions/" + progressV1.submissionId() + "/feedbacks";
        String html = mvc.perform(get(feedbackPath)
                        .with(securityContext(TestSessions.forUser(ADVISOR_ID))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(html)
                .containsOnlyOnce("Hồ sơ đã kết thúc — chế độ chỉ đọc theo quyền Giảng viên hướng dẫn cuối cùng.")
                .doesNotContain("data-feedback-form", "name=\"assignmentId\"", "name=\"requestKey\"");

        mvc.perform(post(feedbackPath)
                        .param("assignmentId", String.valueOf(ASSIGNMENT_A_ID))
                        .param("requestKey", "after-close")
                        .param("content", "Cố ghi sau kết thúc")
                        .with(csrf())
                        .with(securityContext(TestSessions.forUser(ADVISOR_ID))))
                .andExpect(status().isForbidden());
    }

    @Test
    void handlesConflictsExtraParametersInvalidRequestKeyAndPaginationWithLatestFeedbackCounts() throws Exception {
        String feedbackPath = "/projects/" + PROJECT_A_ID + "/submissions/" + progressV1.submissionId() + "/feedbacks";

        // 1. Tham số thừa (lecturerId) -> 400
        mvc.perform(post(feedbackPath)
                        .param("assignmentId", String.valueOf(ASSIGNMENT_A_ID))
                        .param("requestKey", "extra-param-key")
                        .param("content", "Nội dung hợp lệ")
                        .param("lecturerId", String.valueOf(OTHER_LECTURER_ID))
                        .with(csrf())
                        .with(securityContext(TestSessions.forUser(ADVISOR_ID))))
                .andExpect(status().isBadRequest());

        // 2. requestKey hỏng (dài 101 ký tự) -> 400 và tự cấp lại requestKey mới hợp lệ trong form ẩn
        String badKey = "x".repeat(101);
        String badKeyHtml = mvc.perform(post(feedbackPath)
                        .param("assignmentId", String.valueOf(ASSIGNMENT_A_ID))
                        .param("requestKey", badKey)
                        .param("content", "Nội dung cần giữ lại")
                        .with(csrf())
                        .with(securityContext(TestSessions.forUser(ADVISOR_ID))))
                .andExpect(status().isBadRequest())
                .andReturn().getResponse().getContentAsString();
        assertThat(badKeyHtml)
                .doesNotContain(badKey)
                .contains("name=\"requestKey\"")
                .contains("Nội dung cần giữ lại");

        // 3. Ghi hợp lệ một phản hồi trên v1 với khóa reuse-key
        mvc.perform(post(feedbackPath)
                        .param("assignmentId", String.valueOf(ASSIGNMENT_A_ID))
                        .param("requestKey", "reuse-key")
                        .param("content", "Bản gốc")
                        .with(csrf())
                        .with(securityContext(TestSessions.forUser(ADVISOR_ID))))
                .andExpect(status().isSeeOther());

        // 4. 409 DUPLICATE_REQUEST_CONFLICT: cùng requestKey khác nội dung -> cấp requestKey mới
        String dupHtml = mvc.perform(post(feedbackPath)
                        .param("assignmentId", String.valueOf(ASSIGNMENT_A_ID))
                        .param("requestKey", "reuse-key")
                        .param("content", "Nội dung khác")
                        .with(csrf())
                        .with(securityContext(TestSessions.forUser(ADVISOR_ID))))
                .andExpect(status().isConflict())
                .andReturn().getResponse().getContentAsString();
        assertThat(dupHtml)
                .contains("Mã yêu cầu đã được dùng cho một nội dung phản hồi khác")
                .doesNotContain("value=\"reuse-key\"")
                .contains("name=\"requestKey\"");

        // 5. 409 VERSION_CONFLICT: thay GVHD rồi gán lại cùng người (assignment mới = 502) nhưng POST dùng assignmentId cũ
        replaceSupervisor(PROJECT_A_ID, ASSIGNMENT_A_ID, OTHER_LECTURER_ID, 501L, FIXED_NOW.plusSeconds(10));
        replaceSupervisor(PROJECT_A_ID, 501L, ADVISOR_ID, 502L, FIXED_NOW.plusSeconds(20));
        String versionConflictHtml = mvc.perform(post(feedbackPath)
                        .param("assignmentId", String.valueOf(ASSIGNMENT_A_ID))
                        .param("requestKey", "stale-assign-mvc")
                        .param("content", "Dùng phân công cũ")
                        .with(csrf())
                        .with(securityContext(TestSessions.forUser(ADVISOR_ID))))
                .andExpect(status().isConflict())
                .andReturn().getResponse().getContentAsString();
        assertThat(versionConflictHtml).contains("Phân công hướng dẫn đã thay đổi");

        // 6. 409 DEADLINE_VIOLATION: mốc vừa đóng -> ẩn form BM10, hiện alert danger và lý do chỉ đọc
        control.now = FIXED_NOW.plusSeconds(7201);
        String deadlineHtml = mvc.perform(post(feedbackPath)
                        .param("assignmentId", "502")
                        .param("requestKey", "late-mvc")
                        .param("content", "Sau giờ đóng")
                        .with(csrf())
                        .with(securityContext(TestSessions.forUser(ADVISOR_ID))))
                .andExpect(status().isConflict())
                .andReturn().getResponse().getContentAsString();
        assertThat(deadlineHtml)
                .contains("alert danger")
                .contains("Mốc nộp hiện không nằm trong thời gian nhận bài hiệu lực")
                .contains("Mốc nộp đã qua thời điểm đóng nhận bài")
                .doesNotContain("data-feedback-form", "name=\"assignmentId\"", "name=\"requestKey\"");

        // 7. UC-048 ?page=1 với 12 lần gửi, thành viên !inScope, v1 có 1 phản hồi và v2 có 0 phản hồi
        control.now = FIXED_NOW;
        as(SV1_ID);
        send(new vn.edu.ptit.courseproject.assessment.submission.application.dto.SubmissionInput(
                PROJECT_A_ID, progressId, MilestoneType.PROGRESS, 502L, 2, 1,
                "v2." + java.util.UUID.nameUUIDFromBytes("mvc-v2-count".getBytes(java.nio.charset.StandardCharsets.UTF_8)),
                "", null, "report.zip", "application/zip"), 77);
        jdbc.update("insert into users(id, email, full_name, user_type, created_at, updated_at) values (9,'sv4@ptit.edu.vn','Sinh viên 4','STUDENT',now(),now())");
        jdbc.update("""
                insert into accounts(user_id, username, password_hash, must_change_password, credentials_version, enabled, created_at, updated_at)
                values (9, 'sv4', '$2a$10$dummyhashdummyhashdummyhashdummyhashdummyhashdummyhash', false, 1, true, now(), now())
                """);
        jdbc.update("insert into student_profiles(user_id, student_code, created_at, updated_at) values (9,'SV004',now(),now())");
        jdbc.update("insert into class_students(class_id, student_id, in_scope, created_at, updated_at) values (?,?,false,now(),now())",
                CLASS_ID, 9L);
        jdbc.update("insert into group_members(id, group_id, student_id, class_id, joined_at, created_at, updated_at) values (20,?,?,?,'2026-10-03T00:00:00Z',now(),now())",
                GROUP_A_ID, 9L, CLASS_ID);
        for (int rev = 3; rev <= 12; rev++) {
            jdbc.update("""
                    insert into registrations(id, project_id, revision_no, topic_id, submitted_by, submitted_at,
                                              title_snapshot, description_snapshot, objectives_snapshot, scope_snapshot, created_at)
                    values (?, ?, ?, 10, ?, ?, ?, 'Mô tả', 'Mục tiêu', 'Phạm vi', now())
                    """, 10 + rev, PROJECT_A_ID, rev, SV1_ID,
                    java.sql.Timestamp.from(FIXED_NOW.minusSeconds(3600L * (20 - rev))),
                    "Đề tài A bản " + rev);
        }

        String page1Html = mvc.perform(get("/projects/" + PROJECT_A_ID + "/supervision?page=1")
                        .with(securityContext(TestSessions.forUser(ADVISOR_ID))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(page1Html)
                .contains("Đề tài A bản 12")
                .contains("?page=0")
                .contains("Không còn trong diện thực hiện")
                .contains("v2: 0 phản hồi")
                .contains("Tổng mốc: 1 phản hồi");
    }
}
