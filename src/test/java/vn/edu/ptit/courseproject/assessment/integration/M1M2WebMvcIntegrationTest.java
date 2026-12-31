package vn.edu.ptit.courseproject.assessment.integration;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.MilestoneInput;
import vn.edu.ptit.courseproject.registration.contracts.command.ProjectCommand;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectRef;
import vn.edu.ptit.courseproject.registration.contracts.dto.SheetRef;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.support.security.TestSessions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.securityContext;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Kiểm thử MockMvc chéo M1 ↔ M2 (điều hướng sidebar 2 chiều cho GV phụ trách & Phòng Giáo vụ)
 * cùng kiểm thử hồi quy biên quyền {@code ProjectTransitions} và {@code ClosureService}.
 */
class M1M2WebMvcIntegrationTest extends M1M2IntegrationTestSupport {

    @Autowired
    private WebApplicationContext webContext;

    @Autowired
    private ProjectCommand projectCommand;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private MockMvc mvc;

    @BeforeEach
    void initMvc() {
        this.mvc = MockMvcBuilders.webAppContextSetup(webContext)
                .apply(springSecurity())
                .build();
    }

    private long createApprovedProject(boolean assignToGv1) {
        as(COORD_ID);
        milestoneService.createMilestone(CLASS_ID, new MilestoneInput(
                "Báo cáo tiến độ", MilestoneType.PROGRESS,
                Instant.parse("2026-10-16T00:00:00Z"), Instant.parse("2026-10-20T10:00:00Z"),
                true, Instant.parse("2026-10-22T10:00:00Z")));
        milestoneService.createMilestone(CLASS_ID, new MilestoneInput(
                "Báo cáo cuối kỳ", MilestoneType.FINAL,
                Instant.parse("2026-10-16T00:00:00Z"), Instant.parse("2026-11-10T10:00:00Z"),
                true, Instant.parse("2026-11-12T10:00:00Z")));
        assertThat(topicService.save(CLASS_ID, Map.of("title", "Đề tài tích hợp", "description", "Mô tả"))).isNull();
        long topicId = jdbc.queryForObject("select max(id) from topics where class_id = ?", Long.class, CLASS_ID);

        as(SV1_ID);
        assertThat(groupService.change(CLASS_ID, "create", "", "", "Nhóm 1")).isNull();
        long groupId = jdbc.queryForObject("select max(id) from student_groups where class_id = ?", Long.class, CLASS_ID);
        long projectId = jdbc.queryForObject("select id from projects where group_id = ?", Long.class, groupId);
        assertThat(groupService.change(CLASS_ID, "invite", Long.toString(groupId), Long.toString(SV2_ID), "")).isNull();
        long inviteId = jdbc.queryForObject("select max(id) from group_invitations where group_id = ?", Long.class, groupId);
        as(SV2_ID);
        assertThat(groupService.change(CLASS_ID, "accept", Long.toString(groupId), Long.toString(inviteId), "")).isNull();
        as(SV1_ID);
        var req = requestService.save(CLASS_ID, true, Map.of(
                "project", Long.toString(projectId),
                "version", Integer.toString(projectVersion(projectId)),
                "topic", Long.toString(topicId),
                "objectives", "Mục tiêu",
                "scope", "Phạm vi"));
        assertThat(req.error()).isNull();
        long revisionId = jdbc.queryForObject("select max(id) from registrations where project_id = ?", Long.class, projectId);

        as(COORD_ID);
        assertThat(reviewService.decide(CLASS_ID, Map.of(
                "project", Long.toString(projectId),
                "revision", Long.toString(revisionId),
                "version", Integer.toString(projectVersion(projectId)),
                "decision", "APPROVED",
                "reason", "Đạt"), false)).isNull();

        if (assignToGv1) {
            var res = assignmentService.assign(CLASS_ID, false, Map.of(
                    "project", Long.toString(projectId),
                    "version", Integer.toString(projectVersion(projectId)),
                    "lecturer", Long.toString(GV1_ID)));
            assertThat(res.error()).isNull();
        }
        return projectId;
    }

    @Test
    void crossModuleNavigationWorksForCoordinatorAndAdmin() throws Exception {
        as(COORD_ID);
        milestoneService.createMilestone(CLASS_ID, new MilestoneInput(
                "Tiến độ", MilestoneType.PROGRESS,
                Instant.parse("2026-10-16T00:00:00Z"), Instant.parse("2026-10-20T10:00:00Z"),
                false, null));

        // GV phụ trách: UI06/UI11 (M2) <-> UI07 (M1)
        mvc.perform(get("/registration/classes/{classId}/assignment", CLASS_ID)
                        .with(securityContext(TestSessions.forUser(COORD_ID))))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("/classes/" + CLASS_ID + "/milestones")));

        mvc.perform(get("/classes/{classId}/milestones", CLASS_ID)
                        .with(securityContext(TestSessions.forUser(COORD_ID))))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("/registration/classes/" + CLASS_ID + "/assignment")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("/registration/classes/" + CLASS_ID + "/closure")));

        // Phòng Giáo vụ: UI03 (M2) <-> UI10 (M1)
        mvc.perform(get("/registration/classes/{classId}/enrollment", CLASS_ID)
                        .with(securityContext(TestSessions.forUser(ADMIN_ID))))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("/publications")));

        mvc.perform(get("/publications")
                        .param("classId", Long.toString(CLASS_ID))
                        .with(securityContext(TestSessions.forUser(ADMIN_ID))))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("/registration/classes/" + CLASS_ID + "/enrollment")));

        mvc.perform(get("/publications")
                        .with(securityContext(TestSessions.forUser(ADMIN_ID))))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("/registration/classes/" + CLASS_ID + "/enrollment"))));
    }

    @Test
    void unassignedLecturerReceivesAccessDeniedEvenWhenUnassignedOrClassClosed() {
        long unassignedProjectId = createApprovedProject(false);
        TransactionTemplate tx = new TransactionTemplate(transactionManager);

        // Hồ sơ APPROVED chưa có phân công: GV2 gọi beginGrading/recordGradeFinalization phải nhận ACCESS_DENIED
        as(GV2_ID);
        assertThatThrownBy(() -> tx.executeWithoutResult(status ->
                projectCommand.beginGrading(new ProjectRef(unassignedProjectId, projectVersion(unassignedProjectId)),
                        1L, 1L, 1L)))
                .isInstanceOf(ContractException.class)
                .extracting(e -> ((ContractException) e).code())
                .isEqualTo(ErrorCode.ACCESS_DENIED);

        // Phân công cho GV1 rồi đóng lớp về CLOSED: GV2 không được phân công gọi vẫn phải nhận ACCESS_DENIED trước INVALID_STATE
        as(COORD_ID);
        var res = assignmentService.assign(CLASS_ID, false, Map.of(
                "project", Long.toString(unassignedProjectId),
                "version", Integer.toString(projectVersion(unassignedProjectId)),
                "lecturer", Long.toString(GV1_ID)));
        assertThat(res.error()).isNull();
        long assignmentId = jdbc.queryForObject(
                "select id from supervisor_assignments where project_id = ? and ended_at is null",
                Long.class, unassignedProjectId);
        jdbc.update("update course_classes set status = 'CLOSED', closed_at = ? where id = ?",
                Timestamp.from(BASE_TIME), CLASS_ID);

        as(GV2_ID);
        assertThatThrownBy(() -> tx.executeWithoutResult(status ->
                projectCommand.recordGradeFinalization(
                        new ProjectRef(unassignedProjectId, projectVersion(unassignedProjectId)),
                        assignmentId,
                        new SheetRef(1L, 0),
                        1L)))
                .isInstanceOf(ContractException.class)
                .extracting(e -> ((ContractException) e).code())
                .isEqualTo(ErrorCode.ACCESS_DENIED);
    }

    @Test
    void closureMissingStillBlocksLateAssignmentWithoutValidOpportunity() {
        long projectId = createApprovedProject(false);

        // Phân công muộn sau thời điểm đóng cuối kỳ để phát sinh LATE_ASSIGNMENT_SUBMISSION và opportunity unresolved
        control.now = Instant.parse("2026-11-15T10:00:00Z");
        as(COORD_ID);
        var res = assignmentService.assign(CLASS_ID, false, Map.of(
                "project", Long.toString(projectId),
                "version", Integer.toString(projectVersion(projectId)),
                "lecturer", Long.toString(GV1_ID)));
        assertThat(res.error()).isNull();

        String err = closureService.confirm(CLASS_ID, false, Map.of(
                "project", Long.toString(projectId),
                "version", Integer.toString(projectVersion(projectId)),
                "basis", "missing",
                "confirmed", "yes",
                "reason", "Thử kết thúc khi chưa xác minh cơ hội nộp"));
        assertThat(err).isNotBlank();
        assertThat(projectStatus(projectId)).isEqualTo("IN_PROGRESS");
    }
}
