package vn.edu.ptit.courseproject.assessment.submission.application;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.submission.support.SubmissionTestSupport;
import vn.edu.ptit.courseproject.shared.exception.*;
import static org.assertj.core.api.Assertions.*;
import static vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport.*;

import java.util.concurrent.*;

@org.springframework.context.annotation.Import(SubmissionTestSupport.Dependencies.class)
class SubmissionRaceIntegrationTest extends SubmissionTestSupport {
    @Test void concurrentRetryReturnsOneReceiptAndAStaleNewKeyConflicts() throws Exception {
        var input = input(progressId, MilestoneType.PROGRESS, 1, 0, "same");
        var start = new CyclicBarrier(2);
        var pool = Executors.newFixedThreadPool(2);
        try {
            Callable<Object> submit = () -> {
                as(SV1_ID);
                start.await(10, TimeUnit.SECONDS);
                return send(input, 1);
            };
            var first = pool.submit(submit);
            var second = pool.submit(submit);
            assertThat(first.get(30, TimeUnit.SECONDS)).isEqualTo(second.get(30, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
        assertThat(rows("submissions")).isEqualTo(1);
        assertThatThrownBy(() -> send(input(progressId, MilestoneType.PROGRESS, 1, 0, "stale"), 2))
                .isInstanceOfSatisfying(ContractException.class,
                        error -> assertThat(error.code()).isEqualTo(ErrorCode.VERSION_CONFLICT));
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(ints = {0, 1})
    void twoMembersUsingDifferentKeysCannotBothAdvanceSameVersion(int base) throws Exception {
        jdbc.update("update group_members set group_id=? where student_id=?", GROUP_A_ID, SV2_ID);
        var start = new CyclicBarrier(2);
        if (base == 1) send(input(progressId, MilestoneType.PROGRESS, 1, 0, "base"), 1);
        var firstInput = input(progressId, MilestoneType.PROGRESS, 1, base, "first-member");
        var secondInput = input(progressId, MilestoneType.PROGRESS, 1, base, "second-member");
        var pool = Executors.newFixedThreadPool(2);
        try {
            var first = pool.submit(() -> {
                as(SV1_ID);
                start.await(10, TimeUnit.SECONDS);
                return sendOrConflict(firstInput);
            });
            var second = pool.submit(() -> {
                as(SV2_ID);
                start.await(10, TimeUnit.SECONDS);
                return sendOrConflict(secondInput);
            });
            assertThat(java.util.List.of(first.get(30, TimeUnit.SECONDS), second.get(30, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder("accepted", ErrorCode.VERSION_CONFLICT.name());
        } finally {
            pool.shutdownNow();
        }
        assertThat(rows("submissions")).isEqualTo(base + 1);
        assertThat(rows("request_deduplications")).isEqualTo(base + 1);
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {"close", "extend", "finish", "replace"})
    void waitingWriterReadsCommittedDecisionAndCurrentClock(String decision) throws Exception {
        var pool = Executors.newSingleThreadExecutor();
        try (var owner = jdbc.getDataSource().getConnection(); var statement = owner.createStatement()) {
            owner.setAutoCommit(false);
            int pid;
            try (var locked = statement.executeQuery("select pg_backend_pid() from course_classes where id=" + CLASS_ID + " for update")) {
                assertThat(locked.next()).isTrue();
                pid = locked.getInt(1);
            }
            var waiting = pool.submit(() -> {
                as(SV1_ID);
                return sendOrConflict(input(progressId, MilestoneType.PROGRESS, 1, 0, "wait"));
            });
            long limit = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
            boolean blocked;
            do {
                blocked = jdbc.queryForObject("select exists(select from pg_stat_activity where ? = any(pg_blocking_pids(pid)))",
                        Boolean.class, pid);
                if (!blocked) Thread.sleep(20);
            } while (!blocked && System.nanoTime() < limit);
            assertThat(blocked).isTrue();
            control.now = FIXED_NOW.plusSeconds(7201);
            switch (decision) {
                case "extend" -> statement.executeUpdate("update milestones set closes_at=closes_at+interval '1 day' where id=" + progressId);
                case "finish" -> statement.executeUpdate("update projects set status='NOT_COMPLETED' where id=" + PROJECT_A_ID);
                case "replace" -> {
                    statement.executeUpdate("update supervisor_assignments set ended_at=now() where id=" + ASSIGNMENT_A_ID);
                    statement.executeUpdate("insert into supervisor_assignments(project_id,lecturer_id,assigned_by,started_at,created_at,updated_at) select project_id,lecturer_id,assigned_by,now(),now(),now() from supervisor_assignments where id=" + ASSIGNMENT_A_ID);
                }
                default -> { }
            }
            owner.commit();
            String expected = switch (decision) {
                case "extend" -> "accepted";
                case "finish" -> ErrorCode.INVALID_STATE.name();
                case "replace" -> ErrorCode.VERSION_CONFLICT.name();
                default -> ErrorCode.DEADLINE_VIOLATION.name();
            };
            assertThat(waiting.get(10, TimeUnit.SECONDS)).isEqualTo(expected);
            assertThat(rows("submissions")).isEqualTo(decision.equals("extend") ? 1 : 0);
        } finally {
            pool.shutdownNow();
        }
    }

    private String sendOrConflict(
            vn.edu.ptit.courseproject.assessment.submission.application.dto.SubmissionInput input) throws Exception {
        try {
            send(input, 1);
            return "accepted";
        } catch (ContractException failure) {
            return failure.code().name();
        }
    }
}
