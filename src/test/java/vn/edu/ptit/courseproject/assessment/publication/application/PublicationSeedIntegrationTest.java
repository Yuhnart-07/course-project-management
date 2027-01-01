package vn.edu.ptit.courseproject.assessment.publication.application;

import java.nio.file.Path;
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
import vn.edu.ptit.courseproject.assessment.contracts.query.PublishedResultQuery;
import vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport;
import vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport.TestControl;
import vn.edu.ptit.courseproject.assessment.publication.support.PublicationTestDependencies;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.pagination.PageRequest;
import vn.edu.ptit.courseproject.shared.pagination.ReportFilter;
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
@Import({MilestoneTestSupport.class, PublicationTestDependencies.class})
class PublicationSeedIntegrationTest {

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
    @Autowired PublicationViewService viewService;
    @Autowired PublishedResultQuery resultQuery;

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
    void inspectsSeededL05QueueAndBlocksDraftScoresAt12_2() {
        long adminId = jdbc.queryForObject("select id from users where user_type = 'ADMIN' order by id limit 1", Long.class);
        long l05Id = jdbc.queryForObject("select id from course_classes where code = 'L05'", Long.class);
        as(adminId);

        // L05 queue: 2 finalized (Nhóm 6, 7), 1 published (Nhóm 8), 1 returned draft (Nhóm 5); Nhóm 4 excluded!
        var queue = viewService.queue("all", l05Id, 0, 20);
        assertThat(queue.pendingCount()).isEqualTo(2);
        assertThat(queue.publishedCount()).isEqualTo(1);
        assertThat(queue.returnedCount()).isEqualTo(1);

        // Nhóm 4 (DRAFT never finalized) -> INVALID_STATE (AT12.2)
        long p4 = findProjectId("L05", "Nhóm 4");
        assertThatThrownBy(() -> viewService.detail(p4))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.INVALID_STATE));

        // Nhóm 5 (returned DRAFT) -> history only, no active matrix, no decide button
        var v5 = viewService.detail(findProjectId("L05", "Nhóm 5"));
        assertThat(v5.returnedDraftOnly()).isTrue();
        assertThat(v5.canDecide()).isFalse();
        assertThat(v5.history()).hasSize(1);
        assertThat(v5.history().get(0).returnInfo().reason()).isEqualTo("Đề nghị kiểm tra minh chứng");

        // Nhóm 7 (re-finalized #2 after return #1) -> integrity passed, canDecide=true, 2 history entries
        var v7 = viewService.detail(findProjectId("L05", "Nhóm 7"));
        assertThat(v7.sheetStatus()).isEqualTo(GradeSheetStatus.FINALIZED);
        assertThat(v7.integrityReport().passed()).isTrue();
        assertThat(v7.canDecide()).isTrue();
        assertThat(v7.history()).hasSize(2);
    }

    @Test
    void queriesSeededClosedClassL06ResultsAndBlocksNotCompletedPersonalResult() {
        long adminId = jdbc.queryForObject("select id from users where user_type = 'ADMIN' order by id limit 1", Long.class);
        long l06Id = jdbc.queryForObject("select id from course_classes where code = 'L06'", Long.class);
        as(adminId);

        var page = resultQuery.searchPublishedResults(l06Id, new ReportFilter(null, null, null),
                new PageRequest(0, 50, "studentCode", false));
        assertThat(page.total()).isGreaterThan(0);
        assertThat(page.items()).allSatisfy(row -> assertThat(row.classId()).isEqualTo(l06Id));

        var summary = resultQuery.getPublishedResultSummary(l06Id, new ReportFilter(null, null, null));
        assertThat(summary.projectCount()).isEqualTo(5); // Nhóm 1-5 COMPLETED
        assertThat(summary.studentCount()).isEqualTo(page.total());
        assertThat(summary.aggregates()).containsOnlyKeys(
                "averageTotal", "medianTotal", "minTotal", "maxTotal",
                "averageProgress", "averageProduct", "averageReport");

        // ADMIN cannot export L06
        assertThatThrownBy(() -> resultQuery.getPublishedResultsForExport(
                l06Id, new ReportFilter(null, null, null), new PageRequest(0, 50, null, false)))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.ACCESS_DENIED));

        // Nhóm 6 NOT_COMPLETED student gets Optional.empty()
        long p6 = findProjectId("L06", "Nhóm 6");
        long sv6 = jdbc.queryForObject("""
                select gm.student_id from projects p
                join group_members gm on gm.group_id = p.group_id and gm.ended_at is null
                where p.id = ? order by gm.student_id limit 1
                """, Long.class, p6);
        as(sv6);
        assertThat(resultQuery.getPersonalResult(p6)).isEmpty();
    }

    private long findProjectId(String classCode, String groupName) {
        return jdbc.queryForObject("""
                select p.id from projects p
                join student_groups g on g.id = p.group_id
                join course_classes c on c.id = g.class_id
                where c.code = ? and g.name = ?
                """, Long.class, classCode, groupName);
    }

    private static void as(long userId) {
        SecurityContextHolder.setContext(TestSessions.forUser(userId));
    }
}
