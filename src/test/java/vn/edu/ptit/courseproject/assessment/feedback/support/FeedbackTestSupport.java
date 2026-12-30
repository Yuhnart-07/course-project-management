package vn.edu.ptit.courseproject.assessment.feedback.support;

import java.io.IOException;
import java.sql.Timestamp;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.feedback.application.FeedbackQueryService;
import vn.edu.ptit.courseproject.assessment.feedback.application.FeedbackService;
import vn.edu.ptit.courseproject.assessment.feedback.application.SupervisedProjectQueryService;
import vn.edu.ptit.courseproject.assessment.submission.application.dto.SubmissionReceipt;
import vn.edu.ptit.courseproject.assessment.submission.support.SubmissionTestSupport;

import static vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport.*;

public abstract class FeedbackTestSupport extends SubmissionTestSupport {

    @Autowired protected FeedbackService feedbackService;
    @Autowired protected FeedbackQueryService feedbackQueryService;
    @Autowired protected SupervisedProjectQueryService supervisedProjectQueryService;

    protected SubmissionReceipt progressV1;
    protected SubmissionReceipt finalV1;

    @BeforeEach
    void seedSubmissionsAndRegistrations() throws IOException {
        jdbc.update("""
                insert into class_lecturers(class_id, lecturer_id, max_supervised_groups, is_active, created_at, updated_at)
                values (?, ?, 10, true, now(), now())
                on conflict do nothing
                """, CLASS_ID, OTHER_LECTURER_ID);

        jdbc.update("""
                insert into registrations(id, project_id, revision_no, topic_id, submitted_by, submitted_at,
                                          title_snapshot, description_snapshot, objectives_snapshot, scope_snapshot, created_at)
                values (1, ?, 1, 10, ?, '2026-10-06T00:00:00Z',
                        'Đề tài A bản 1', 'Mô tả ban đầu', 'Mục tiêu 1', 'Phạm vi 1', now())
                """, PROJECT_A_ID, SV1_ID);
        jdbc.update("""
                insert into review_decisions(id, registration_id, reviewer_id, decision, reason,
                                             decided_at, notified_at, resubmit_due_at, required_resend_duration, created_at)
                values (1, 1, ?, 'REVISION_REQUIRED', 'Cần làm rõ phạm vi',
                        '2026-10-07T00:00:00Z', '2026-10-07T00:00:00Z', '2026-10-12T00:00:00Z', interval '48 hours', now())
                """, COORD_ID);
        jdbc.update("""
                insert into registrations(id, project_id, revision_no, topic_id, submitted_by, submitted_at,
                                          title_snapshot, description_snapshot, objectives_snapshot, scope_snapshot, created_at)
                values (2, ?, 2, 10, ?, '2026-10-08T00:00:00Z',
                        'Đề tài A chính thức', 'Mô tả cập nhật', 'Mục tiêu 2', 'Phạm vi 2', now())
                """, PROJECT_A_ID, SV1_ID);
        jdbc.update("""
                insert into review_decisions(id, registration_id, reviewer_id, decision, reason, decided_at, created_at)
                values (2, 2, ?, 'APPROVED', 'Đạt yêu cầu', '2026-10-09T00:00:00Z', now())
                """, COORD_ID);

        as(SV1_ID);
        progressV1 = send(input(progressId, MilestoneType.PROGRESS, 1, 0, "fb-prog-1"), 11);
        finalV1 = send(input(finalId, MilestoneType.FINAL, 1, 0, "fb-final-1"), 12);
        as(ADVISOR_ID);
    }

    protected long replaceSupervisor(long projectId, long oldAssignmentId, long newLecturerId, long newAssignmentId, Instant at) {
        jdbc.update("update supervisor_assignments set ended_at = ?, reason = 'Thay GVHD', updated_at = now() where id = ?",
                Timestamp.from(at), oldAssignmentId);
        jdbc.update("""
                insert into supervisor_assignments(id, project_id, lecturer_id, assigned_by, started_at, created_at, updated_at)
                values (?, ?, ?, ?, ?, now(), now())
                """, newAssignmentId, projectId, newLecturerId, COORD_ID, Timestamp.from(at));
        return newAssignmentId;
    }

    protected void closeProject(long projectId, long assignmentId, String status, Instant at) {
        jdbc.update("update supervisor_assignments set ended_at = ?, updated_at = now() where id = ?",
                Timestamp.from(at), assignmentId);
        jdbc.update("update projects set status = ?, version = version + 1, updated_at = now() where id = ?",
                status, projectId);
    }

    protected void lockGrading(JdbcTemplate db, long projectId, long assignmentId, long finalSubmissionId,
                               Instant startedAt, Instant effectiveClosesAt, String sheetStatus) {
        Instant safeStarted = startedAt.isAfter(effectiveClosesAt) ? startedAt : effectiveClosesAt.plusSeconds(1);
        db.update("update projects set status = 'GRADING', version = version + 1, updated_at = now() where id = ?",
                projectId);
        db.update("""
                insert into grade_sheets(id, project_id, final_submission_id, grading_assignment_id,
                                         final_effective_closes_at, grading_started_at, status, version, created_at, updated_at)
                values (1, ?, ?, ?, ?, ?, 'DRAFT', 1, now(), now())
                """, projectId, finalSubmissionId, assignmentId,
                Timestamp.from(effectiveClosesAt), Timestamp.from(safeStarted));
        if (!"DRAFT".equals(sheetStatus)) {
            Instant finalizedAt = safeStarted.plusSeconds(10);
            long advisorId = db.queryForObject(
                    "select lecturer_id from supervisor_assignments where id = ?", Long.class, assignmentId);
            db.update("""
                    insert into grade_finalizations(id, grade_sheet_id, sequence_no, finalized_by, assignment_id, finalized_at, created_at)
                    values (1, 1, 1, ?, ?, ?, now())
                    """, advisorId, assignmentId, Timestamp.from(finalizedAt));
            if ("PUBLISHED".equals(sheetStatus)) {
                Instant publishedAt = finalizedAt.plusSeconds(10);
                db.update("""
                        update grade_sheets
                        set status = 'PUBLISHED', current_finalization_id = 1, finalized_at = ?,
                            published_finalization_id = 1, published_at = ?, published_by = ?, updated_at = now()
                        where id = 1
                        """, Timestamp.from(finalizedAt), Timestamp.from(publishedAt), ADMIN_ID);
            } else {
                db.update("""
                        update grade_sheets
                        set status = 'FINALIZED', current_finalization_id = 1, finalized_at = ?, updated_at = now()
                        where id = 1
                        """, Timestamp.from(finalizedAt));
            }
        }
    }
}
