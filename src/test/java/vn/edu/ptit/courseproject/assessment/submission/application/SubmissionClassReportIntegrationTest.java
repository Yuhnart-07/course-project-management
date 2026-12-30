package vn.edu.ptit.courseproject.assessment.submission.application;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneCounts;
import vn.edu.ptit.courseproject.assessment.submission.support.SubmissionTestSupport;
import vn.edu.ptit.courseproject.shared.pagination.ReportFilter;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus.*;
import static vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport.*;

@Import(SubmissionTestSupport.Dependencies.class)
class SubmissionClassReportIntegrationTest extends SubmissionTestSupport {
    @MockitoBean SubmissionProjectScope scope;

    @Test void countsReadsForTwoAndFortyProjects() {
        jdbc.execute("create extension if not exists pg_stat_statements");
        var two = List.of(
                new SubmissionProjectScope.Entry(PROJECT_A_ID, IN_PROGRESS, ASSIGNMENT_A_ID, true),
                new SubmissionProjectScope.Entry(PROJECT_B_ID, IN_PROGRESS, ASSIGNMENT_B_ID, true));
        version(PROJECT_A_ID, progressId, 1, false);
        version(PROJECT_B_ID, progressId, 1, true);
        extension(progressId, PROJECT_A_ID);
        extension(finalId, null);

        as(COORD_ID);
        when(scope.visibleProjects(eq(CLASS_ID), any())).thenReturn(two);
        long twoReads = count(() -> {
            var summary = query.getClassSubmissionSummary(CLASS_ID, new ReportFilter(null, null, null));
            assertThat(summary.byMilestone().get(progressId)).isEqualTo(new MilestoneCounts(2, 0, 1));
        });

        var forty = new ArrayList<>(two);
        for (int i = 0; i < 38; i++) {
            long topicId = 2000L + i;
            long groupId = 3000L + i;
            long projectId = 4000L + i;
            long assignmentId = 5000L + i;
            jdbc.update("insert into topics(id, class_id, title, description, max_groups, source, active, created_at, updated_at) values (?,?,?,'Mô tả',1,'CATALOG',true,now(),now())",
                    topicId, CLASS_ID, "Đề tài " + i);
            jdbc.update("insert into student_groups(id, class_id, name, leader_id, membership_locked_at, created_at, updated_at) values (?,?,?,?,'2026-10-05T00:00:00Z',now(),now())",
                    groupId, CLASS_ID, "Nhóm " + i, SV1_ID);
            jdbc.update("insert into projects(id, group_id, topic_id, status, version, created_at, updated_at) values (?,?,?,'IN_PROGRESS',1,now(),now())",
                    projectId, groupId, topicId);
            jdbc.update("insert into supervisor_assignments(id, project_id, lecturer_id, assigned_by, started_at, created_at, updated_at) values (?,?,?,?,'2026-10-21T00:00:00Z',now(),now())",
                    assignmentId, projectId, ADVISOR_ID, COORD_ID);
            version(projectId, progressId, 1, i % 2 == 0);
            if (i % 4 == 0) {
                extension(progressId, projectId);
            }
            forty.add(new SubmissionProjectScope.Entry(projectId, IN_PROGRESS, assignmentId, true));
        }
        when(scope.visibleProjects(eq(CLASS_ID), any())).thenReturn(forty);
        long fortyReads = count(() -> {
            var summary = query.getClassSubmissionSummary(CLASS_ID, new ReportFilter(null, null, null));
            assertThat(summary.byMilestone().get(progressId).submittedCount()).isEqualTo(40);
        });
        assertThat(fortyReads).isEqualTo(twoReads);
        System.out.printf("SQL reads for 2 and 40 projects: classSummary=%d%n", twoReads);
    }

    private long count(Runnable action) {
        jdbc.execute("select pg_stat_statements_reset()");
        action.run();
        return jdbc.queryForObject("""
                select coalesce(sum(calls),0) from pg_stat_statements
                where dbid=(select oid from pg_database where datname=current_database())
                  and query ilike 'select %' and query not ilike '%pg_stat_statements%'
                """, Long.class);
    }

    private void extension(long milestoneId, Long projectId) {
        jdbc.update("""
                insert into milestone_extensions(milestone_id, project_id, kind, due_before, due_after,
                    closes_before, closes_after, changed_by, changed_at, reason, created_at)
                values (?, ?, 'ON_TIME', now() + interval '1 hour', now() + interval '2 hours',
                    now() + interval '2 hours', now() + interval '3 hours', ?, now(), 'Gia hạn đo SQL', now())
                """, milestoneId, projectId, COORD_ID);
    }

    @Test void countsLatestPerEligibleProjectIncludingTerminalProjects() {
        as(COORD_ID);
        when(scope.visibleProjects(eq(CLASS_ID), any())).thenReturn(List.of(
                new SubmissionProjectScope.Entry(PROJECT_A_ID, NOT_COMPLETED, ASSIGNMENT_A_ID, true),
                new SubmissionProjectScope.Entry(PROJECT_B_ID, IN_PROGRESS, ASSIGNMENT_B_ID, true),
                new SubmissionProjectScope.Entry(PROJECT_C_ID, GRADING, ASSIGNMENT_C_ID, true),
                new SubmissionProjectScope.Entry(990L, DRAFT, null, false),
                new SubmissionProjectScope.Entry(991L, NOT_COMPLETED, null, false)));
        version(PROJECT_B_ID, progressId, 1, true);
        version(PROJECT_B_ID, progressId, 2, false);
        version(PROJECT_B_ID, finalId, 1, true);
        version(PROJECT_C_ID, progressId, 1, true);
        version(PROJECT_C_ID, finalId, 1, true);
        var all = query.getClassSubmissionSummary(CLASS_ID, new ReportFilter(null, null, null));
        assertThat(all.byMilestone()).containsEntry(progressId, new MilestoneCounts(2,1,1))
                .containsEntry(finalId, new MilestoneCounts(2,1,2));
        assertThat(all.missingCount()).isEqualTo(2);
        assertThat(all.lateCount()).isEqualTo(3);
        assertTotals(ASSIGNMENT_A_ID, 2, 0);
        assertTotals(ASSIGNMENT_B_ID, 0, 1);
        assertTotals(ASSIGNMENT_C_ID, 0, 2);
        for (var invalid : List.of(new ReportFilter("UNKNOWN", null, null), new ReportFilter(null, -1L, null),
                new ReportFilter(null, null, -1L))) {
            assertThatThrownBy(() -> query.getClassSubmissionSummary(CLASS_ID, invalid))
                    .isInstanceOf(vn.edu.ptit.courseproject.shared.exception.ContractException.class);
        }
        var empty = query.getClassSubmissionSummary(CLASS_ID, new ReportFilter("DRAFT", null, null));
        assertThat(empty.missingCount()).isZero();
        assertThat(empty.lateCount()).isZero();
    }

    private void assertTotals(long assignment, long missing, long late) {
        var result = query.getClassSubmissionSummary(CLASS_ID, new ReportFilter(null, null, assignment));
        assertThat(result.missingCount()).isEqualTo(missing);
        assertThat(result.lateCount()).isEqualTo(late);
    }

    private void version(long project, long milestone, int version, boolean late) {
        jdbc.update("""
                insert into submissions(project_id,milestone_id,version_no,submitted_by,submitted_at,is_late,
                    description,original_filename,storage_key,media_type,size_bytes,checksum_sha256,
                    effective_opens_at,effective_due_at,effective_closes_at,created_at)
                values(?,?,?,?,now(),?,'','report.zip',gen_random_uuid()::text,'application/zip',1,repeat('a',64),
                    now()-interval '1 day',case when ? then now()-interval '1 hour' else now() end,
                    now()+interval '1 hour',now())
                """, project, milestone, version, SV1_ID, late, late);
    }
}
