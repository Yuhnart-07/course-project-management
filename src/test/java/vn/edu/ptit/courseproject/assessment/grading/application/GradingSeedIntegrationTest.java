package vn.edu.ptit.courseproject.assessment.grading.application;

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
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus;
import vn.edu.ptit.courseproject.assessment.contracts.query.GradingQuery;
import vn.edu.ptit.courseproject.assessment.grading.support.GradingTestDependencies;
import vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport;
import vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport.TestControl;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.shared.pagination.ReportFilter;
import vn.edu.ptit.courseproject.support.containers.PostgresTestContainer;
import vn.edu.ptit.courseproject.support.fixtures.ConsumerFixtures;
import vn.edu.ptit.courseproject.support.security.TestSessions;
import vn.edu.ptit.courseproject.support.seed.SeedImporter;
import vn.edu.ptit.courseproject.support.seed.SeedSettings;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(classes = vn.edu.ptit.courseproject.assessment.AssessmentTestContext.class,
        properties = {"DEMO_SEED=false", "courseproject.integration.registration-providers.enabled=false"})
@ActiveProfiles({"test", "assessment-isolated"})
@Testcontainers
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Import({MilestoneTestSupport.class, GradingTestDependencies.class})
class GradingSeedIntegrationTest {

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
    @Autowired GradingViewService gradingViewService;
    @Autowired GradingQuery gradingQuery;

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
    void readsSeededL05ProjectsAcrossGradingReturnedFinalizedAndRefinalizedStates() {
        long l05Id = jdbc.queryForObject("select id from course_classes where code = 'L05'", Long.class);
        long adminId = jdbc.queryForObject("select id from users where user_type = 'ADMIN' order by id limit 1", Long.class);

        // Class summary on L05 matches seeded state
        as(adminId);
        var summary = gradingQuery.getClassGradingSummary(l05Id, new ReportFilter(null, null, null));
        assertThat(summary.countsByStatus().get(GradeSheetStatus.DRAFT)).isEqualTo(2);      // Nhóm 4, 5
        assertThat(summary.countsByStatus().get(GradeSheetStatus.FINALIZED)).isEqualTo(2);  // Nhóm 6, 7
        assertThat(summary.countsByStatus().get(GradeSheetStatus.PUBLISHED)).isEqualTo(1);  // Nhóm 8
        assertThat(summary.waitingForGrading()).isEqualTo(1);                               // Nhóm 3
        assertThat(summary.waitingForPublication()).isEqualTo(2);                           // Nhóm 6, 7

        // Nhóm 5: GRADING with returned finalization #1
        var n5 = findProject("L05", "Nhóm 5", true);
        as((Long) n5.get("lecturer_id"));
        var view5 = gradingViewService.view((Long) n5.get("project_id"));
        assertThat(view5.sheet().status()).isEqualTo(GradeSheetStatus.DRAFT);
        assertThat(view5.latestReturn()).isNotNull();
        assertThat(view5.latestReturn().reason()).isEqualTo("Đề nghị kiểm tra minh chứng");
        assertThat(view5.canFinalize()).isTrue();

        // Nhóm 7: GRADED with 2 finalizations (returned #1, re-finalized #2)
        var n7 = findProject("L05", "Nhóm 7", true);
        as((Long) n7.get("lecturer_id"));
        var view7 = gradingViewService.view((Long) n7.get("project_id"));
        assertThat(view7.sheet().status()).isEqualTo(GradeSheetStatus.FINALIZED);
        assertThat(view7.finalizationHistory()).hasSize(2);
        assertThat(view7.finalizationHistory().get(0).returnInfo()).isNotNull();
        assertThat(view7.finalizationHistory().get(1).current()).isTrue();
        assertThat(view7.canEditDraft()).isFalse();
    }

    @Test
    void readsSeededL06CompletedAndNotCompletedProjectsInReadOnlyMode() {
        // Nhóm 1 COMPLETED -> final supervisor sees read-only published sheet
        var n1 = findProject("L06", "Nhóm 1", false);
        as((Long) n1.get("lecturer_id"));
        var view1 = gradingViewService.view((Long) n1.get("project_id"));
        assertThat(view1.historicalReadOnly()).isTrue();
        assertThat(view1.sheet().status()).isEqualTo(GradeSheetStatus.PUBLISHED);
        assertThat(view1.canEditDraft()).isFalse();
        assertThat(view1.canFinalize()).isFalse();

        // Nhóm 6 NOT_COMPLETED -> no grade sheet at all
        var n6 = findProject("L06", "Nhóm 6", false);
        as((Long) n6.get("lecturer_id"));
        var view6 = gradingViewService.view((Long) n6.get("project_id"));
        assertThat(view6.historicalReadOnly()).isTrue();
        assertThat(view6.project().status()).isEqualTo(ProjectStatus.NOT_COMPLETED);
        assertThat(view6.sheet()).isNull();
        assertThat(view6.canStartGrading()).isFalse();
    }

    private java.util.Map<String, Object> findProject(String classCode, String groupName, boolean active) {
        String condition = active ? "sa.ended_at is null" : "sa.ended_at is not null";
        return jdbc.queryForMap("""
                select p.id as project_id, sa.lecturer_id
                from projects p
                join student_groups g on g.id = p.group_id
                join course_classes c on c.id = g.class_id
                join lateral (
                    select sa.lecturer_id from supervisor_assignments sa
                    where sa.project_id = p.id and %s
                    order by sa.ended_at desc nulls first, sa.id desc limit 1
                ) sa on true
                where c.code = ? and g.name = ?
                """.formatted(condition), classCode, groupName);
    }

    private static void as(long userId) {
        SecurityContextHolder.setContext(TestSessions.forUser(userId));
    }
}
