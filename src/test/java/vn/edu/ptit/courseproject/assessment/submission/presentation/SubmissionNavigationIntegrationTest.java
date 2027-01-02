package vn.edu.ptit.courseproject.assessment.submission.presentation;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.ui.ExtendedModelMap;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery;
import vn.edu.ptit.courseproject.assessment.feedback.application.FeedbackService;
import vn.edu.ptit.courseproject.assessment.feedback.application.dto.FeedbackInput;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.MilestoneInput;
import vn.edu.ptit.courseproject.assessment.submission.application.SubmissionAccess;
import vn.edu.ptit.courseproject.assessment.submission.application.SubmissionHistoryService;
import vn.edu.ptit.courseproject.assessment.submission.application.SubmissionService;
import vn.edu.ptit.courseproject.assessment.submission.presentation.viewmodel.SubmissionPage;
import vn.edu.ptit.courseproject.assessment.submission.support.SubmissionTestSupport;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.time.ServerTime;
import vn.edu.ptit.courseproject.shared.web.PageShell;
import vn.edu.ptit.courseproject.support.security.TestSessions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.securityContext;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport.*;

@AutoConfigureMockMvc
@Import(SubmissionTestSupport.Dependencies.class)
class SubmissionNavigationIntegrationTest extends SubmissionTestSupport {

    @Autowired MockMvc mvc;
    @Autowired FeedbackService feedbackService;
    @Autowired SubmissionAccess access;
    @Autowired SubmissionHistoryService history;
    @Autowired SubmissionService writer;
    @Autowired MilestoneQuery schedules;
    @Autowired ClassQuery classes;
    @Autowired ServerTime serverTime;

    @Test
    void studentNavigatesToMilestonesAndUi08BlocksTypeChangeAndDeleteAfterSubmission() throws Exception {
        send(input(progressId, MilestoneType.PROGRESS, 1, 0, "nav-sv-v1"), 1);

        String submissionsPath = "/projects/" + PROJECT_A_ID + "/submissions";
        String milestonesPath = "/projects/" + PROJECT_A_ID + "/milestones";

        String submissionsHtml = mvc.perform(get(submissionsPath)
                        .with(securityContext(TestSessions.forUser(SV1_ID))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(submissionsHtml)
                .contains("Mốc nộp của nhóm")
                .contains(milestonesPath);

        String milestonesHtml = mvc.perform(get(milestonesPath)
                        .with(securityContext(TestSessions.forUser(SV1_ID))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(milestonesHtml).contains("Tiến độ");

        // UI08 guard: không cho đổi loại hoặc xóa mốc đã có bài nộp
        as(COORD_ID);
        assertThatThrownBy(() -> milestoneService.updateMilestone(CLASS_ID, progressId, new MilestoneInput(
                "Tiến độ", MilestoneType.FINAL, Instant.parse("2026-10-25T00:00:00Z"),
                FIXED_NOW.plusSeconds(3600), true, FIXED_NOW.plusSeconds(7200))))
                .isInstanceOf(ContractException.class)
                .extracting(e -> ((ContractException) e).code())
                .isEqualTo(ErrorCode.INVALID_STATE);

        assertThatThrownBy(() -> milestoneService.deleteMilestone(CLASS_ID, progressId))
                .isInstanceOf(ContractException.class)
                .extracting(e -> ((ContractException) e).code())
                .isEqualTo(ErrorCode.INVALID_STATE);
    }

    @Test
    void advisorSeesSupervisionTabAndPerVersionFeedbackCounts() throws Exception {
        var v1 = send(input(progressId, MilestoneType.PROGRESS, 1, 0, "nav-fb-v1"), 1);
        var v2 = send(input(progressId, MilestoneType.PROGRESS, 1, 1, "nav-fb-v2"), 2);

        as(ADVISOR_ID);
        feedbackService.addFeedback(new FeedbackInput(
                PROJECT_A_ID, v1.submissionId(), ASSIGNMENT_A_ID,
                "fb-" + UUID.randomUUID(), "Nhận xét riêng cho bản v1."));

        String submissionsPath = "/projects/" + PROJECT_A_ID + "/submissions";
        String supervisionPath = "/projects/" + PROJECT_A_ID + "/supervision";
        String v1FeedbackPath = submissionsPath + "/" + v1.submissionId() + "/feedbacks";
        String v2FeedbackPath = submissionsPath + "/" + v2.submissionId() + "/feedbacks";

        String html = mvc.perform(get(submissionsPath)
                        .with(securityContext(TestSessions.forUser(ADVISOR_ID))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(html)
                .contains("Hồ sơ hướng dẫn")
                .contains(supervisionPath)
                .contains(v1FeedbackPath)
                .contains(v2FeedbackPath)
                .contains("Phản hồi (1)")
                .contains("Chưa có phản hồi");
    }

    @Test
    void receivedBannerDistinguishesConfirmedOlderVersionFromLatest() throws Exception {
        var v1 = send(input(progressId, MilestoneType.PROGRESS, 1, 0, "nav-rec-v1"), 1);
        send(input(progressId, MilestoneType.PROGRESS, 1, 1, "nav-rec-v2"), 2);

        String submissionsPath = "/projects/" + PROJECT_A_ID + "/submissions";
        String html = mvc.perform(get(submissionsPath)
                        .param("received", v1.submissionId().toString())
                        .with(securityContext(TestSessions.forUser(SV1_ID))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(html)
                .contains("Đã tiếp nhận phiên bản 1")
                .contains("Phiên bản mới nhất của mốc là v2.");
    }

    @Test
    @SuppressWarnings("unchecked")
    void hidesFeedbackAndSupervisionLinksWhenFeedbackCounterIsAbsent() throws Exception {
        send(input(progressId, MilestoneType.PROGRESS, 1, 0, "nav-nocounter-v1"), 1);

        var standalone = new SubmissionController(access, history, writer, schedules, classes, serverTime);
        var model = new ExtendedModelMap();
        var response = new MockHttpServletResponse();

        as(ADVISOR_ID);
        String view = standalone.view(Long.toString(PROJECT_A_ID), null, response, model);

        assertThat(view).isEqualTo("assessment/submission/detail");
        var page = (SubmissionPage) model.getAttribute("page");
        assertThat(page).isNotNull();
        assertThat(page.feedbackAvailable()).isFalse();

        var tabs = (List<PageShell.Link>) model.getAttribute("submissionTabs");
        assertThat(tabs).noneMatch(link -> link.url().contains("/supervision"));

        var shell = (PageShell) model.getAttribute("shell");
        assertThat(shell.groups().stream().flatMap(g -> g.links().stream()))
                .noneMatch(link -> link.url().contains("/supervision"));
    }
}
