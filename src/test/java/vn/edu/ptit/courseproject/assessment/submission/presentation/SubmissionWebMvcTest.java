package vn.edu.ptit.courseproject.assessment.submission.presentation;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.submission.support.SubmissionTestSupport;
import vn.edu.ptit.courseproject.support.SubmissionFiles;
import vn.edu.ptit.courseproject.support.security.TestSessions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport.*;

@AutoConfigureMockMvc
@org.springframework.context.annotation.Import(SubmissionTestSupport.Dependencies.class)
class SubmissionWebMvcTest extends SubmissionTestSupport {
    @Autowired MockMvc mvc;
    private final String path = "/projects/" + PROJECT_A_ID + "/submissions";

    @Test void deniesOutsideMemberBeforeReturningFieldErrors() throws Exception {
        var file = new MockMultipartFile("file", "x.zip", "application/zip", SubmissionFiles.zip(1024, 4));
        mvc.perform(multipart(path).file(file).param("milestoneId", "wrong").with(csrf().asHeader())
                        .with(securityContext(TestSessions.forUser(SV_OUTSIDE_ID))))
                .andExpect(status().isForbidden());
        mvc.perform(multipart(path).file(file).with(csrf().asHeader().useInvalidToken())
                        .with(securityContext(TestSessions.forUser(SV1_ID)))).andExpect(status().isForbidden());
        mvc.perform(multipart(path).file(file).with(securityContext(TestSessions.forUser(SV1_ID))))
                .andExpect(status().isForbidden());
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings={"COMPLETED","NOT_COMPLETED"})
    void lastAdvisorCanDownloadExactHistoricalVersion(String status) throws Exception {
        var receipt = send(input(progressId, MilestoneType.PROGRESS, 1, 0, "historical"), 1);
        jdbc.update("update projects set status=? where id=?", status, PROJECT_A_ID);
        jdbc.update("update supervisor_assignments set ended_at=now() where id=?", ASSIGNMENT_A_ID);
        mvc.perform(get(path).with(securityContext(TestSessions.forUser(ADVISOR_ID)))).andExpect(status().isOk());
        mvc.perform(get(path + "/" + receipt.submissionId() + "/download").with(securityContext(TestSessions.forUser(ADVISOR_ID))))
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store"))
                .andExpect(content().bytes(SubmissionFiles.zip(1024, 1)));
        mvc.perform(get("/projects/" + PROJECT_B_ID + "/submissions/" + receipt.submissionId() + "/download")
                        .with(securityContext(TestSessions.forUser(ADVISOR_ID)))).andExpect(status().isNotFound());
        jdbc.update("update accounts set must_change_password=true where user_id=?", ADVISOR_ID);
        mvc.perform(get(path).with(securityContext(TestSessions.forUser(ADVISOR_ID)))).andExpect(status().isForbidden());
    }

    @Test void postsEscapedHistoryAndDownloadsExactVersion() throws Exception {
        byte[] bytes = SubmissionFiles.zip(1024, 4);
        var file = new MockMultipartFile("file", "x.zip", "application/zip", bytes);
        mvc.perform(multipart(path).file(file).param("milestoneId", progressId.toString())
                        .param("milestoneType", "PROGRESS").param("projectVersion", "1").param("milestoneVersion", "0")
                        .param("expectedAssignmentId", "400").param("requestKey", "v2." + java.util.UUID.randomUUID()).param("description", "<script>marker</script>")
                        .with(csrf().asHeader()).with(securityContext(TestSessions.forUser(SV1_ID))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.submissionId").isString());
        var page = mvc.perform(get(path).with(securityContext(TestSessions.forUser(SV1_ID))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(page).contains("&lt;script&gt;marker&lt;/script&gt;")
                .doesNotContain("<script>marker</script>", "Chưa có mốc nộp");
        Long id = jdbc.queryForObject("select id from submissions", Long.class);
        as(SV1_ID);
        send(input(progressId, MilestoneType.PROGRESS, 1, 1, "newer"), 7);
        mvc.perform(get(path).param("received", id.toString()).with(securityContext(TestSessions.forUser(SV1_ID))))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("v2.")));
        mvc.perform(get(path + "/" + id + "/download").with(securityContext(TestSessions.forUser(ADVISOR_ID))))
                .andExpect(status().isOk()).andExpect(content().bytes(bytes));
        mvc.perform(get(path + "/" + id + "/download").with(securityContext(TestSessions.forUser(COORD_ID))))
                .andExpect(status().isForbidden());
    }
}
