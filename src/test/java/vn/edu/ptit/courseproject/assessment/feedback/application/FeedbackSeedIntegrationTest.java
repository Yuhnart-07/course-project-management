package vn.edu.ptit.courseproject.assessment.feedback.application;

import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport;
import vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport.TestControl;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.support.containers.PostgresTestContainer;
import vn.edu.ptit.courseproject.support.fixtures.ConsumerFixtures;
import vn.edu.ptit.courseproject.support.security.TestSessions;
import vn.edu.ptit.courseproject.support.seed.SeedImporter;
import vn.edu.ptit.courseproject.support.seed.SeedSettings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(classes = vn.edu.ptit.courseproject.assessment.AssessmentTestContext.class,
        properties = {"DEMO_SEED=false", "courseproject.integration.registration-providers.enabled=false"})
@ActiveProfiles({"test", "assessment-isolated"})
@Testcontainers
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Import(MilestoneTestSupport.class)
class FeedbackSeedIntegrationTest {

    @Container static final PostgreSQLContainer POSTGRES = PostgresTestContainer.create();
    @TempDir static Path storageParent;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry props) {
        props.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        props.add("spring.datasource.username", POSTGRES::getUsername);
        props.add("spring.datasource.password", POSTGRES::getPassword);
        props.add("spring.datasource.hikari.connection-init-sql", () -> "SET TIME ZONE 'Asia/Ho_Chi_Minh'");
        props.add("submission.storage-root", () -> storageParent.resolve("seed-store").toString());
    }

    @Autowired DataSource dataSource;
    @Autowired JdbcTemplate jdbc;
    @Autowired TestControl control;
    @Autowired FeedbackQueryService feedbackQueryService;
    @Autowired SupervisedProjectQueryService supervisedProjectQueryService;

    @BeforeEach
    void loadSeedOnce() throws Exception {
        control.now = ConsumerFixtures.T;
        Integer classes = jdbc.queryForObject("select count(*) from course_classes", Integer.class);
        if (classes == null || classes == 0) {
            new SeedImporter(dataSource, new BCryptPasswordEncoder(4))
                    .load(new SeedSettings(storageParent.resolve("seed-store"), ConsumerFixtures.T,
                            UUID.randomUUID().toString()));
        }
    }

    @AfterEach
    void clearActor() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void readsSeededFeedbacksAndSupervisionDetailFromCpm01L05() {
        var row = jdbc.queryForMap("""
                select s.id as submission_id, s.project_id, sa.lecturer_id, f.lecturer_id as author_id,
                       gm.student_id
                from feedbacks f
                join submissions s on s.id = f.submission_id
                join projects p on p.id = s.project_id
                join student_groups g on g.id = p.group_id
                join course_classes c on c.id = g.class_id
                join supervisor_assignments sa on sa.project_id = p.id and sa.ended_at is null
                join group_members gm on gm.group_id = g.id and gm.ended_at is null
                where c.code = 'L05'
                order by s.id asc, f.id asc, gm.id asc
                limit 1
                """);
        long submissionId = (Long) row.get("submission_id");
        long projectId = (Long) row.get("project_id");
        long supervisorId = (Long) row.get("lecturer_id");
        long studentId = (Long) row.get("student_id");

        as(supervisorId);
        var supervisorView = feedbackQueryService.viewSubmissionFeedbacks(projectId, submissionId);
        assertThat(supervisorView.student()).isFalse();
        assertThat(supervisorView.feedbacks())
                .extracting(item -> item.content())
                .contains("Bổ sung minh chứng kiểm thử");
        assertThat(feedbackQueryService.countBySubmissionIds(List.of(submissionId)).get(submissionId))
                .isGreaterThanOrEqualTo(1L);

        var detail = supervisedProjectQueryService.viewProject(projectId, 0);
        assertThat(detail.classCode()).isEqualTo("L05");
        assertThat(detail.historicalReadOnly()).isFalse();
        assertThat(detail.members()).isNotEmpty();

        as(studentId);
        var studentView = feedbackQueryService.viewSubmissionFeedbacks(projectId, submissionId);
        assertThat(studentView.student()).isTrue();
        assertThat(studentView.canAddFeedback()).isFalse();
        assertThat(studentView.feedbacks()).isNotEmpty();

        assertThatThrownBy(() -> supervisedProjectQueryService.viewProject(projectId, 0))
                .isInstanceOf(ContractException.class)
                .extracting(e -> ((ContractException) e).code())
                .isEqualTo(ErrorCode.ACCESS_DENIED);
    }

    @Test
    void grantsHistoricalReadOnlyAccessToFinalSupervisorOfCompletedCpm01L06Project() {
        var row = jdbc.queryForMap("""
                select s.id as submission_id, s.project_id, last_sa.lecturer_id as final_lecturer_id,
                       gm.student_id
                from feedbacks f
                join submissions s on s.id = f.submission_id
                join projects p on p.id = s.project_id
                join student_groups g on g.id = p.group_id
                join course_classes c on c.id = g.class_id
                join lateral (
                    select sa.lecturer_id from supervisor_assignments sa
                    where sa.project_id = p.id and sa.ended_at is not null
                    order by sa.ended_at desc, sa.id desc limit 1
                ) last_sa on true
                join group_members gm on gm.group_id = g.id and gm.ended_at is null
                where c.code = 'L06' and p.status = 'COMPLETED'
                order by s.id asc, f.id asc, gm.id asc
                limit 1
                """);
        long submissionId = (Long) row.get("submission_id");
        long projectId = (Long) row.get("project_id");
        long finalLecturerId = (Long) row.get("final_lecturer_id");
        long otherLecturerId = jdbc.queryForObject("""
                select id from users where user_type = 'LECTURER' and id <> ? order by id asc limit 1
                """, Long.class, finalLecturerId);

        as(finalLecturerId);
        var detail = supervisedProjectQueryService.viewProject(projectId, 0);
        assertThat(detail.classCode()).isEqualTo("L06");
        assertThat(detail.historicalReadOnly()).isTrue();

        var feedbackView = feedbackQueryService.viewSubmissionFeedbacks(projectId, submissionId);
        assertThat(feedbackView.historicalReadOnly()).isTrue();
        assertThat(feedbackView.canAddFeedback()).isFalse();
        assertThat(feedbackView.feedbacks())
                .extracting(item -> item.content())
                .contains("Bổ sung minh chứng kiểm thử");

        as(otherLecturerId);
        assertThatThrownBy(() -> supervisedProjectQueryService.viewProject(projectId, 0))
                .isInstanceOf(ContractException.class)
                .extracting(e -> ((ContractException) e).code())
                .isEqualTo(ErrorCode.ACCESS_DENIED);
        assertThatThrownBy(() -> feedbackQueryService.viewSubmissionFeedbacks(projectId, submissionId))
                .isInstanceOf(ContractException.class)
                .extracting(e -> ((ContractException) e).code())
                .isEqualTo(ErrorCode.ACCESS_DENIED);
    }

    private static void as(long userId) {
        SecurityContextHolder.setContext(TestSessions.forUser(userId));
    }
}
