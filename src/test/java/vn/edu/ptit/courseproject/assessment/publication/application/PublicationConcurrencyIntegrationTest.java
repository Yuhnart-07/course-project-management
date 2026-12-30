package vn.edu.ptit.courseproject.assessment.publication.application;

import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;
import vn.edu.ptit.courseproject.assessment.publication.support.PublicationTestSupport;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.support.security.TestSessions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport.*;

class PublicationConcurrencyIntegrationTest extends PublicationTestSupport {

    @Test
    void allowsExactlyOnePublishWhenTwoPublishRequestsRaceAt12_8() throws Exception {
        var outcome = runPair(
                () -> publicationService.publishGradeSheet(
                        PROJECT_A_ID, finalizationA1Id, ASSIGNMENT_A_ID, projectAVersion, sheetAVersion, "race-pub-1"),
                () -> publicationService.publishGradeSheet(
                        PROJECT_A_ID, finalizationA1Id, ASSIGNMENT_A_ID, projectAVersion, sheetAVersion, "race-pub-2"));

        assertThat(outcome.successCount()).isEqualTo(1);
        assertThat(outcome.conflictCount()).isEqualTo(1);
        assertThat(sheetStatus(PROJECT_A_ID)).isEqualTo("PUBLISHED");
        assertThat(projectStatus(PROJECT_A_ID)).isEqualTo(ProjectStatus.COMPLETED);
        assertThat(count("grade_returns")).isZero();
        assertThat(jdbc.queryForObject("select ended_at from supervisor_assignments where id = ?",
                java.sql.Timestamp.class, ASSIGNMENT_A_ID)).isNotNull();
        assertThat(jdbc.queryForObject("select count(*) from audit_logs where action = 'PUBLISH_GRADE_SHEET'",
                Integer.class)).isEqualTo(1);
    }

    @Test
    void allowsAtMostOneTransitionWhenPublishAndReturnRaceAt12_8() throws Exception {
        var outcome = runPair(
                () -> publicationService.publishGradeSheet(
                        PROJECT_A_ID, finalizationA1Id, ASSIGNMENT_A_ID, projectAVersion, sheetAVersion, "race-pr-pub"),
                () -> publicationService.returnGradeSheet(
                        PROJECT_A_ID, finalizationA1Id, projectAVersion, sheetAVersion, "Cạnh tranh trả lại", "race-pr-ret"));

        assertThat(outcome.successCount()).isEqualTo(1);
        assertThat(outcome.conflictCount()).isEqualTo(1);

        String finalSheet = sheetStatus(PROJECT_A_ID);
        ProjectStatus finalProject = projectStatus(PROJECT_A_ID);
        if ("PUBLISHED".equals(finalSheet)) {
            assertThat(finalProject).isEqualTo(ProjectStatus.COMPLETED);
            assertThat(count("grade_returns")).isZero();
            assertThat(jdbc.queryForObject("select ended_at from supervisor_assignments where id = ?",
                    java.sql.Timestamp.class, ASSIGNMENT_A_ID)).isNotNull();
        } else {
            assertThat(finalSheet).isEqualTo("DRAFT");
            assertThat(finalProject).isEqualTo(ProjectStatus.GRADING);
            assertThat(count("grade_returns")).isEqualTo(1);
            assertThat(jdbc.queryForObject("select ended_at from supervisor_assignments where id = ?",
                    java.sql.Timestamp.class, ASSIGNMENT_A_ID)).isNull();
        }
    }

    @Test
    void replaysIdempotentReturnAndPublishAndRejectsConflictingPayload() {
        var ret1 = publicationService.returnGradeSheet(
                PROJECT_A_ID, finalizationA1Id, projectAVersion, sheetAVersion, "Lý do chuẩn", "idem-ret");
        assertThat(ret1.replayed()).isFalse();
        int auditsAfterReturn = count("audit_logs");

        var retReplay = publicationService.returnGradeSheet(
                PROJECT_A_ID, finalizationA1Id, projectAVersion, sheetAVersion, "Lý do chuẩn", "idem-ret");
        assertThat(retReplay.replayed()).isTrue();
        assertThat(retReplay.finalizationId()).isEqualTo(finalizationA1Id);
        assertThat(retReplay.newProjectVersion()).isEqualTo(projectVersion(PROJECT_A_ID)).isPositive();
        assertThat(count("audit_logs")).isEqualTo(auditsAfterReturn);

        // Same key, different reason -> DUPLICATE_REQUEST_CONFLICT
        assertThatThrownBy(() -> publicationService.returnGradeSheet(
                PROJECT_A_ID, finalizationA1Id, projectAVersion, sheetAVersion, "Lý do khác", "idem-ret"))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.DUPLICATE_REQUEST_CONFLICT));

        // Publish idempotency
        as(ADVISOR_ID);
        var fin2 = gradingService.finalizeGradeSheet(PROJECT_A_ID, ASSIGNMENT_A_ID,
                projectVersion(PROJECT_A_ID), sheetVersion(PROJECT_A_ID), "fin-before-pub-idem");
        as(ADMIN_ID);
        var pub1 = publicationService.publishGradeSheet(
                PROJECT_A_ID, fin2.finalizationId(), ASSIGNMENT_A_ID,
                projectVersion(PROJECT_A_ID), fin2.sheetVersion(), "idem-pub");
        assertThat(pub1.replayed()).isFalse();
        int auditsAfterPub = count("audit_logs");

        var pubReplay = publicationService.publishGradeSheet(
                PROJECT_A_ID, fin2.finalizationId(), ASSIGNMENT_A_ID,
                projectVersion(PROJECT_A_ID), fin2.sheetVersion(), "idem-pub");
        assertThat(pubReplay.replayed()).isTrue();
        assertThat(pubReplay.finalizationId()).isEqualTo(fin2.finalizationId());
        assertThat(pubReplay.newProjectVersion()).isEqualTo(projectVersion(PROJECT_A_ID)).isPositive();
        assertThat(count("audit_logs")).isEqualTo(auditsAfterPub);

        // Same publish key, different finalizationId -> DUPLICATE_REQUEST_CONFLICT
        assertThatThrownBy(() -> publicationService.publishGradeSheet(
                PROJECT_A_ID, finalizationA1Id, ASSIGNMENT_A_ID,
                projectVersion(PROJECT_A_ID), fin2.sheetVersion(), "idem-pub"))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.DUPLICATE_REQUEST_CONFLICT));
    }

    private record RaceOutcome(int successCount, int conflictCount) {
    }

    private RaceOutcome runPair(Runnable first, Runnable second) throws Exception {
        CyclicBarrier barrier = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<Object>> futures = List.of(
                    pool.submit(() -> executeTask(barrier, first)),
                    pool.submit(() -> executeTask(barrier, second)));
            int ok = 0;
            int conflicts = 0;
            for (Future<Object> f : futures) {
                Object result = f.get();
                if ("OK".equals(result)) {
                    ok++;
                } else if (result instanceof ContractException ce && ce.code() == ErrorCode.VERSION_CONFLICT) {
                    conflicts++;
                } else {
                    throw new AssertionError("Unexpected race result: " + result);
                }
            }
            return new RaceOutcome(ok, conflicts);
        } finally {
            pool.shutdownNow();
        }
    }

    private static Object executeTask(CyclicBarrier barrier, Runnable task) throws Exception {
        SecurityContextHolder.setContext(TestSessions.forUser(ADMIN_ID));
        try {
            barrier.await();
            task.run();
            return "OK";
        } catch (ContractException ce) {
            return ce;
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
