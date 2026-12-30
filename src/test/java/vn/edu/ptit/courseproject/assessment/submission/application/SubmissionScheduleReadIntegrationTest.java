package vn.edu.ptit.courseproject.assessment.submission.application;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery;
import vn.edu.ptit.courseproject.assessment.submission.support.SubmissionTestSupport;
import static org.assertj.core.api.Assertions.*;
import static vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport.*;

@Import(SubmissionTestSupport.Dependencies.class)
class SubmissionScheduleReadIntegrationTest extends SubmissionTestSupport {
    @Autowired SubmissionHistoryService history;
    @Autowired MilestoneQuery schedules;

    @Test void countsReadsForOneAndTwentyMilestones() throws Exception {
        send(input(progressId, MilestoneType.PROGRESS, 1, 0, "stats"), 1);
        jdbc.update("delete from milestones where id=?", finalId);
        jdbc.execute("create extension if not exists pg_stat_statements");
        Runnable readHistory = () -> history.history(PROJECT_A_ID);
        Runnable readSummary = () -> query.getSubmissionSummary(PROJECT_A_ID);
        long historyReads = count(readHistory);
        long summaryReads = count(readSummary);
        jdbc.update("""
                insert into milestones(class_id,name,type,opens_at,due_at,closes_at,created_at,updated_at)
                select class_id,name||i,type,opens_at,due_at,closes_at,created_at,updated_at
                from milestones cross join generate_series(1,19) i where id=?
                """, progressId);
        assertThat(count(readHistory)).isEqualTo(historyReads);
        assertThat(count(readSummary)).isEqualTo(summaryReads);
        var rows = history.history(PROJECT_A_ID).milestones();
        assertThat(rows).hasSize(20);
        for (var row : rows) {
            assertThat(row.schedule()).isEqualTo(schedules.getEffectiveSchedule(PROJECT_A_ID, row.schedule().milestoneId()));
        }
        System.out.printf("SQL reads for 1 and 20 milestones: history=%d summary=%d%n", historyReads, summaryReads);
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
}
