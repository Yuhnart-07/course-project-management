package vn.edu.ptit.courseproject.assessment.integration;

import java.nio.file.Path;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import vn.edu.ptit.courseproject.academic.contracts.command.AuditLogWriter;
import vn.edu.ptit.courseproject.academic.contracts.dto.AccountSummary;
import vn.edu.ptit.courseproject.academic.contracts.dto.AuditEvent;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassInfo;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassPlan;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassState;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.academic.contracts.dto.Criterion;
import vn.edu.ptit.courseproject.academic.contracts.dto.CriterionCode;
import vn.edu.ptit.courseproject.academic.contracts.dto.Eligibility;
import vn.edu.ptit.courseproject.academic.contracts.dto.LecturerSummary;
import vn.edu.ptit.courseproject.academic.contracts.dto.RegistrationPolicy;
import vn.edu.ptit.courseproject.academic.contracts.dto.Rubric;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.contracts.query.AccountQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.LecturerQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.RubricQuery;
import vn.edu.ptit.courseproject.assessment.contracts.command.GradingAssignmentCommand;
import vn.edu.ptit.courseproject.assessment.contracts.query.GradingQuery;
import vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery;
import vn.edu.ptit.courseproject.assessment.contracts.query.PublishedResultQuery;
import vn.edu.ptit.courseproject.assessment.contracts.query.SubmissionQuery;
import vn.edu.ptit.courseproject.assessment.feedback.application.FeedbackQueryService;
import vn.edu.ptit.courseproject.assessment.feedback.application.FeedbackService;
import vn.edu.ptit.courseproject.assessment.grading.application.GradingService;
import vn.edu.ptit.courseproject.assessment.milestone.application.MilestoneService;
import vn.edu.ptit.courseproject.assessment.publication.application.PublicationService;
import vn.edu.ptit.courseproject.assessment.publication.application.PublicationViewService;
import vn.edu.ptit.courseproject.assessment.submission.application.SubmissionService;
import vn.edu.ptit.courseproject.registration.assignment.application.AssignmentService;
import vn.edu.ptit.courseproject.registration.closure.application.ClosureService;
import vn.edu.ptit.courseproject.registration.contracts.command.BusinessExceptionCommand;
import vn.edu.ptit.courseproject.registration.contracts.command.ProjectCommand;
import vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.BusinessExceptionQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.EnrollmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.GroupQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.TopicQuery;
import vn.edu.ptit.courseproject.registration.group.application.GroupService;
import vn.edu.ptit.courseproject.registration.registrationrequest.application.RequestService;
import vn.edu.ptit.courseproject.registration.review.application.ReviewService;
import vn.edu.ptit.courseproject.registration.topic.application.TopicService;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;
import vn.edu.ptit.courseproject.shared.time.ServerTime;
import vn.edu.ptit.courseproject.support.containers.PostgresTestContainer;
import vn.edu.ptit.courseproject.support.security.TestSessions;

/**
 * Nền tảng kiểm thử tích hợp M1 ({@code assessment}) ↔ M2 ({@code registration}) thật trên PostgreSQL 18.7:
 * nạp 100% provider & service thật của cả M1 và M2, chỉ cung cấp test double đọc/ghi PostgreSQL thật
 * cho đúng 5 hợp đồng của M3 ({@code AccountQuery}, {@code ClassQuery}, {@code LecturerQuery},
 * {@code RubricQuery}, {@code AuditLogWriter}).
 */
@SpringBootTest(classes = M1M2IntegrationTestSupport.PairContext.class, properties = "DEMO_SEED=false")
@ActiveProfiles({"test", "m1m2-isolated"})
@Testcontainers
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Import({M1M2IntegrationTestSupport.TestClock.class, M1M2IntegrationTestSupport.AcademicDoubles.class})
public abstract class M1M2IntegrationTestSupport {

    @org.springframework.context.annotation.Configuration(proxyBeanMethods = false)
    @org.springframework.context.annotation.Profile("m1m2-isolated")
    @org.springframework.boot.autoconfigure.EnableAutoConfiguration(exclude =
            org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration.class)
    @org.springframework.context.annotation.ComponentScan(basePackages = {
            "vn.edu.ptit.courseproject.assessment", "vn.edu.ptit.courseproject.registration",
            "vn.edu.ptit.courseproject.shared", "vn.edu.ptit.courseproject.config"},
            excludeFilters = @org.springframework.context.annotation.ComponentScan.Filter(
                    type = org.springframework.context.annotation.FilterType.CUSTOM,
                    classes = org.springframework.boot.context.TypeExcludeFilter.class))
    @org.springframework.boot.autoconfigure.AutoConfigurationPackage(basePackages = "vn.edu.ptit.courseproject")
    static class PairContext {}

    @Container
    protected static final PostgreSQLContainer POSTGRES = PostgresTestContainer.create();

    @TempDir
    protected static Path storageParent;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry props) {
        props.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        props.add("spring.datasource.username", POSTGRES::getUsername);
        props.add("spring.datasource.password", POSTGRES::getPassword);
        props.add("spring.datasource.hikari.connection-init-sql", () -> "SET TIME ZONE 'Asia/Ho_Chi_Minh'");
        props.add("submission.storage-root", () -> storageParent.resolve("m1m2-store").toString());
    }

    public static final Instant BASE_TIME = Instant.parse("2026-10-01T01:00:00Z"); // 2026-10-01 08:00 (+07:00)

    public static final long ADMIN_ID = 1L;
    public static final long COORD_ID = 2L;
    public static final long GV1_ID = 3L;
    public static final long GV2_ID = 4L;
    public static final long SV1_ID = 5L;
    public static final long SV2_ID = 6L;
    public static final long SV3_ID = 7L;
    public static final long SV4_ID = 8L;
    public static final long CLASS_ID = 100L;

    public static final class M3Control {
        public volatile Instant now = BASE_TIME;
        public volatile boolean failAudit = false;
        public volatile String failAuditAction = null;
    }

    @Autowired protected JdbcTemplate jdbc;
    @Autowired protected M3Control control;

    // Real M2 providers & services
    @Autowired protected EnrollmentQuery enrollmentQuery;
    @Autowired protected GroupQuery groupQuery;
    @Autowired protected TopicQuery topicQuery;
    @Autowired protected ProjectQuery projectQuery;
    @Autowired protected AssignmentQuery assignmentQuery;
    @Autowired protected BusinessExceptionQuery exceptionQuery;
    @Autowired protected ProjectCommand projectCommand;
    @Autowired protected BusinessExceptionCommand exceptionCommand;
    @Autowired protected GroupService groupService;
    @Autowired protected RequestService requestService;
    @Autowired protected TopicService topicService;
    @Autowired protected ReviewService reviewService;
    @Autowired protected AssignmentService assignmentService;
    @Autowired protected ClosureService closureService;

    // Real M1 providers & services
    @Autowired protected MilestoneService milestoneService;
    @Autowired protected MilestoneQuery milestoneQuery;
    @Autowired protected SubmissionService submissionService;
    @Autowired protected SubmissionQuery submissionQuery;
    @Autowired protected FeedbackService feedbackService;
    @Autowired protected FeedbackQueryService feedbackQueryService;
    @Autowired protected GradingService gradingService;
    @Autowired protected GradingQuery gradingQuery;
    @Autowired protected GradingAssignmentCommand gradingAssignmentCommand;
    @Autowired protected PublicationService publicationService;
    @Autowired protected PublicationViewService publicationViewService;
    @Autowired protected PublishedResultQuery publishedResultQuery;

    protected Long progressCriterionId;
    protected Long productCriterionId;
    protected Long reportCriterionId;

    @BeforeEach
    void resetDatabase() {
        control.now = BASE_TIME;
        control.failAudit = false;
        control.failAuditAction = null;
        jdbc.execute("""
                truncate audit_logs, grade_returns, grade_finalization_items, grade_finalizations,
                         grade_items, grade_sheets, request_deduplications, feedbacks, submissions,
                         milestone_extensions, milestones, business_exceptions, project_closures,
                         supervisor_assignments, topic_approvals, registration_extensions, review_decisions,
                         registrations, projects, topics, group_invitations, group_members, student_groups,
                         class_students, rubric_criteria, coordinator_assignments, class_lecturers,
                         course_classes, courses, semesters, student_profiles, accounts, users
                restart identity cascade
                """);
        seedBaseClass();
    }

    protected void seedBaseClass() {
        Timestamp t = Timestamp.from(BASE_TIME.minus(Duration.ofDays(10)));
        jdbc.update("insert into semesters(id, code, name, starts_on, ends_on, created_at, updated_at) values (1, '2026HK1', 'HK1 2026', '2026-09-01', '2027-02-28', ?, ?)", t, t);
        jdbc.update("insert into courses(id, code, name, active, created_at, updated_at) values (1, 'INT1340', 'Đồ án CNPM', true, ?, ?)", t, t);
        insertUser(ADMIN_ID, "admin@ptit.edu.vn", "admin", "Phòng Giáo vụ", "ADMIN");
        insertUser(COORD_ID, "coord@ptit.edu.vn", "coord", "GV Phụ trách", "LECTURER");
        insertUser(GV1_ID, "gv1@ptit.edu.vn", "gv1", "GV Hướng dẫn 1", "LECTURER");
        insertUser(GV2_ID, "gv2@ptit.edu.vn", "gv2", "GV Hướng dẫn 2", "LECTURER");
        insertStudent(SV1_ID, "sv1", "Sinh viên 1", "N23DCCN001");
        insertStudent(SV2_ID, "sv2", "Sinh viên 2", "N23DCCN002");
        insertStudent(SV3_ID, "sv3", "Sinh viên 3", "N23DCCN003");
        insertStudent(SV4_ID, "sv4", "Sinh viên 4", "N23DCCN004");

        jdbc.update("""
                insert into course_classes(
                    id, course_id, semester_id, code, min_members, max_members,
                    registration_opens_at, registration_due_at, resubmission_due_at, review_due_at,
                    plan_starts_at, plan_ends_at, status, active_at, registration_actual_open_at,
                    rubric_locked_at, resend_duration, created_at, updated_at)
                values (?, 1, 1, 'D23INT01', 2, 3,
                        '2026-10-01T00:00:00Z', '2026-10-05T10:00:00Z', '2026-10-12T10:00:00Z', '2026-10-15T10:00:00Z',
                        '2026-09-25T00:00:00Z', '2026-12-30T16:59:59Z', 'ACTIVE', '2026-09-30T00:00:00Z',
                        '2026-10-01T00:00:00Z', '2026-10-01T00:00:00Z', interval '48 hours', ?, ?)
                """, CLASS_ID, t, t);

        for (long lid : List.of(COORD_ID, GV1_ID, GV2_ID)) {
            jdbc.update("""
                    insert into class_lecturers(class_id, lecturer_id, max_supervised_groups, is_active, created_at, updated_at)
                    values (?, ?, 10, true, ?, ?)
                    """, CLASS_ID, lid, t, t);
        }
        jdbc.update("""
                insert into coordinator_assignments(class_id, lecturer_id, assigned_by, started_at, created_at, updated_at)
                values (?, ?, ?, '2026-09-30T00:00:00Z', ?, ?)
                """, CLASS_ID, COORD_ID, ADMIN_ID, t, t);
        for (long sid : List.of(SV1_ID, SV2_ID, SV3_ID, SV4_ID)) {
            jdbc.update("""
                    insert into class_students(class_id, student_id, in_scope, created_at, updated_at)
                    values (?, ?, true, ?, ?)
                    """, CLASS_ID, sid, t, t);
        }
        jdbc.update("""
                insert into rubric_criteria(class_id, code, name, weight_percent, created_at, updated_at)
                values (?, 'PROGRESS', 'Tiến độ', 20, ?, ?),
                       (?, 'PRODUCT', 'Sản phẩm', 50, ?, ?),
                       (?, 'REPORT', 'Báo cáo', 30, ?, ?)
                """, CLASS_ID, t, t, CLASS_ID, t, t, CLASS_ID, t, t);
        progressCriterionId = jdbc.queryForObject(
                "select id from rubric_criteria where class_id = ? and code = 'PROGRESS'", Long.class, CLASS_ID);
        productCriterionId = jdbc.queryForObject(
                "select id from rubric_criteria where class_id = ? and code = 'PRODUCT'", Long.class, CLASS_ID);
        reportCriterionId = jdbc.queryForObject(
                "select id from rubric_criteria where class_id = ? and code = 'REPORT'", Long.class, CLASS_ID);
    }

    private void insertUser(long id, String email, String username, String fullName, String type) {
        Timestamp t = Timestamp.from(BASE_TIME.minus(Duration.ofDays(10)));
        jdbc.update("insert into users(id, email, full_name, user_type, created_at, updated_at) values (?, ?, ?, ?, ?, ?)",
                id, email, fullName, type, t, t);
        jdbc.update("insert into accounts(user_id, username, password_hash, must_change_password, enabled, created_at, updated_at) values (?, ?, '$2a$10$hash', false, true, ?, ?)",
                id, username, t, t);
    }

    private void insertStudent(long id, String username, String fullName, String code) {
        insertUser(id, username + "@ptit.edu.vn", username, fullName, "STUDENT");
        Timestamp t = Timestamp.from(BASE_TIME.minus(Duration.ofDays(10)));
        jdbc.update("insert into student_profiles(user_id, student_code, created_at, updated_at) values (?, ?, ?, ?)",
                id, code, t, t);
    }

    @AfterEach
    void clearActor() {
        SecurityContextHolder.clearContext();
    }

    protected static void as(long userId) {
        SecurityContextHolder.setContext(TestSessions.forUser(userId));
    }

    protected int projectVersion(long projectId) {
        Integer v = jdbc.queryForObject("select version from projects where id = ?", Integer.class, projectId);
        return v == null ? 0 : v;
    }

    protected int sheetVersion(long projectId) {
        Integer v = jdbc.queryForObject("select version from grade_sheets where project_id = ?", Integer.class, projectId);
        return v == null ? 0 : v;
    }

    protected String projectStatus(long projectId) {
        return jdbc.queryForObject("select status from projects where id = ?", String.class, projectId);
    }

    protected String sheetStatus(long projectId) {
        return jdbc.queryForObject("select status from grade_sheets where project_id = ?", String.class, projectId);
    }

    @TestConfiguration(proxyBeanMethods = false)
    public static class TestClock {

        @Bean
        M3Control m3Control() {
            return new M3Control();
        }

        @Bean
        @Primary
        ServerTime testServerTime(M3Control control) {
            Clock mutable = new Clock() {
                @Override
                public java.time.ZoneId getZone() {
                    return ZoneOffset.UTC;
                }

                @Override
                public Clock withZone(java.time.ZoneId zone) {
                    return Clock.fixed(control.now, zone);
                }

                @Override
                public Instant instant() {
                    return control.now;
                }
            };
            return new ServerTime(mutable);
        }

    }

    @TestConfiguration(proxyBeanMethods = false)
    @org.springframework.context.annotation.Profile("m1m2-isolated")
    public static class AcademicDoubles {
        @Bean
        AccountQuery accountQuery(JdbcTemplate jdbc) {
            return new AccountQuery() {
                @Override public java.util.Map<Long,String> getStudentCodes(Set<Long> ids) {
                    return ids.stream().collect(java.util.stream.Collectors.toMap(id -> id,
                            id -> jdbc.queryForObject("select student_code from student_profiles where user_id=?", String.class, id)));
                }
                @Override public java.util.Map<String,Long> resolveStudentCodes(Set<String> codes) {
                    return codes.stream().collect(java.util.stream.Collectors.toMap(code -> code,
                            code -> jdbc.queryForObject("select user_id from student_profiles where student_code=?", Long.class, code)));
                }
                @Override
                public AccountSummary getAccount(Long userId) {
                    return jdbc.query("""
                            select u.id, u.full_name, u.user_type, (a.enabled and not a.must_change_password) as ok
                            from users u join accounts a on a.user_id = u.id
                            where u.id = ?
                            """, (rs, i) -> new AccountSummary(
                            rs.getLong("id"), rs.getString("full_name"),
                            UserType.valueOf(rs.getString("user_type")), rs.getBoolean("ok")), userId)
                            .stream().findFirst()
                            .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
                }

                @Override
                public List<AccountSummary> getAccounts(Set<Long> userIds) {
                    return userIds.stream().map(this::getAccount).toList();
                }

                @Override
                public boolean isAccountEnabled(Long userId) {
                    return Boolean.TRUE.equals(jdbc.queryForObject(
                            "select exists(select 1 from accounts where user_id = ? and enabled and not must_change_password)",
                            Boolean.class, userId));
                }
            };
        }

        @Bean
        LecturerQuery lecturerQuery(JdbcTemplate jdbc) {
            return new LecturerQuery() {
                @Override
                public Optional<LecturerSummary> getCoordinator(Long classId) {
                    return jdbc.query("""
                            select u.id, u.full_name, cl.is_active, cl.max_supervised_groups
                            from coordinator_assignments ca
                            join class_lecturers cl on cl.class_id = ca.class_id and cl.lecturer_id = ca.lecturer_id
                            join users u on u.id = ca.lecturer_id
                            where ca.class_id = ? and ca.ended_at is null
                            """, (rs, i) -> new LecturerSummary(rs.getLong("id"), rs.getString("full_name"),
                            rs.getBoolean("is_active"), rs.getInt("max_supervised_groups")), classId)
                            .stream().findFirst();
                }

                @Override
                public List<LecturerSummary> getClassLecturers(Long classId) {
                    return jdbc.query("""
                            select u.id, u.full_name, cl.is_active, cl.max_supervised_groups
                            from class_lecturers cl
                            join users u on u.id = cl.lecturer_id
                            where cl.class_id = ?
                            order by u.id asc
                            """, (rs, i) -> new LecturerSummary(rs.getLong("id"), rs.getString("full_name"),
                            rs.getBoolean("is_active"), rs.getInt("max_supervised_groups")), classId);
                }

                @Override
                public Eligibility getLecturerEligibility(Long classId, Long lecturerId) {
                    return jdbc.query("""
                            select cl.is_active, (a.enabled and not a.must_change_password) as ok, cl.max_supervised_groups
                            from class_lecturers cl
                            join accounts a on a.user_id = cl.lecturer_id
                            where cl.class_id = ? and cl.lecturer_id = ?
                            """, (rs, i) -> new Eligibility(
                            rs.getBoolean("is_active"), rs.getBoolean("ok"), rs.getInt("max_supervised_groups")),
                            classId, lecturerId).stream().findFirst()
                            .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
                }

                @Override
                public boolean isCurrentCoordinator(Long classId, Long lecturerId) {
                    return Boolean.TRUE.equals(jdbc.queryForObject("""
                            select exists(select 1 from coordinator_assignments
                                          where class_id = ? and lecturer_id = ? and ended_at is null)
                            """, Boolean.class, classId, lecturerId));
                }
            };
        }

        @Bean
        ClassQuery classQuery(JdbcTemplate jdbc, CurrentUser currentUser,
                              AccountQuery accounts, LecturerQuery lecturers) {
            return new ClassQuery() {
            @Override public java.util.List<Long> listAdminClassIds() {
                return jdbc.queryForList("select id from course_classes order by code",Long.class);
            }
                private void requireView(Long classId) {
                    Long actor = currentUser.requireUserId();
                    AccountSummary acc = accounts.getAccount(actor);
                    if (!acc.enabled()) {
                        throw new ContractException(ErrorCode.ACCESS_DENIED);
                    }
                    if (acc.userType() == UserType.ADMIN || lecturers.isCurrentCoordinator(classId, actor)) {
                        return;
                    }
                    Boolean ok = jdbc.queryForObject("""
                            select exists(select 1 from class_lecturers where class_id = ? and lecturer_id = ? and is_active)
                                or exists(select 1 from class_students where class_id = ? and student_id = ? and in_scope)
                                or exists(
                                    select 1 from projects p
                                    join student_groups g on g.id = p.group_id
                                    join lateral (
                                        select sa.lecturer_id from supervisor_assignments sa
                                        where sa.project_id = p.id and sa.ended_at is not null
                                        order by sa.ended_at desc, sa.started_at desc, sa.id desc limit 1
                                    ) last_sa on true
                                    where g.class_id = ? and p.status in ('COMPLETED', 'NOT_COMPLETED')
                                      and last_sa.lecturer_id = ?
                                )
                            """, Boolean.class, classId, actor, classId, actor, classId, actor);
                    if (!Boolean.TRUE.equals(ok)) {
                        throw new ContractException(ErrorCode.ACCESS_DENIED);
                    }
                }

                @Override
                public ClassInfo getClassInfo(Long classId) {
                    requireView(classId);
                    return jdbc.query("""
                            select id, code, course_id, semester_id, status from course_classes where id = ?
                            """, (rs, i) -> new ClassInfo(
                            rs.getLong("id"), rs.getString("code"), rs.getLong("course_id"),
                            rs.getLong("semester_id"), ClassStatus.valueOf(rs.getString("status"))), classId)
                            .stream().findFirst()
                            .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
                }

                @Override
                public RegistrationPolicy getRegistrationPolicy(Long classId) {
                    requireView(classId);
                    return jdbc.queryForObject("""
                            select id, min_members, max_members, registration_opens_at, registration_due_at,
                                   resubmission_due_at, review_due_at, registration_actual_open_at
                            from course_classes where id = ?
                            """, (rs, i) -> new RegistrationPolicy(
                            rs.getLong("id"), rs.getInt("min_members"), rs.getInt("max_members"),
                            toInstant(rs.getTimestamp("registration_opens_at")),
                            toInstant(rs.getTimestamp("registration_due_at")),
                            toInstant(rs.getTimestamp("resubmission_due_at")),
                            toInstant(rs.getTimestamp("review_due_at")),
                            toInstant(rs.getTimestamp("registration_actual_open_at")),
                            Duration.ofHours(48)), classId);
                }

                @Override
                public ClassPlan getClassPlan(Long classId) {
                    requireView(classId);
                    return jdbc.queryForObject("""
                            select id, plan_starts_at, plan_ends_at, review_due_at from course_classes where id = ?
                            """, (rs, i) -> new ClassPlan(
                            rs.getLong("id"),
                            toInstant(rs.getTimestamp("plan_starts_at")),
                            toInstant(rs.getTimestamp("plan_ends_at")),
                            toInstant(rs.getTimestamp("review_due_at"))), classId);
                }

                @Override
                public boolean isRegistrationOpeningTask(Long classId) { return false; }

                @Override
                public ClassState getClassState(Long classId) {
                    requireView(classId);
                    return jdbc.queryForObject("""
                            select status, active_at, registration_actual_open_at, rubric_locked_at, closed_at
                            from course_classes where id = ?
                            """, (rs, i) -> new ClassState(
                            ClassStatus.valueOf(rs.getString("status")),
                            toInstant(rs.getTimestamp("active_at")),
                            toInstant(rs.getTimestamp("registration_actual_open_at")),
                            toInstant(rs.getTimestamp("rubric_locked_at")),
                            toInstant(rs.getTimestamp("closed_at"))), classId);
                }
            };
        }

        @Bean
        RubricQuery rubricQuery(JdbcTemplate jdbc) {
            return new RubricQuery() {
                @Override public java.util.Map<Long, vn.edu.ptit.courseproject.academic.contracts.dto.CriterionCode> getPublishedCriterionCodes(Long classId, Long projectId) {
                    return getLockedRubric(classId).criteria().stream().collect(java.util.stream.Collectors.toMap(
                            c -> c.criterionId(), c -> c.code()));
                }

                @Override
                public Rubric getRubric(Long classId) {
                    return read(classId, false);
                }

                @Override
                public Rubric getLockedRubric(Long classId) {
                    return read(classId, true);
                }

                private Rubric read(Long classId, boolean requireLocked) {
                    Timestamp lockedTs = jdbc.queryForObject(
                            "select rubric_locked_at from course_classes where id = ?", Timestamp.class, classId);
                    if (requireLocked && lockedTs == null) {
                        throw new ContractException(ErrorCode.INVALID_STATE);
                    }
                    List<Criterion> criteria = jdbc.query("""
                            select id, code, name, weight_percent
                            from rubric_criteria where class_id = ? order by id asc
                            """, (rs, i) -> new Criterion(
                            rs.getLong("id"), CriterionCode.valueOf(rs.getString("code")),
                            rs.getString("name"), rs.getBigDecimal("weight_percent")), classId);
                    return new Rubric(classId, criteria, lockedTs == null ? null : lockedTs.toInstant());
                }
            };
        }

        @Bean
        AuditLogWriter auditLogWriter(JdbcTemplate jdbc, CurrentUser currentUser, M3Control control) {
            return (AuditEvent event) -> {
                if (control.failAudit && (control.failAuditAction == null || control.failAuditAction.equals(event.action()))) {
                    throw new IllegalStateException("Injected AuditLogWriter failure for " + event.action());
                }
                Long actor = currentUser.userId().orElse(null);
                jdbc.update("""
                        insert into audit_logs(actor_id, action, entity_type, entity_id,
                                               from_status, to_status, reason, occurred_at, details, created_at)
                        values (?, ?, ?, ?, ?, ?, ?, ?, cast(? as jsonb), ?)
                        """, actor, event.action(), event.entityType(), event.entityId(),
                        event.fromStatus(), event.toStatus(), event.reason(),
                        Timestamp.from(control.now), event.details(), Timestamp.from(control.now));
            };
        }

        private static Instant toInstant(Timestamp ts) {
            return ts == null ? null : ts.toInstant();
        }
    }
}
