package vn.edu.ptit.courseproject.assessment.integration;

import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.GradeEntryInput;
import java.util.UUID;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.MilestoneExtensionInput;
import vn.edu.ptit.courseproject.assessment.milestone.domain.ExtensionKind;
import vn.edu.ptit.courseproject.assessment.submission.application.dto.SubmissionInput;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.support.SubmissionFiles;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import vn.edu.ptit.courseproject.CourseProjectApplication;
import vn.edu.ptit.courseproject.academic.contracts.command.AuditLogWriter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

/** Exercise cross-module scenarios with real Academic services and a controlled clock. */
@SpringBootTest(classes = CourseProjectApplication.class,
        properties = {"DEMO_SEED=false", "academic.registration-opener.enabled=false"})
@org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc(
        print = org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint.NONE)
@ActiveProfiles(profiles = "test", inheritProfiles = false)
class ThreeModuleProjectFlowTest extends M1M2EndToEndFlowIntegrationTest {
    @Autowired org.springframework.test.web.servlet.MockMvc mvc;

    @Override
    @org.junit.jupiter.api.Test
    void fullLifecycleFromGroupCreationToPublishedResult() throws Exception {
        super.fullLifecycleFromGroupCreationToPublishedResult();
        clearActor();
        String password = java.util.UUID.randomUUID().toString();
        jdbc.update("update accounts set password_hash=? where user_id=?",
                new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder(4).encode(password), ADMIN_ID);
        String adminName = jdbc.queryForObject("select username from accounts where user_id=?", String.class, ADMIN_ID);
        var session = (org.springframework.mock.web.MockHttpSession) mvc.perform(post("/login").with(csrf())
                .param("username", adminName).param("password", password))
                .andExpect(status().is3xxRedirection()).andReturn().getRequest().getSession(false);
        String close = "/classes/" + CLASS_ID + "/lifecycle/close";
        mvc.perform(post(close).session(session).with(csrf())).andExpect(status().isConflict());
        as(COORD_ID);
        for (long student : new long[]{SV3_ID, SV4_ID}) {
            String stamp = jdbc.queryForObject("select updated_at::text from class_students where class_id=? and student_id=?",
                    String.class, CLASS_ID, student);
            assertThat(closureService.confirm(CLASS_ID, true, java.util.Map.of(
                    "student", Long.toString(student), "stamp", stamp, "confirmed", "yes",
                    "reason", "Không tham gia nhóm sau hạn đăng ký"))).isNull();
        }
        clearActor();
        mvc.perform(post(close).session(session).with(csrf())).andExpect(status().is3xxRedirection());
        assertThat(jdbc.queryForObject("select status from course_classes where id=?", String.class, CLASS_ID))
                .isEqualTo("CLOSED");
        as(SV1_ID);
        Long project = jdbc.queryForObject("select id from projects where status='COMPLETED'", Long.class);
        assertThat(publishedResultQuery.getPersonalResult(project)).isPresent();
    }

    @org.junit.jupiter.api.Test
    void at14_2BrokenUploadAndAt09_2At22_3At06_4AfterGrading() throws Exception {
        Instant due = Instant.parse("2026-12-01T10:00:00Z");
        Instant progress = due.minusSeconds(30 * 86400);
        var s = createMilestonesAndApprovedProject(progress, progress.plusSeconds(3600),
                due, due.plusSeconds(86400), true);
        long id = s.projectId();
        as(SV1_ID);
        control.now = due;
        var input = new SubmissionInput(id, s.finalId(), MilestoneType.FINAL, s.assignmentId(),
                projectVersion(id), 0, "v2." + UUID.randomUUID(), "Bản cuối", null, "final.zip", "application/zip");
        var broken = new java.io.InputStream() {
            @Override public int read() throws java.io.IOException { throw new java.io.IOException("read failed"); }
        };
        assertThatThrownBy(() -> submissionService.submit(input, broken))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.FILE_STORAGE_FAILED));
        assertThat(projectStatus(id)).isEqualTo("IN_PROGRESS");
        String count = "select count(*) from submissions where project_id=?";
        assertThat(jdbc.queryForObject(count, Integer.class, id)).isZero();
        var receipt = submissionService.submit(input, new ByteArrayInputStream(SubmissionFiles.zip(512, 1)));
        assertThat(receipt.version()).isOne();
        control.now = due.plusSeconds(86401);
        as(GV1_ID);
        var sheet = gradingService.beginGrading(id, s.assignmentId(), projectVersion(id), "lock-final");
        as(SV1_ID);
        var retry = new SubmissionInput(id, s.finalId(), MilestoneType.FINAL, s.assignmentId(),
                projectVersion(id), 1, "v2." + UUID.randomUUID(), "Thay bài", null, "final.zip", "application/zip");
        assertThatThrownBy(() -> submissionService.submit(retry, new ByteArrayInputStream(SubmissionFiles.zip(512, 2))))
                .isInstanceOf(ContractException.class);
        assertThat(jdbc.queryForObject(count, Integer.class, id)).isOne();
        rejectMissing(id, "GRADING");
        as(GV1_ID);
        var entries = new java.util.ArrayList<GradeEntryInput>();
        for (long student : List.of(SV1_ID, SV2_ID)) {
            for (long criterion : List.of(progressCriterionId, productCriterionId, reportCriterionId)) {
                entries.add(new GradeEntryInput(student, criterion, "8.00", "Đạt", false));
            }
        }
        var draft = gradingService.saveDraft(id, s.assignmentId(), sheet.sheetVersion(), entries);
        var fin = gradingService.finalizeGradeSheet(id, s.assignmentId(), projectVersion(id), draft.newVersion(), "lock-grade");
        rejectMissing(id, "GRADED");
        as(ADMIN_ID);
        publicationService.publishGradeSheet(id, fin.finalizationId(), s.assignmentId(), projectVersion(id),
                fin.sheetVersion(), "publish-final");
        rejectMissing(id, "COMPLETED");
        assertThatThrownBy(() -> assignmentService.assign(CLASS_ID, true, Map.of(
                "project", Long.toString(id), "version", Integer.toString(projectVersion(id)),
                "previous", Long.toString(s.assignmentId()), "lecturer", Long.toString(GV2_ID),
                "confirmed", "yes", "reason", "Thay sau công bố"))).isInstanceOf(ContractException.class);
        as(SV1_ID);
        assertThat(publishedResultQuery.getPersonalResult(id)).isPresent();
    }

    private void rejectMissing(long id, String expected) {
        as(COORD_ID);
        int version = projectVersion(id);
        assertThatThrownBy(() -> closureService.confirm(CLASS_ID, false, Map.of(
                "project", Long.toString(id), "version", Integer.toString(version),
                "basis", "missing", "reason", "Kiểm tra căn cứ", "confirmed", "yes")))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.ACCESS_DENIED));
        assertThat(projectStatus(id)).isEqualTo(expected);
        assertThat(projectVersion(id)).isEqualTo(version);
    }

    @BeforeEach
    void verifyAcademic(@Autowired ApplicationContext context) {
        assertThat(context.getBeansOfType(AcademicDoubles.class)).isEmpty();
        assertThat(context.getBeansOfType(AuditLogWriter.class)).hasSize(1);
        assertThat(org.springframework.aop.support.AopUtils.getTargetClass(context.getBean(AuditLogWriter.class)).getName())
                .startsWith("vn.edu.ptit.courseproject.academic.");
    }

    @org.junit.jupiter.api.Test
    void capacityDelayStillRequiresCoordinatorEvidenceAt06_10() throws Exception {
        var first = java.time.Instant.parse("2026-11-10T00:00:00Z");
        var last = java.time.Instant.parse("2026-12-10T00:00:00Z");
        var project = createMilestonesAndApprovedProject(first, first.plusSeconds(3600),
                last, last.plusSeconds(3600), false).projectId();
        jdbc.update("""
                insert into business_exceptions(class_id,project_id,exception_type,reason,recorded_by,
                    recorded_at,created_at,updated_at)
                values (?,?,'SUPERVISOR_CAPACITY','Chờ điều phối',?,?,?,?)
                """, CLASS_ID, project, COORD_ID, java.sql.Timestamp.from(control.now),
                java.sql.Timestamp.from(control.now), java.sql.Timestamp.from(control.now));
        control.now = java.time.Instant.parse("2026-10-20T03:00:00Z");
        var result = assignmentService.assign(CLASS_ID, false, java.util.Map.of(
                "project", Long.toString(project), "version", Integer.toString(projectVersion(project)),
                "lecturer", Long.toString(GV1_ID)));
        assertThat(result.error()).isNull();
        var review = milestoneService.reviewSubmissionOpportunity(CLASS_ID, project).orElseThrow();
        assertThat(review.canResolve()).isTrue();
        milestoneService.verifySubmissionOpportunity(CLASS_ID, project,
                "Nhóm còn ba tuần thực hiện trước hạn tiến độ và đủ thời gian hoàn thiện báo cáo.", review.revision());
        assertThat(milestoneService.reviewSubmissionOpportunity(CLASS_ID, project)).isEmpty();
        assertThat(jdbc.queryForObject("select count(*) from business_exceptions where project_id=? "
                + "and resolved_at is not null", Integer.class, project)).isEqualTo(2);
    }

    @Override
    protected Class<? extends RuntimeException> rejectTransitionAudit() {
        jdbc.execute("alter table audit_logs add constraint test_transition_failure "
                + "check (action <> 'PROJECT_TRANSITION') not valid");
        return DataIntegrityViolationException.class;
    }

    @org.junit.jupiter.api.Test
    void at07_15PrivateDeadlineAndAt22_3ProtectedSubmission() throws Exception {
        Instant progress = Instant.parse("2026-11-15T11:00:00Z");
        Instant original = Instant.parse("2026-12-21T11:00:00Z");
        var s = createMilestonesAndApprovedProject(progress, progress.plusSeconds(3600),
                original, original.plusSeconds(86400), true);
        Instant due = Instant.parse("2026-12-26T11:00:00Z");
        as(COORD_ID);
        milestoneService.extendMilestone(CLASS_ID, s.finalId(), new MilestoneExtensionInput(
                s.projectId(), ExtensionKind.ON_TIME, due, due.plusSeconds(172800),
                "Gia hạn riêng để hoàn thiện minh chứng", false, null));
        as(SV1_ID);
        for (int i = 0; i < 2; i++) {
            control.now = due.plusSeconds(i * 60L);
            var receipt = submissionService.submit(new SubmissionInput(s.projectId(), s.finalId(),
                    MilestoneType.FINAL, s.assignmentId(), projectVersion(s.projectId()), i,
                    "v2." + UUID.randomUUID(), "Bản " + i, null, "report.zip", "application/zip"),
                    new ByteArrayInputStream(SubmissionFiles.zip(512, i + 1)));
            assertThat(receipt.late()).isEqualTo(i == 1);
        }
        as(COORD_ID);
        control.now = due.plusSeconds(172801);
        assertThatThrownBy(() -> closureService.confirm(CLASS_ID, false, Map.of(
                "project", Long.toString(s.projectId()), "version", Integer.toString(projectVersion(s.projectId())),
                "basis", "missing", "reason", "Kiểm tra căn cứ", "confirmed", "yes")))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.ACCESS_DENIED));
        assertThat(projectStatus(s.projectId())).isEqualTo("FINAL_SUBMITTED");
        assertThat(jdbc.queryForList("select is_late from submissions where project_id=? order by version_no",
                Boolean.class, s.projectId())).containsExactly(false, true);
    }

    @org.junit.jupiter.api.Test
    void at05_5ApprovedTopicCannotBeChanged() throws Exception {
        var progress = Instant.parse("2026-11-15T11:00:00Z");
        var due = Instant.parse("2026-12-21T11:00:00Z");
        var s = createMilestonesAndApprovedProject(progress, progress.plusSeconds(3600),
                due, due.plusSeconds(86400), false);
        as(SV1_ID);
        assertThatThrownBy(() -> requestService.save(CLASS_ID, false, Map.of(
                "project", Long.toString(s.projectId()), "version", Integer.toString(projectVersion(s.projectId())),
                "title", "Đổi sau duyệt", "description", "Mô tả", "scope", "Lớp", "objectives", "Thử")))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.INVALID_STATE));
        assertThat(projectStatus(s.projectId())).isEqualTo("APPROVED");
        assertThat(jdbc.queryForObject("select topic_id from projects where id=?", Long.class, s.projectId()))
                .isEqualTo(s.topicId());
        assertThat(jdbc.queryForObject("""
                select count(*) from review_decisions d join registrations r on r.id=d.registration_id
                where r.project_id=? and d.decision='APPROVED'
                """,
                Integer.class, s.projectId())).isOne();
    }

    @org.junit.jupiter.api.Test
    void at22_11NoAbsenceBeforeActualOpening() {
        jdbc.update("update course_classes set registration_actual_open_at=null,rubric_locked_at=null where id=?", CLASS_ID);
        control.now = Instant.parse("2026-11-15T11:00:00Z");
        as(COORD_ID);
        assertThatThrownBy(() -> closureService.confirm(CLASS_ID, true, Map.of(
                "student", Long.toString(SV1_ID), "confirmed", "yes", "reason", "Hết hạn đăng ký")))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.VERSION_CONFLICT));
        assertThat(jdbc.queryForObject("select non_participation_at is null from class_students where class_id=? and student_id=?",
                Boolean.class, CLASS_ID, SV1_ID)).isTrue();
    }

    @AfterEach
    @Override
    protected void restoreTransitionAudit() {
        jdbc.execute("alter table audit_logs drop constraint if exists test_transition_failure");
    }
}
