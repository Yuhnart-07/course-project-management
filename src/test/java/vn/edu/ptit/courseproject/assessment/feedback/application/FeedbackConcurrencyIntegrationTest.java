package vn.edu.ptit.courseproject.assessment.feedback.application;

import java.sql.Timestamp;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.ptit.courseproject.assessment.feedback.application.dto.FeedbackInput;
import vn.edu.ptit.courseproject.assessment.feedback.application.dto.FeedbackReceipt;
import vn.edu.ptit.courseproject.assessment.milestone.domain.ExtensionKind;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.MilestoneExtensionInput;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.support.security.TestSessions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport.*;

class FeedbackConcurrencyIntegrationTest extends vn.edu.ptit.courseproject.assessment.feedback.support.FeedbackTestSupport {

    @Autowired PlatformTransactionManager txManager;

    @Test
    void sequentialAndConcurrentReplayReturnSingleReceiptAndRejectMismatchedPayload() throws Exception {
        as(ADVISOR_ID);
        FeedbackInput payload = new FeedbackInput(
                PROJECT_A_ID, progressV1.submissionId(), ASSIGNMENT_A_ID, "idem-seq", "Nội dung duy nhất");
        FeedbackReceipt first = feedbackService.addFeedback(payload);
        assertThat(first.replayed()).isFalse();

        // Gửi lặp tuần tự sau khi mốc đã đóng vẫn trả kết quả cũ nếu còn quyền
        control.now = FIXED_NOW.plusSeconds(7500);
        FeedbackReceipt replay = feedbackService.addFeedback(payload);
        assertThat(replay.replayed()).isTrue();
        assertThat(replay.feedbackId()).isEqualTo(first.feedbackId());
        assertThat(rows("feedbacks")).isEqualTo(1);

        // Cùng khóa nhưng khác nội dung -> DUPLICATE_REQUEST_CONFLICT
        assertThatThrownBy(() -> feedbackService.addFeedback(new FeedbackInput(
                PROJECT_A_ID, progressV1.submissionId(), ASSIGNMENT_A_ID, "idem-seq", "Nội dung khác")))
                .isInstanceOf(ContractException.class)
                .extracting(e -> ((ContractException) e).code())
                .isEqualTo(ErrorCode.DUPLICATE_REQUEST_CONFLICT);

        // Mất quyền trước khi replay -> ACCESS_DENIED
        replaceSupervisor(PROJECT_A_ID, ASSIGNMENT_A_ID, OTHER_LECTURER_ID, 498L, FIXED_NOW.plusSeconds(50));
        assertThatThrownBy(() -> feedbackService.addFeedback(payload))
                .isInstanceOf(ContractException.class)
                .extracting(e -> ((ContractException) e).code())
                .isEqualTo(ErrorCode.ACCESS_DENIED);

        // Khôi phục phân công mới cho OTHER_LECTURER_ID và thử 2 luồng đồng thời cùng requestKey
        control.now = FIXED_NOW.plusSeconds(100);
        var pool = Executors.newFixedThreadPool(2);
        try {
            var start = new CountDownLatch(1);
            Callable<FeedbackReceipt> task = () -> {
                SecurityContextHolder.setContext(TestSessions.forUser(OTHER_LECTURER_ID));
                try {
                    start.await(5, TimeUnit.SECONDS);
                    return feedbackService.addFeedback(new FeedbackInput(
                            PROJECT_A_ID, progressV1.submissionId(), 498L, "idem-race", "Đồng thời cùng khóa"));
                } finally {
                    SecurityContextHolder.clearContext();
                }
            };
            Future<FeedbackReceipt> f1 = pool.submit(task);
            Future<FeedbackReceipt> f2 = pool.submit(task);
            start.countDown();

            FeedbackReceipt r1 = f1.get(15, TimeUnit.SECONDS);
            FeedbackReceipt r2 = f2.get(15, TimeUnit.SECONDS);
            assertThat(r1.feedbackId()).isEqualTo(r2.feedbackId());
            assertThat(List.of(r1.replayed(), r2.replayed())).containsExactlyInAnyOrder(false, true);
            assertThat(rows("feedbacks")).isEqualTo(2);
            assertThat(jdbc.queryForObject(
                    "select count(*) from audit_logs where action = 'FEEDBACK'", Integer.class)).isEqualTo(2);
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void rejectsStaleAssignmentIdEvenWhenSameLecturerIsReassignedBack() {
        as(ADVISOR_ID);
        FeedbackInput original = new FeedbackInput(
                PROJECT_A_ID, progressV1.submissionId(), ASSIGNMENT_A_ID, "keep-replay", "Nhận xét trước thay đổi");
        FeedbackReceipt first = feedbackService.addFeedback(original);

        // Thay ADVISOR -> OTHER -> ADVISOR (assignment mới = 502)
        replaceSupervisor(PROJECT_A_ID, ASSIGNMENT_A_ID, OTHER_LECTURER_ID, 501L, FIXED_NOW.plusSeconds(10));
        replaceSupervisor(PROJECT_A_ID, 501L, ADVISOR_ID, 502L, FIXED_NOW.plusSeconds(20));

        as(ADVISOR_ID);
        // Gửi lặp đúng yêu cầu cũ vẫn trả bản cũ dù assignmentId cũ
        FeedbackReceipt replayed = feedbackService.addFeedback(original);
        assertThat(replayed.replayed()).isTrue();
        assertThat(replayed.feedbackId()).isEqualTo(first.feedbackId());

        // Yêu cầu mới mang assignmentId cũ bị chặn VERSION_CONFLICT
        assertThatThrownBy(() -> feedbackService.addFeedback(new FeedbackInput(
                PROJECT_A_ID, progressV1.submissionId(), ASSIGNMENT_A_ID, "stale-assign", "Dùng phân công cũ")))
                .isInstanceOf(ContractException.class)
                .extracting(e -> ((ContractException) e).code())
                .isEqualTo(ErrorCode.VERSION_CONFLICT);

        // Dùng đúng phân công hiện hành 502 -> thành công
        FeedbackReceipt ok = feedbackService.addFeedback(new FeedbackInput(
                PROJECT_A_ID, progressV1.submissionId(), 502L, "fresh-assign", "Dùng phân công mới"));
        assertThat(ok.feedbackId()).isPositive();
    }

    @Test
    void blocksFeedbackOnClassLockUntilSupervisorReplacementCommitsThenDenies() throws Exception {
        int before = rows("feedbacks");
        var tx = new TransactionTemplate(txManager);
        var locked = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(2);
        try {
            Future<?> blocker = pool.submit(() -> tx.executeWithoutResult(status -> {
                jdbc.queryForObject("select id from course_classes where id = ? for update", Long.class, CLASS_ID);
                locked.countDown();
                awaitQuietly(release);
                replaceSupervisor(PROJECT_A_ID, ASSIGNMENT_A_ID, OTHER_LECTURER_ID, 601L, FIXED_NOW.plusSeconds(10));
            }));
            assertThat(locked.await(5, TimeUnit.SECONDS)).isTrue();

            Future<Throwable> writer = pool.submit(() -> {
                SecurityContextHolder.setContext(TestSessions.forUser(ADVISOR_ID));
                try {
                    feedbackService.addFeedback(new FeedbackInput(
                            PROJECT_A_ID, progressV1.submissionId(), ASSIGNMENT_A_ID, "race-replace", "Bị thay giữa chừng"));
                    return null;
                } catch (Throwable t) {
                    return t;
                } finally {
                    SecurityContextHolder.clearContext();
                }
            });

            waitForLockWaiter();
            release.countDown();
            blocker.get(10, TimeUnit.SECONDS);

            Throwable err = writer.get(10, TimeUnit.SECONDS);
            assertThat(err).isInstanceOf(ContractException.class);
            assertThat(((ContractException) err).code()).isEqualTo(ErrorCode.ACCESS_DENIED);
            assertThat(rows("feedbacks")).isEqualTo(before);
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void blocksFeedbackOnClassLockUntilGradingLockCommitsThenRejectsInvalidState() throws Exception {
        int before = rows("feedbacks");
        var tx = new TransactionTemplate(txManager);
        var locked = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(2);
        try {
            Future<?> blocker = pool.submit(() -> tx.executeWithoutResult(status -> {
                jdbc.queryForObject("select id from course_classes where id = ? for update", Long.class, CLASS_ID);
                locked.countDown();
                awaitQuietly(release);
                lockGrading(jdbc, PROJECT_A_ID, ASSIGNMENT_A_ID, finalV1.submissionId(),
                        FIXED_NOW.plusSeconds(10801), FIXED_NOW.plusSeconds(10800), "DRAFT");
            }));
            assertThat(locked.await(5, TimeUnit.SECONDS)).isTrue();

            Future<Throwable> writer = pool.submit(() -> {
                SecurityContextHolder.setContext(TestSessions.forUser(ADVISOR_ID));
                try {
                    feedbackService.addFeedback(new FeedbackInput(
                            PROJECT_A_ID, progressV1.submissionId(), ASSIGNMENT_A_ID, "race-grade-lock", "Sau khóa chấm"));
                    return null;
                } catch (Throwable t) {
                    return t;
                } finally {
                    SecurityContextHolder.clearContext();
                }
            });

            waitForLockWaiter();
            release.countDown();
            blocker.get(10, TimeUnit.SECONDS);

            Throwable err = writer.get(10, TimeUnit.SECONDS);
            assertThat(err).isInstanceOf(ContractException.class);
            assertThat(((ContractException) err).code()).isEqualTo(ErrorCode.INVALID_STATE);
            assertThat(rows("feedbacks")).isEqualTo(before);
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void blocksFeedbackOnClassLockUntilExtensionCommitsThenSucceedsWithNewSchedule() throws Exception {
        control.now = FIXED_NOW.plusSeconds(7205);
        int before = rows("feedbacks");
        var tx = new TransactionTemplate(txManager);
        var locked = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(2);
        try {
            Future<?> blocker = pool.submit(() -> tx.executeWithoutResult(status -> {
                SecurityContextHolder.setContext(TestSessions.forUser(COORD_ID));
                try {
                    jdbc.queryForObject("select id from course_classes where id = ? for update", Long.class, CLASS_ID);
                    locked.countDown();
                    awaitQuietly(release);
                    milestoneService.extendMilestone(CLASS_ID, progressId, new MilestoneExtensionInput(
                            PROJECT_A_ID, ExtensionKind.LATE_WINDOW, null, FIXED_NOW.plusSeconds(8000),
                            "Gia hạn song song", false));
                } finally {
                    SecurityContextHolder.clearContext();
                }
            }));
            assertThat(locked.await(5, TimeUnit.SECONDS)).isTrue();

            Future<FeedbackReceipt> writer = pool.submit(() -> {
                SecurityContextHolder.setContext(TestSessions.forUser(ADVISOR_ID));
                try {
                    return feedbackService.addFeedback(new FeedbackInput(
                            PROJECT_A_ID, progressV1.submissionId(), ASSIGNMENT_A_ID, "race-ext-real",
                            "Ghi sau khi gia hạn commit"));
                } finally {
                    SecurityContextHolder.clearContext();
                }
            });

            waitForLockWaiter();
            release.countDown();
            blocker.get(10, TimeUnit.SECONDS);

            FeedbackReceipt receipt = writer.get(10, TimeUnit.SECONDS);
            assertThat(receipt.feedbackId()).isPositive();
            assertThat(rows("feedbacks")).isEqualTo(before + 1);
        } finally {
            pool.shutdownNow();
        }
    }

    private void waitForLockWaiter() throws InterruptedException {
        long deadline = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < deadline) {
            Integer waiting = jdbc.queryForObject("""
                    select count(*) from pg_stat_activity
                    where datname = current_database() and wait_event_type = 'Lock'
                    """, Integer.class);
            if (waiting != null && waiting > 0) {
                return;
            }
            Thread.sleep(25);
        }
    }

    private static void awaitQuietly(CountDownLatch latch) {
        try {
            latch.await(5, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
