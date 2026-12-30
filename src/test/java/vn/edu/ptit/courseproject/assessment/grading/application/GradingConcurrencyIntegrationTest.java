package vn.edu.ptit.courseproject.assessment.grading.application;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.FinalizationReceipt;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.GradeEntryInput;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.GradingStartReceipt;
import vn.edu.ptit.courseproject.assessment.grading.support.GradingTestSupport;
import vn.edu.ptit.courseproject.assessment.submission.application.dto.SubmissionInput;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.support.SubmissionFiles;
import vn.edu.ptit.courseproject.support.security.TestSessions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport.*;

import org.springframework.context.annotation.Import;
import vn.edu.ptit.courseproject.assessment.grading.support.GradingTestDependencies;
import vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport;

@Import({MilestoneTestSupport.class, GradingTestDependencies.class})
class GradingConcurrencyIntegrationTest extends GradingTestSupport {

    @Autowired
    private TransactionTemplate tx;

    @Test
    void deduplicatesSequentialAndConcurrentStartAndFinalizeRequests() throws Exception {
        int pVer = projectVersion(PROJECT_A_ID);
        // Sequential replay & conflict for BEGIN_GRADING
        GradingStartReceipt s1 = gradingService.beginGrading(PROJECT_A_ID, ASSIGNMENT_A_ID, pVer, "dup-start");
        GradingStartReceipt s2 = gradingService.beginGrading(PROJECT_A_ID, ASSIGNMENT_A_ID, pVer, "dup-start");
        assertThat(s2.replayed()).isTrue();
        assertThat(s2.sheetId()).isEqualTo(s1.sheetId());
        assertThatThrownBy(() -> gradingService.beginGrading(PROJECT_A_ID, ASSIGNMENT_A_ID, pVer + 1, "dup-start"))
                .isInstanceOfSatisfying(ContractException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.DUPLICATE_REQUEST_CONFLICT));

        var draft = gradingService.saveDraft(PROJECT_A_ID, ASSIGNMENT_A_ID, 0, List.of(
                new GradeEntryInput(SV1_ID, progressCriterionId, "8", null, false),
                new GradeEntryInput(SV1_ID, productCriterionId, "9", null, false),
                new GradeEntryInput(SV1_ID, reportCriterionId, "7", null, false),
                new GradeEntryInput(SV2_ID, progressCriterionId, "8", null, false),
                new GradeEntryInput(SV2_ID, productCriterionId, "8", null, false),
                new GradeEntryInput(SV2_ID, reportCriterionId, "8", null, false)));

        // Concurrent replay for FINALIZE_GRADE with same key -> exactly 1 finalization row
        var pool = Executors.newFixedThreadPool(2);
        var start = new CountDownLatch(1);
        try {
            Future<FinalizationReceipt> f1 = pool.submit(() -> {
                SecurityContextHolder.setContext(TestSessions.forUser(ADVISOR_ID));
                try {
                    start.await(5, TimeUnit.SECONDS);
                    return gradingService.finalizeGradeSheet(
                            PROJECT_A_ID, ASSIGNMENT_A_ID, s1.projectVersion(), draft.newVersion(), "dup-fin");
                } finally {
                    SecurityContextHolder.clearContext();
                }
            });
            Future<FinalizationReceipt> f2 = pool.submit(() -> {
                SecurityContextHolder.setContext(TestSessions.forUser(ADVISOR_ID));
                try {
                    start.await(5, TimeUnit.SECONDS);
                    return gradingService.finalizeGradeSheet(
                            PROJECT_A_ID, ASSIGNMENT_A_ID, s1.projectVersion(), draft.newVersion(), "dup-fin");
                } finally {
                    SecurityContextHolder.clearContext();
                }
            });
            start.countDown();
            FinalizationReceipt r1 = f1.get(15, TimeUnit.SECONDS);
            FinalizationReceipt r2 = f2.get(15, TimeUnit.SECONDS);
            assertThat(r1.finalizationId()).isEqualTo(r2.finalizationId());
            assertThat(count("grade_finalizations")).isEqualTo(1);
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void serializesStartGradingAgainstNormalSupervisorReplacement() throws Exception {
        // AT06.2: If coordinator locks class/assignment first and replaces supervisor, old supervisor loses access.
        int pVer = projectVersion(PROJECT_A_ID);
        var locked = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(2);
        var result = new AtomicReference<Throwable>();
        try {
            Future<?> replacer = pool.submit(() -> tx.executeWithoutResult(status -> {
                jdbc.queryForObject("select id from course_classes where id = ? for update", Long.class, CLASS_ID);
                locked.countDown();
                await(release);
                replaceAssignment(PROJECT_A_ID, ASSIGNMENT_A_ID, OTHER_LECTURER_ID, 600L, control.now);
            }));
            assertThat(locked.await(5, TimeUnit.SECONDS)).isTrue();

            Future<?> starter = pool.submit(() -> {
                SecurityContextHolder.setContext(TestSessions.forUser(ADVISOR_ID));
                try {
                    gradingService.beginGrading(PROJECT_A_ID, ASSIGNMENT_A_ID, pVer, "race-start");
                } catch (Throwable ex) {
                    result.set(ex);
                } finally {
                    SecurityContextHolder.clearContext();
                }
            });
            Thread.sleep(150);
            release.countDown();
            replacer.get(15, TimeUnit.SECONDS);
            starter.get(15, TimeUnit.SECONDS);

            assertThat(result.get()).isInstanceOfSatisfying(ContractException.class,
                    ex -> assertThat(ex.code()).isEqualTo(ErrorCode.ACCESS_DENIED));
            assertThat(count("grade_sheets")).isEqualTo(1); // Only seed PROJECT_C
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void serializesDraftSaveAgainstSpecialHandoverTransfer() throws Exception {
        var started = gradingService.beginGrading(
                PROJECT_A_ID, ASSIGNMENT_A_ID, projectVersion(PROJECT_A_ID), "race-ho-start");
        var locked = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(2);
        var draftError = new AtomicReference<Throwable>();
        try {
            Future<?> transfer = pool.submit(() -> tx.executeWithoutResult(status -> {
                jdbc.queryForObject("select id from course_classes where id = ? for update", Long.class, CLASS_ID);
                locked.countDown();
                await(release);
                long newAssign = replaceAssignment(
                        PROJECT_A_ID, ASSIGNMENT_A_ID, OTHER_LECTURER_ID, 601L, control.now);
                SecurityContextHolder.setContext(TestSessions.forUser(COORD_ID));
                try {
                    gradingAssignmentCommand.transferGradingResponsibility(
                            PROJECT_A_ID, ASSIGNMENT_A_ID, newAssign, 0, "Thay khẩn cấp");
                } finally {
                    SecurityContextHolder.clearContext();
                }
            }));
            assertThat(locked.await(5, TimeUnit.SECONDS)).isTrue();

            Future<?> saver = pool.submit(() -> {
                SecurityContextHolder.setContext(TestSessions.forUser(ADVISOR_ID));
                try {
                    gradingService.saveDraft(PROJECT_A_ID, ASSIGNMENT_A_ID, 0, List.of(
                            new GradeEntryInput(SV1_ID, progressCriterionId, "9.00", null, false)));
                } catch (Throwable ex) {
                    draftError.set(ex);
                } finally {
                    SecurityContextHolder.clearContext();
                }
            });
            Thread.sleep(150);
            release.countDown();
            transfer.get(15, TimeUnit.SECONDS);
            saver.get(15, TimeUnit.SECONDS);

            assertThat(draftError.get()).isInstanceOfSatisfying(ContractException.class,
                    ex -> assertThat(ex.code()).isEqualTo(ErrorCode.ACCESS_DENIED));
            assertThat(count("grade_items")).isZero();
            assertThat(jdbc.queryForObject("select review_required from grade_sheets where id = ?",
                    Boolean.class, started.sheetId())).isTrue();
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void serializesLateSubmissionAgainstStartGrading() throws Exception {
        var locked = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(2);
        var submitError = new AtomicReference<Throwable>();
        try {
            Future<?> starter = pool.submit(() -> tx.executeWithoutResult(status -> {
                jdbc.queryForObject("select id from course_classes where id = ? for update", Long.class, CLASS_ID);
                locked.countDown();
                await(release);
                SecurityContextHolder.setContext(TestSessions.forUser(ADVISOR_ID));
                try {
                    gradingService.beginGrading(PROJECT_A_ID, ASSIGNMENT_A_ID,
                            projectVersion(PROJECT_A_ID), "race-lock-vs-sub");
                } finally {
                    SecurityContextHolder.clearContext();
                }
            }));
            assertThat(locked.await(5, TimeUnit.SECONDS)).isTrue();

            Future<?> lateSubmit = pool.submit(() -> {
                SecurityContextHolder.setContext(TestSessions.forUser(SV1_ID));
                try {
                    submissionService.submit(
                            new SubmissionInput(PROJECT_A_ID, finalId, MilestoneType.FINAL, ASSIGNMENT_A_ID,
                                    projectVersion(PROJECT_A_ID), 1,
                                    "v2." + UUID.nameUUIDFromBytes("race-late-sub".getBytes(StandardCharsets.UTF_8)),
                                    "", null, "late.zip", "application/zip"),
                            new ByteArrayInputStream(SubmissionFiles.zip(1024, 9)));
                } catch (Throwable ex) {
                    submitError.set(ex);
                } finally {
                    SecurityContextHolder.clearContext();
                }
            });
            Thread.sleep(150);
            release.countDown();
            starter.get(15, TimeUnit.SECONDS);
            lateSubmit.get(15, TimeUnit.SECONDS);

            assertThat(submitError.get()).isInstanceOf(ContractException.class);
        } finally {
            pool.shutdownNow();
        }
    }

    private static void await(CountDownLatch latch) {
        try {
            latch.await(5, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
