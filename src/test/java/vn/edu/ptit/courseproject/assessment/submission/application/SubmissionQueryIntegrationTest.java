package vn.edu.ptit.courseproject.assessment.submission.application;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.submission.support.SubmissionTestSupport;
import vn.edu.ptit.courseproject.shared.exception.*;
import static org.assertj.core.api.Assertions.*;
import static vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport.*;

import vn.edu.ptit.courseproject.shared.pagination.ReportFilter;

@org.springframework.context.annotation.Import(SubmissionTestSupport.Dependencies.class)
class SubmissionQueryIntegrationTest extends SubmissionTestSupport {
    @Test void reportsLatestVersionAndCountsEveryEligibleProjectEvenWithoutSubmissions() throws Exception {
        send(input(progressId, MilestoneType.PROGRESS, 1, 0, "progress"), 1);
        control.now = FIXED_NOW.plusSeconds(4000);
        send(input(progressId, MilestoneType.PROGRESS, 1, 1, "late"), 2);
        var summary = query.getSubmissionSummary(PROJECT_A_ID);
        assertThat(summary.latestVersions()).containsEntry(progressId, 2).doesNotContainKey(finalId);
        assertThat(summary.classifications()).containsEntry(progressId, true);
        as(COORD_ID);
        var report = query.getClassSubmissionSummary(CLASS_ID, new ReportFilter(null, null, null));
        assertThat(report.missingCount()).isEqualTo(3);
        assertThat(report.lateCount()).isEqualTo(1);
        var onlySecond = query.getClassSubmissionSummary(CLASS_ID,
                new ReportFilter("IN_PROGRESS", progressId, ASSIGNMENT_B_ID));
        assertThat(onlySecond.missingCount()).isEqualTo(1);
        assertThat(onlySecond.lateCount()).isZero();
        assertThat(query.getFinalSubmissionEvidence(PROJECT_A_ID).finalSubmissionId()).isNull();
        as(SV1_ID);
        assertThatThrownBy(() -> query.getClassSubmissionSummary(CLASS_ID, new ReportFilter(null, null, null)))
                .isInstanceOfSatisfying(ContractException.class,
                        error -> assertThat(error.code()).isEqualTo(ErrorCode.ACCESS_DENIED));
    }

    @Test void finalEvidenceIncludesAnAcceptedSubmissionExactlyAtClose() throws Exception {
        control.now = FIXED_NOW.plusSeconds(10800);
        var receipt = send(input(finalId, MilestoneType.FINAL, 1, 0, "close"), 1);
        as(COORD_ID);
        var evidence = query.getFinalSubmissionEvidence(PROJECT_A_ID);
        assertThat(evidence.finalSubmissionId()).isEqualTo(receipt.submissionId());
        assertThat(evidence.effectiveClose()).isEqualTo(control.now);
    }

    @Test void locksEvidenceAtLastAcceptedFinalAndReplaysItAfterGradingStarts() throws Exception {
        send(input(finalId, MilestoneType.FINAL, 1, 0, "first-final"), 1);
        control.now = FIXED_NOW.plusSeconds(10800);
        var confirmed = input(finalId, MilestoneType.FINAL, 2, 1, "boundary");
        var latest = send(confirmed, 2);
        jdbc.update("""
                insert into grade_sheets(project_id,final_submission_id,grading_assignment_id,final_effective_closes_at,
                  grading_started_at,created_at,updated_at) values(?,?,?, ?, ?,now(),now())
                """, PROJECT_A_ID, latest.submissionId(), ASSIGNMENT_A_ID, java.sql.Timestamp.from(control.now),
                java.sql.Timestamp.from(control.now.plusSeconds(1)));
        jdbc.update("update milestones set closes_at=closes_at+interval '1 day' where id=?", finalId);
        assertThat(send(confirmed, 2)).isEqualTo(latest);
        assertThatThrownBy(() -> send(input(finalId, MilestoneType.FINAL, 2, 2, "after-lock"), 3))
                .isInstanceOfSatisfying(ContractException.class, ex -> assertThat(ex.code()).isEqualTo(ErrorCode.INVALID_STATE));
        as(COORD_ID);
        var evidence = query.getFinalSubmissionEvidence(PROJECT_A_ID);
        assertThat(evidence.gradingLocked()).isTrue();
        assertThat(evidence.effectiveClose()).isEqualTo(control.now);
        assertThat(evidence.finalSubmissionId()).isEqualTo(latest.submissionId());
    }

    @Test void missingFinalMilestoneIsAConfigurationError() {
        as(COORD_ID);
        jdbc.update("delete from milestones where id=?", finalId);
        assertThatThrownBy(() -> query.getFinalSubmissionEvidence(PROJECT_A_ID))
                .isInstanceOfSatisfying(ContractException.class,
                        error -> assertThat(error.code()).isEqualTo(ErrorCode.INVALID_STATE));
    }
}
