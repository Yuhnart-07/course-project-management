package vn.edu.ptit.courseproject.assessment.submission.support;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.annotation.DirtiesContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.contracts.query.SubmissionQuery;
import vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.persistence.SubmissionReadDao;
import vn.edu.ptit.courseproject.assessment.milestone.application.MilestoneService;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.MilestoneInput;
import vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport;
import vn.edu.ptit.courseproject.assessment.submission.application.*;
import vn.edu.ptit.courseproject.assessment.submission.application.dto.*;
import vn.edu.ptit.courseproject.registration.contracts.command.ProjectCommand;
import vn.edu.ptit.courseproject.registration.contracts.dto.*;
import vn.edu.ptit.courseproject.shared.exception.*;
import vn.edu.ptit.courseproject.support.SubmissionFiles;
import vn.edu.ptit.courseproject.support.containers.PostgresTestContainer;
import vn.edu.ptit.courseproject.support.security.TestSessions;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport.*;

@SpringBootTest(properties = "DEMO_SEED=false")
@ActiveProfiles("test")
@Testcontainers
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Import({MilestoneTestSupport.class, SubmissionTestSupport.Dependencies.class})
public abstract class SubmissionTestSupport {
    @Container protected static final PostgreSQLContainer POSTGRES = PostgresTestContainer.create()
            .withCommand("postgres", "-c", "shared_preload_libraries=pg_stat_statements");
    @TempDir protected static Path storageParent;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry props) {
        props.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        props.add("spring.datasource.username", POSTGRES::getUsername);
        props.add("spring.datasource.password", POSTGRES::getPassword);
        props.add("spring.datasource.hikari.connection-init-sql", () -> "SET TIME ZONE 'Asia/Ho_Chi_Minh'");
        props.add("submission.storage-root", () -> storageParent.resolve("private").toString());
    }

    @Autowired protected JdbcTemplate jdbc;
    @Autowired protected SubmissionService service;
    @Autowired protected SubmissionQuery query;
    @Autowired protected MilestoneService milestoneService;
    @Autowired protected TestControl control;
    protected Long progressId;
    protected Long finalId;

    @BeforeEach protected void seed() {
        resetAndSeed(jdbc);
        control.failAudit = false;
        control.now = FIXED_NOW;
        as(COORD_ID);
        progressId = milestoneService.createMilestone(CLASS_ID, new MilestoneInput(
                "Tiến độ", MilestoneType.PROGRESS, Instant.parse("2026-10-25T00:00:00Z"),
                FIXED_NOW.plusSeconds(3600), true, FIXED_NOW.plusSeconds(7200)));
        finalId = milestoneService.createMilestone(CLASS_ID, new MilestoneInput(
                "Cuối kỳ", MilestoneType.FINAL, Instant.parse("2026-11-15T00:00:00Z"),
                FIXED_NOW.plusSeconds(7200), true, FIXED_NOW.plusSeconds(10800)));
        as(SV1_ID);
    }

    @AfterEach void clearActor() {
        SecurityContextHolder.clearContext();
    }

    protected static void as(long id) {
        SecurityContextHolder.setContext(TestSessions.forUser(id));
    }

    protected SubmissionInput input(Long milestone, MilestoneType type, int projectVersion, int version, String key) {
        return new SubmissionInput(PROJECT_A_ID, milestone, type, ASSIGNMENT_A_ID, projectVersion, version,
                "v2." + java.util.UUID.nameUUIDFromBytes(key.getBytes(java.nio.charset.StandardCharsets.UTF_8)), "", null, "report.zip", "application/zip");
    }

    protected SubmissionReceipt send(SubmissionInput input, int marker) throws IOException {
        return service.submit(input, new ByteArrayInputStream(SubmissionFiles.zip(1024, marker)));
    }

    protected int rows(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Integer.class);
    }

    @TestConfiguration(proxyBeanMethods = false)
    public static class Dependencies {
        @Bean ProjectCommand projectCommand(JdbcTemplate jdbc) {
            var command = mock(ProjectCommand.class);
            when(command.recordFinalSubmission(any(), any())).thenAnswer(call -> {
                ProjectRef ref = call.getArgument(0);
                var row = jdbc.queryForMap("select status, version from projects where id = ? for update", ref.projectId());
                var status = ProjectStatus.valueOf((String) row.get("status"));
                int version = (Integer) row.get("version");
                if (version != ref.expectedProjectVersion()) {
                    throw new ContractException(ErrorCode.VERSION_CONFLICT);
                }
                if (status == ProjectStatus.IN_PROGRESS) {
                    jdbc.update("update projects set status='FINAL_SUBMITTED', version=version+1 where id=?", ref.projectId());
                    return new Transition(ref.projectId(), status, ProjectStatus.FINAL_SUBMITTED, version + 1, null);
                }
                if (status != ProjectStatus.FINAL_SUBMITTED) {
                    throw new ContractException(ErrorCode.INVALID_STATE);
                }
                return new Transition(ref.projectId(), status, status, version, null);
            });
            return command;
        }

        @Bean SubmissionProjectScope submissionProjectScope(vn.edu.ptit.courseproject.academic.contracts.query.LecturerQuery lecturers) {
            return (classId, actor) -> classId == CLASS_ID
                    && (actor.userType() == vn.edu.ptit.courseproject.academic.contracts.dto.UserType.ADMIN
                    || lecturers.isCurrentCoordinator(classId, actor.userId())) ? List.of(
                    new SubmissionProjectScope.Entry(PROJECT_A_ID, ProjectStatus.IN_PROGRESS, ASSIGNMENT_A_ID, true),
                    new SubmissionProjectScope.Entry(PROJECT_B_ID, ProjectStatus.IN_PROGRESS, ASSIGNMENT_B_ID, true))
                    : List.of();
        }

        @Bean SubmissionQuery submissionQuery(SubmissionAccess access, ClassQuery classes,
                MilestoneQuery schedules, SubmissionReadDao dao, SubmissionProjectScope scope, vn.edu.ptit.courseproject.assessment.submission.application.SubmissionScheduleReader reader) {
            return new SubmissionQueryService(access, classes, schedules, dao, scope, reader);
        }
    }
}
