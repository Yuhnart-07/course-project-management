package vn.edu.ptit.courseproject.assessment.milestone.support;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.edu.ptit.courseproject.academic.contracts.command.AuditLogWriter;
import vn.edu.ptit.courseproject.academic.contracts.dto.AccountSummary;
import vn.edu.ptit.courseproject.academic.contracts.dto.AuditEvent;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassInfo;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassPlan;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassState;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.academic.contracts.dto.Eligibility;
import vn.edu.ptit.courseproject.academic.contracts.dto.LecturerSummary;
import vn.edu.ptit.courseproject.academic.contracts.dto.RegistrationPolicy;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.contracts.query.AccountQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.LecturerQuery;
import vn.edu.ptit.courseproject.registration.contracts.command.BusinessExceptionCommand;
import vn.edu.ptit.courseproject.registration.contracts.dto.Assignment;
import vn.edu.ptit.courseproject.registration.contracts.dto.CapacitySummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.ClosureReadiness;
import vn.edu.ptit.courseproject.registration.contracts.dto.Evidence;
import vn.edu.ptit.courseproject.registration.contracts.dto.ExceptionSummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.ExceptionType;
import vn.edu.ptit.courseproject.registration.contracts.dto.GroupSummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.HistoryItem;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectContext;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectSummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.Resolution;
import vn.edu.ptit.courseproject.registration.contracts.dto.Scope;
import vn.edu.ptit.courseproject.registration.contracts.dto.StudentSummary;
import vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.BusinessExceptionQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.GroupQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.pagination.PageRequest;
import vn.edu.ptit.courseproject.shared.pagination.PageResult;
import vn.edu.ptit.courseproject.shared.pagination.ReportFilter;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

/**
 * Test doubles cho các hợp đồng M2/M3 đọc/ghi trực tiếp trên PostgreSQL testcontainer
 * để kiểm thử tích hợp thật cho Sub-module 1 (assessment/milestone).
 */
@TestConfiguration(proxyBeanMethods = false)
public class MilestoneTestSupport {

    public static final Instant FIXED_NOW = Instant.parse("2026-12-10T03:00:00Z"); // 2026-12-10 10:00 (+07:00)

    public static final long ADMIN_ID = 1L;
    public static final long COORD_ID = 2L;
    public static final long ADVISOR_ID = 3L;
    public static final long OTHER_LECTURER_ID = 4L;
    public static final long SV1_ID = 5L;
    public static final long SV2_ID = 6L;
    public static final long SV_OUTSIDE_ID = 7L;
    public static final long LOCKED_LECTURER_ID = 8L;

    public static final long CLASS_ID = 100L;
    public static final long CLOSED_CLASS_ID = 101L;

    public static final long GROUP_A_ID = 200L;
    public static final long GROUP_B_ID = 201L;
    public static final long GROUP_C_ID = 202L;

    public static final long PROJECT_A_ID = 300L; // IN_PROGRESS (no grading lock)
    public static final long PROJECT_B_ID = 301L; // IN_PROGRESS (no grading lock)
    public static final long PROJECT_C_ID = 302L; // GRADING (locked grade sheet)

    public static final long ASSIGNMENT_A_ID = 400L;
    public static final long ASSIGNMENT_B_ID = 401L;
    public static final long ASSIGNMENT_C_ID = 402L;

    public static final class TestControl {
        public boolean failAudit = false;
        public Instant now = FIXED_NOW;
        public boolean failOpportunityResolution;
    }

    @Bean
    TestControl testControl() {
        return new TestControl();
    }

    @Bean
    @Primary
    ServerTime testServerTime(TestControl control) {
        Clock mutableClock = new Clock() {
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
        return new ServerTime(mutableClock);
    }

    @Bean
    AccountQuery testAccountQuery(JdbcTemplate jdbc) {
        return new AccountQuery() {
            @Override public java.util.Map<Long,String> getStudentCodes(java.util.Set<Long> ids) { return java.util.Map.of(); }
            @Override public java.util.Map<String,Long> resolveStudentCodes(java.util.Set<String> codes) { return java.util.Map.of(); }
            @Override
            public AccountSummary getAccount(Long userId) {
                List<AccountSummary> rows = jdbc.query("""
                        select u.id, u.full_name, u.user_type, (a.enabled and not a.must_change_password) as ok
                        from users u join accounts a on a.user_id = u.id
                        where u.id = ?
                        """,
                        (rs, i) -> new AccountSummary(
                                rs.getLong("id"),
                                rs.getString("full_name"),
                                UserType.valueOf(rs.getString("user_type")),
                                rs.getBoolean("ok")),
                        userId);
                return rows.stream().findFirst()
                        .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
            }

            @Override
            public List<AccountSummary> getAccounts(Set<Long> userIds) {
                return userIds.stream().map(this::getAccount).toList();
            }

            @Override
            public boolean isAccountEnabled(Long userId) {
                Boolean ok = jdbc.queryForObject(
                        "select exists(select 1 from accounts where user_id = ? and enabled and not must_change_password)",
                        Boolean.class, userId);
                return Boolean.TRUE.equals(ok);
            }
        };
    }

    @Bean
    LecturerQuery testLecturerQuery(JdbcTemplate jdbc) {
        return new LecturerQuery() {
            @Override
            public Optional<LecturerSummary> getCoordinator(Long classId) {
                return jdbc.query("""
                        select u.id, u.full_name, cl.is_active, cl.max_supervised_groups
                        from coordinator_assignments ca
                        join class_lecturers cl on cl.class_id = ca.class_id and cl.lecturer_id = ca.lecturer_id
                        join users u on u.id = ca.lecturer_id
                        where ca.class_id = ? and ca.ended_at is null
                        """,
                        (rs, i) -> new LecturerSummary(rs.getLong("id"), rs.getString("full_name"),
                                rs.getBoolean("is_active"), rs.getInt("max_supervised_groups")),
                        classId).stream().findFirst();
            }

            @Override
            public List<LecturerSummary> getClassLecturers(Long classId) {
                return List.of();
            }

            @Override
            public Eligibility getLecturerEligibility(Long classId, Long lecturerId) {
                return new Eligibility(true, true, 10);
            }

            @Override
            public boolean isCurrentCoordinator(Long classId, Long lecturerId) {
                Boolean ok = jdbc.queryForObject("""
                        select exists(
                            select 1 from coordinator_assignments
                            where class_id = ? and lecturer_id = ? and ended_at is null
                        )
                        """, Boolean.class, classId, lecturerId);
                return Boolean.TRUE.equals(ok);
            }
        };
    }

    @Bean
    ClassQuery testClassQuery(JdbcTemplate jdbc, CurrentUser currentUser,
                              AccountQuery accounts, LecturerQuery lecturers) {
        return new ClassQuery() {
            @Override public java.util.List<Long> listAdminClassIds() {
                return jdbc.queryForList("select id from course_classes order by code",Long.class);
            }
            private void requireClassView(Long classId) {
                Long actor = currentUser.requireUserId();
                AccountSummary acc = accounts.getAccount(actor);
                if (!acc.enabled()) {
                    throw new ContractException(ErrorCode.ACCESS_DENIED);
                }
                if (acc.userType() == UserType.ADMIN) {
                    return;
                }
                if (lecturers.isCurrentCoordinator(classId, actor)) {
                    return;
                }
                Boolean inClass = jdbc.queryForObject("""
                        select exists(select 1 from class_lecturers where class_id = ? and lecturer_id = ? and is_active)
                            or exists(select 1 from class_students where class_id = ? and student_id = ? and in_scope)
                            or exists(
                                select 1 from projects p
                                join student_groups g on g.id = p.group_id
                                join lateral (
                                    select sa.lecturer_id from supervisor_assignments sa
                                    where sa.project_id = p.id and sa.ended_at is not null
                                    order by sa.ended_at desc, sa.id desc limit 1
                                ) last_sa on true
                                where g.class_id = ? and p.status in ('COMPLETED', 'NOT_COMPLETED')
                                  and last_sa.lecturer_id = ?
                            )
                        """, Boolean.class, classId, actor, classId, actor, classId, actor);
                if (!Boolean.TRUE.equals(inClass)) {
                    throw new ContractException(ErrorCode.ACCESS_DENIED);
                }
            }

            @Override
            public ClassInfo getClassInfo(Long classId) {
                requireClassView(classId);
                List<ClassInfo> rows = jdbc.query("""
                        select id, code, course_id, semester_id, status from course_classes where id = ?
                        """,
                        (rs, i) -> new ClassInfo(rs.getLong("id"), rs.getString("code"),
                                rs.getLong("course_id"), rs.getLong("semester_id"),
                                ClassStatus.valueOf(rs.getString("status"))),
                        classId);
                return rows.stream().findFirst()
                        .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
            }

            @Override
            public RegistrationPolicy getRegistrationPolicy(Long classId) {
                requireClassView(classId);
                return jdbc.queryForObject("""
                        select id, min_members, max_members, registration_opens_at, registration_due_at,
                               resubmission_due_at, review_due_at, registration_actual_open_at
                        from course_classes where id = ?
                        """,
                        (rs, i) -> new RegistrationPolicy(
                                rs.getLong("id"),
                                rs.getInt("min_members"),
                                rs.getInt("max_members"),
                                toInstant(rs.getTimestamp("registration_opens_at")),
                                toInstant(rs.getTimestamp("registration_due_at")),
                                toInstant(rs.getTimestamp("resubmission_due_at")),
                                toInstant(rs.getTimestamp("review_due_at")),
                                toInstant(rs.getTimestamp("registration_actual_open_at")),
                                java.time.Duration.ofHours(48)),
                        classId);
            }

            @Override
            public ClassPlan getClassPlan(Long classId) {
                requireClassView(classId);
                return jdbc.queryForObject("""
                        select id, plan_starts_at, plan_ends_at, review_due_at from course_classes where id = ?
                        """,
                        (rs, i) -> new ClassPlan(
                                rs.getLong("id"),
                                toInstant(rs.getTimestamp("plan_starts_at")),
                                toInstant(rs.getTimestamp("plan_ends_at")),
                                toInstant(rs.getTimestamp("review_due_at"))),
                        classId);
            }

            @Override
            public boolean isRegistrationOpeningTask(Long classId) { return false; }

            @Override
            public ClassState getClassState(Long classId) {
                requireClassView(classId);
                return jdbc.queryForObject("""
                        select status, active_at, registration_actual_open_at, rubric_locked_at, closed_at
                        from course_classes where id = ? for update
                        """,
                        (rs, i) -> new ClassState(
                                ClassStatus.valueOf(rs.getString("status")),
                                toInstant(rs.getTimestamp("active_at")),
                                toInstant(rs.getTimestamp("registration_actual_open_at")),
                                toInstant(rs.getTimestamp("rubric_locked_at")),
                                toInstant(rs.getTimestamp("closed_at"))),
                        classId);
            }
        };
    }

    @Bean
    GroupQuery testGroupQuery(JdbcTemplate jdbc) {
        return new GroupQuery() {
            @Override
            public GroupSummary getGroup(Long groupId) {
                return jdbc.query("""
                        select class_id, name, leader_id, membership_locked_at, dissolved_at
                        from student_groups where id=?
                        """, (rs, i) -> new GroupSummary(groupId, rs.getLong("class_id"),
                        rs.getString("name"), rs.getLong("leader_id"),
                        toInstant(rs.getTimestamp("membership_locked_at")), toInstant(rs.getTimestamp("dissolved_at"))),
                        groupId).stream().findFirst()
                        .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
            }

            @Override
            public List<StudentSummary> getLockedMembers(Long projectId) {
                var lockRows = jdbc.query("""
                        select g.membership_locked_at from projects p
                        join student_groups g on g.id = p.group_id
                        where p.id = ?
                        """, (rs, i) -> rs.getTimestamp("membership_locked_at"), projectId);
                if (lockRows.isEmpty()) {
                    throw new ContractException(ErrorCode.RESOURCE_NOT_FOUND);
                }
                if (lockRows.get(0) == null) {
                    throw new ContractException(ErrorCode.INVALID_STATE);
                }
                return jdbc.query("""
                        select sp.user_id, sp.student_code, u.full_name, cs.in_scope
                        from projects p
                        join student_groups g on g.id = p.group_id
                        join group_members gm on gm.group_id = g.id and gm.ended_at is null
                        join student_profiles sp on sp.user_id = gm.student_id
                        join users u on u.id = gm.student_id
                        join class_students cs on cs.class_id = g.class_id and cs.student_id = gm.student_id
                        where p.id = ?
                        order by sp.student_code asc, sp.user_id asc
                        """,
                        (rs, i) -> new StudentSummary(
                                rs.getLong("user_id"),
                                rs.getString("student_code"),
                                rs.getString("full_name"),
                                rs.getBoolean("in_scope")),
                        projectId);
            }

            @Override
            public boolean isOfficialMember(Long projectId, Long studentId) {
                Boolean ok = jdbc.queryForObject("""
                        select exists(
                            select 1 from projects p
                            join group_members gm on gm.group_id = p.group_id
                            where p.id = ? and gm.student_id = ? and gm.ended_at is null
                        )
                        """, Boolean.class, projectId, studentId);
                return Boolean.TRUE.equals(ok);
            }
        };
    }

    @Bean
    vn.edu.ptit.courseproject.registration.contracts.command.ProjectLockCommand testProjectLocks(JdbcTemplate jdbc) {
        return new vn.edu.ptit.courseproject.registration.contracts.command.ProjectLockCommand() {
            /** Khóa một hồ sơ đồ án ({@code projects FOR UPDATE}) trước khi khóa mốc nộp hoặc bảng điểm. */
            public void lockProject(Long projectId) {
                jdbc.query("select id from projects where id = ? for update", rs -> { }, projectId);
            }

            /** Khóa toàn bộ hồ sơ chưa giải tán của lớp theo thứ tự ID tăng dần (dùng khi gia hạn chung toàn lớp). */
            public void lockClassProjects(Long classId) {
                jdbc.query("""
                        select p.id
                        from projects p
                        join student_groups g on g.id = p.group_id
                        where g.class_id = ? and g.dissolved_at is null
                        order by p.id asc
                        for update of p
                        """, rs -> { }, classId);
            }
        };
    }

    @Bean
    ProjectQuery testProjectQuery(JdbcTemplate jdbc, CurrentUser currentUser,
                                  AccountQuery accounts, LecturerQuery lecturers,
                                  GroupQuery groups, AssignmentQuery assignments) {
        return new ProjectQuery() {
            @Override public List<vn.edu.ptit.courseproject.registration.contracts.dto.AssessmentProject> getAssessmentProjects(Long classId) {
                long actor=currentUser.requireUserId();
                boolean monitor=accounts.getAccount(actor).userType()==vn.edu.ptit.courseproject.academic.contracts.dto.UserType.ADMIN
                        || lecturers.isCurrentCoordinator(classId,actor);
                return jdbc.query("""
                select p.id project_id, g.name group_name, p.status, sa.id assignment_id,
                       exists(select 1 from supervisor_assignments prev where prev.project_id=p.id) ever_assigned
                from projects p
                join student_groups g on g.id = p.group_id
                left join lateral (
                    select a.id, a.lecturer_id
                    from supervisor_assignments a
                    where a.project_id = p.id
                      and (
                          (p.status in ('COMPLETED', 'NOT_COMPLETED') and a.ended_at is not null
                           and not exists (select 1 from supervisor_assignments cur where cur.project_id = p.id and cur.ended_at is null))
                          or (p.status not in ('COMPLETED', 'NOT_COMPLETED') and a.ended_at is null)
                      )
                    order by a.ended_at desc nulls first, a.started_at desc, a.id desc
                    limit 1
                ) sa on true
                where g.class_id = ? and g.dissolved_at is null
                and (? or sa.lecturer_id=?)
                order by g.name, p.id
                """, (rs,i) -> new vn.edu.ptit.courseproject.registration.contracts.dto.AssessmentProject(
                        rs.getLong(1),rs.getString(2),ProjectStatus.valueOf(rs.getString(3)),
                        rs.getObject(4,Long.class),rs.getBoolean(5)),classId,monitor,actor);
            }

            @Override public List<vn.edu.ptit.courseproject.registration.contracts.dto.StudentSummary> getAssessmentStudents(Long classId, java.util.Set<Long> ids) {
                return new org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate(jdbc).query("""
                        select distinct m.student_id, sp.student_code, u.full_name, cs.in_scope
                        from projects p join student_groups g on g.id=p.group_id
                        join group_members m on m.group_id=g.id and m.ended_at is null
                        join class_students cs on cs.class_id=g.class_id and cs.student_id=m.student_id
                        join student_profiles sp on sp.user_id=m.student_id join users u on u.id=m.student_id
                        where g.class_id=:classId and g.dissolved_at is null and p.id in (:ids)
                        """, java.util.Map.of("classId",classId,"ids",ids),
                        (rs,i)->new vn.edu.ptit.courseproject.registration.contracts.dto.StudentSummary(rs.getLong(1),rs.getString(2),rs.getString(3),rs.getBoolean(4)));
            }

            @Override
            public ProjectContext getProject(Long projectId) {
                List<ProjectContext> rows = jdbc.query("""
                        select p.id, g.class_id, p.group_id, p.topic_id, p.status, p.version,
                               sa.id as assignment_id, sa.lecturer_id as supervisor_id
                        from projects p
                        join student_groups g on g.id = p.group_id
                        left join supervisor_assignments sa on sa.project_id = p.id and sa.ended_at is null
                        where p.id = ?
                        """,
                        (rs, i) -> new ProjectContext(
                                rs.getLong("id"),
                                rs.getLong("class_id"),
                                rs.getLong("group_id"),
                                (Long) rs.getObject("topic_id"),
                                ProjectStatus.valueOf(rs.getString("status")),
                                rs.getInt("version"),
                                (Long) rs.getObject("assignment_id"),
                                (Long) rs.getObject("supervisor_id")),
                        projectId);
                ProjectContext ctx = rows.stream().findFirst()
                        .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));

                Long actor = currentUser.requireUserId();
                AccountSummary acc = accounts.getAccount(actor);
                if (!acc.enabled()) {
                    throw new ContractException(ErrorCode.ACCESS_DENIED);
                }
                boolean finalAdvisor = (ctx.status() == ProjectStatus.COMPLETED
                        || ctx.status() == ProjectStatus.NOT_COMPLETED)
                        && assignments.getFinalAssignment(projectId)
                                .filter(a -> actor.equals(a.lecturerId()))
                                .isPresent();
                boolean allowed = acc.userType() == UserType.ADMIN
                        || lecturers.isCurrentCoordinator(ctx.classId(), actor)
                        || actor.equals(ctx.supervisorId())
                        || finalAdvisor
                        || groups.isOfficialMember(projectId, actor);
                if (!allowed) {
                    throw new ContractException(ErrorCode.ACCESS_DENIED);
                }
                return ctx;
            }

            @Override
            public PageResult<HistoryItem> getProjectHistory(Long projectId, PageRequest page) {
                getProject(projectId);
                Long total = jdbc.queryForObject(
                        "select count(*) from registrations where project_id = ?", Long.class, projectId);
                long safeTotal = total == null ? 0L : total;
                long offset = (long) page.page() * page.size();
                List<HistoryItem> items = jdbc.query("""
                        select id, revision_no, title_snapshot, description_snapshot, objectives_snapshot, scope_snapshot, submitted_at
                        from registrations
                        where project_id = ?
                        order by revision_no desc
                        limit ? offset ?
                        """,
                        (rs, i) -> {
                            long regId = rs.getLong("id");
                            var decisions = jdbc.query("""
                                    select decision, decided_at, reason, notified_at, resubmit_due_at,
                                           extract(epoch from required_resend_duration)::bigint as resend_seconds
                                    from review_decisions
                                    where registration_id = ?
                                    order by decided_at asc, id asc
                                    """,
                                    (drs, di) -> new vn.edu.ptit.courseproject.registration.contracts.dto.ReviewDecision(
                                            vn.edu.ptit.courseproject.registration.contracts.dto.Decision.valueOf(
                                                    drs.getString("decision")),
                                            toInstant(drs.getTimestamp("decided_at")),
                                            drs.getString("reason"),
                                            toInstant(drs.getTimestamp("notified_at")),
                                            toInstant(drs.getTimestamp("resubmit_due_at")),
                                            drs.getObject("resend_seconds") == null ? null
                                                    : java.time.Duration.ofSeconds(drs.getLong("resend_seconds"))),
                                    regId);
                            Instant effectiveDue = decisions.stream()
                                    .map(vn.edu.ptit.courseproject.registration.contracts.dto.ReviewDecision::resubmitDueAt)
                                    .filter(java.util.Objects::nonNull)
                                    .reduce((first, second) -> second)
                                    .orElse(null);
                            return new HistoryItem(
                                    rs.getInt("revision_no"),
                                    new vn.edu.ptit.courseproject.registration.contracts.dto.RegistrationSnapshot(
                                            rs.getString("title_snapshot"),
                                            rs.getString("description_snapshot"),
                                            rs.getString("objectives_snapshot"),
                                            rs.getString("scope_snapshot")),
                                    toInstant(rs.getTimestamp("submitted_at")),
                                    decisions,
                                    effectiveDue);
                        },
                        projectId, page.size(), offset);
                return new PageResult<>(items, safeTotal);
            }

            @Override
            public ProjectSummary getClassProjectSummary(Long classId, ReportFilter filter) {
                throw new UnsupportedOperationException();
            }

            @Override
            public ClosureReadiness getClosureReadiness(Long classId) {
                throw new UnsupportedOperationException();
            }
        };
    }

    @Bean
    AssignmentQuery testAssignmentQuery(JdbcTemplate jdbc) {
        return new AssignmentQuery() {
            @Override public java.util.List<vn.edu.ptit.courseproject.registration.contracts.dto.AssignmentOption> getVisibleAssignments(Long classId) {
                return java.util.List.of();
            }
            @Override
            public Optional<Assignment> getCurrentAssignment(Long projectId) {
                return jdbc.query("""
                        select id, lecturer_id, started_at, ended_at
                        from supervisor_assignments
                        where project_id = ? and ended_at is null
                        """,
                        (rs, i) -> new Assignment(
                                rs.getLong("id"),
                                rs.getLong("lecturer_id"),
                                toInstant(rs.getTimestamp("started_at")),
                                toInstant(rs.getTimestamp("ended_at"))),
                        projectId).stream().findFirst();
            }

            @Override
            public Optional<Assignment> getFinalAssignment(Long projectId) {
                return jdbc.query("""
                        select sa.id, sa.lecturer_id, sa.started_at, sa.ended_at
                        from supervisor_assignments sa
                        join projects p on p.id = sa.project_id
                        where sa.project_id = ?
                          and p.status in ('COMPLETED', 'NOT_COMPLETED')
                          and sa.ended_at is not null
                        order by sa.ended_at desc, sa.id desc
                        limit 1
                        """,
                        (rs, i) -> new Assignment(
                                rs.getLong("id"),
                                rs.getLong("lecturer_id"),
                                toInstant(rs.getTimestamp("started_at")),
                                toInstant(rs.getTimestamp("ended_at"))),
                        projectId).stream().findFirst();
            }

            @Override
            public CapacitySummary getCapacitySummary(Long classId) {
                throw new UnsupportedOperationException();
            }
        };
    }

    @Bean
    BusinessExceptionQuery testExceptionQuery(JdbcTemplate jdbc) {
        return new BusinessExceptionQuery() {
            @Override
            public List<ExceptionSummary> getOpenExceptions(Long classId) {
                return jdbc.query("""
                        select id, class_id, project_id, student_id, exception_type, reason, recorded_at
                        from business_exceptions
                        where class_id = ? and resolved_at is null
                        order by id asc
                        """,
                        (rs, i) -> new ExceptionSummary(
                                rs.getLong("id"),
                                new Scope(rs.getLong("class_id"),
                                        (Long) rs.getObject("project_id"),
                                        (Long) rs.getObject("student_id")),
                                ExceptionType.valueOf(rs.getString("exception_type")),
                                rs.getString("reason"),
                                toInstant(rs.getTimestamp("recorded_at"))),
                        classId);
            }

            @Override
            public List<ExceptionSummary> getRelevantExceptions(Scope scope) {
                return jdbc.query("""
                        select id, class_id, project_id, student_id, exception_type, reason, recorded_at
                        from business_exceptions
                        where class_id = ? and resolved_at is null
                          and ((project_id is null and student_id is null) or project_id = ?)
                        order by id asc
                        """,
                        (rs, i) -> new ExceptionSummary(
                                rs.getLong("id"),
                                new Scope(rs.getLong("class_id"),
                                        (Long) rs.getObject("project_id"),
                                        (Long) rs.getObject("student_id")),
                                ExceptionType.valueOf(rs.getString("exception_type")),
                                rs.getString("reason"),
                                toInstant(rs.getTimestamp("recorded_at"))),
                        scope.classId(), scope.projectId());
            }
        };
    }

    @Bean
    BusinessExceptionCommand testExceptionCommand(JdbcTemplate jdbc, CurrentUser currentUser,
                                                  TestControl control) {
        return new BusinessExceptionCommand() {
            @Override
            public ExceptionSummary recordRegistrationOpeningBlock(Long classId, Evidence evidence) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Resolution resolveRegistrationOpeningBlock(Long classId, Instant actualOpenAt, Evidence evidence) {
                throw new UnsupportedOperationException();
            }

            @Override
            public ExceptionSummary recordPlanAdjustment(Scope scope, Evidence evidence) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Resolution resolvePlanAdjustment(Scope scope, Long exceptionId, Evidence evidence) {
                throw new UnsupportedOperationException();
            }

            @Override
            public ExceptionSummary recordSubmissionOpportunityIssue(Long projectId, Long assignmentId, Evidence evidence) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Resolution resolveSubmissionOpportunityIssue(Long projectId, Long exceptionId, Evidence evidence) {
                if (control.failOpportunityResolution) {
                    throw new IllegalStateException("Simulated exception resolution failure");
                }
                int updated = jdbc.update("""
                        update business_exceptions
                        set resolved_by = ?, resolved_at = ?, resolution_note = ?, updated_at = ?
                        where id = ? and project_id = ? and exception_type = 'LATE_ASSIGNMENT_SUBMISSION'
                          and resolved_at is null
                        """,
                        currentUser.requireUserId(),
                        java.sql.Timestamp.from(control.now),
                        evidence.reason(),
                        java.sql.Timestamp.from(control.now),
                        exceptionId,
                        projectId);
                if (updated != 1) {
                    throw new ContractException(ErrorCode.VERSION_CONFLICT);
                }
                return new Resolution(exceptionId, control.now, evidence.reason());
            }
        };
    }

    @Bean
    AuditLogWriter testAuditLogWriter(JdbcTemplate jdbc, CurrentUser currentUser, TestControl control) {
        return event -> {
            if (control.failAudit) {
                throw new IllegalStateException("Simulated audit log failure");
            }
            jdbc.update("""
                    insert into audit_logs(actor_id, action, entity_type, entity_id, from_status, to_status, reason, occurred_at, details, created_at)
                    values (?, ?, ?, ?, ?, ?, ?, ?, ?::jsonb, ?)
                    """,
                    currentUser.requireUserId(),
                    event.action(),
                    event.entityType(),
                    event.entityId(),
                    event.fromStatus(),
                    event.toStatus(),
                    event.reason(),
                    java.sql.Timestamp.from(control.now),
                    event.details(),
                    java.sql.Timestamp.from(control.now));
        };
    }

    public static void resetAndSeed(JdbcTemplate jdbc) {
        jdbc.execute("""
                truncate audit_logs, business_exceptions, grade_returns, grade_finalization_items,
                         grade_finalizations, grade_items, grade_sheets, request_deduplications,
                         feedbacks, submissions, milestone_extensions, milestones,
                         project_closures, supervisor_assignments, topic_approvals,
                         registration_extensions, review_decisions, registrations, projects,
                         topics, group_invitations, group_members, student_groups, class_students,
                         rubric_criteria, coordinator_assignments, class_lecturers, course_classes,
                         courses, semesters, student_profiles, accounts, users
                restart identity cascade
                """);

        // Users & Accounts
        insertUser(jdbc, ADMIN_ID, "admin@ptit.edu.vn", "Phòng Giáo vụ", "ADMIN", "admin", true);
        insertUser(jdbc, COORD_ID, "coord@ptit.edu.vn", "GV Phụ trách", "LECTURER", "coord", true);
        insertUser(jdbc, ADVISOR_ID, "advisor@ptit.edu.vn", "GV Hướng dẫn", "LECTURER", "advisor", true);
        insertUser(jdbc, OTHER_LECTURER_ID, "other@ptit.edu.vn", "GV Khác", "LECTURER", "other", true);
        insertUser(jdbc, SV1_ID, "sv1@ptit.edu.vn", "Sinh viên 1", "STUDENT", "sv1", true);
        insertUser(jdbc, SV2_ID, "sv2@ptit.edu.vn", "Sinh viên 2", "STUDENT", "sv2", true);
        insertUser(jdbc, SV_OUTSIDE_ID, "sv3@ptit.edu.vn", "Sinh viên Ngoài", "STUDENT", "sv3", true);
        insertUser(jdbc, LOCKED_LECTURER_ID, "locked@ptit.edu.vn", "GV Bị khóa", "LECTURER", "locked", false);

        jdbc.update("insert into student_profiles(user_id, student_code, created_at, updated_at) values (?,?,now(),now())", SV1_ID, "SV001");
        jdbc.update("insert into student_profiles(user_id, student_code, created_at, updated_at) values (?,?,now(),now())", SV2_ID, "SV002");
        jdbc.update("insert into student_profiles(user_id, student_code, created_at, updated_at) values (?,?,now(),now())", SV_OUTSIDE_ID, "SV003");

        // Semester & Course
        jdbc.update("insert into semesters(id, code, name, starts_on, ends_on, created_at, updated_at) values (1,'HK1','Học kỳ 1','2026-09-01','2027-01-31',now(),now())");
        jdbc.update("insert into courses(id, code, name, active, created_at, updated_at) values (1,'INT1306','Đồ án CNPM',true,now(),now())");

        // Classes: plan 2026-10-01 .. 2026-12-31, reviewDueAt 2026-10-20
        jdbc.update("""
                insert into course_classes(
                    id, course_id, semester_id, code, min_members, max_members, status,
                    resend_duration, active_at, registration_actual_open_at, rubric_locked_at,
                    registration_opens_at, registration_due_at, resubmission_due_at, review_due_at,
                    plan_starts_at, plan_ends_at, created_at, updated_at)
                values (?,1,1,'L05-TEST',2,3,'ACTIVE', interval '48 hours',
                        '2026-10-01T00:00:00Z','2026-10-02T00:00:00Z','2026-10-02T00:00:00Z',
                        '2026-10-02T00:00:00Z','2026-10-10T00:00:00Z','2026-10-15T00:00:00Z','2026-10-20T00:00:00Z',
                        '2026-10-01T00:00:00Z','2026-12-31T16:59:00Z',now(),now())
                """, CLASS_ID);

        jdbc.update("""
                insert into course_classes(
                    id, course_id, semester_id, code, min_members, max_members, status,
                    resend_duration, active_at, registration_actual_open_at, rubric_locked_at, closed_at,
                    registration_opens_at, registration_due_at, resubmission_due_at, review_due_at,
                    plan_starts_at, plan_ends_at, created_at, updated_at)
                values (?,1,1,'L06-CLOSED',2,3,'CLOSED', interval '48 hours',
                        '2026-09-01T00:00:00Z','2026-09-02T00:00:00Z','2026-09-02T00:00:00Z','2026-12-01T00:00:00Z',
                        '2026-09-02T00:00:00Z','2026-09-10T00:00:00Z','2026-09-15T00:00:00Z','2026-09-20T00:00:00Z',
                        '2026-09-01T00:00:00Z','2026-12-31T16:59:00Z',now(),now())
                """, CLOSED_CLASS_ID);

        // Lecturers & Coordinators
        jdbc.update("insert into class_lecturers(class_id, lecturer_id, max_supervised_groups, is_active, created_at, updated_at) values (?,?,10,true,now(),now())", CLASS_ID, COORD_ID);
        jdbc.update("insert into class_lecturers(class_id, lecturer_id, max_supervised_groups, is_active, created_at, updated_at) values (?,?,10,true,now(),now())", CLASS_ID, ADVISOR_ID);
        jdbc.update("insert into class_lecturers(class_id, lecturer_id, max_supervised_groups, is_active, created_at, updated_at) values (?,?,10,true,now(),now())", CLOSED_CLASS_ID, COORD_ID);
        jdbc.update("insert into coordinator_assignments(id, class_id, lecturer_id, assigned_by, started_at, created_at, updated_at) values (1,?,?,?,'2026-10-01T00:00:00Z',now(),now())", CLASS_ID, COORD_ID, ADMIN_ID);
        jdbc.update("insert into coordinator_assignments(id, class_id, lecturer_id, assigned_by, started_at, created_at, updated_at) values (2,?,?,?,'2026-09-01T00:00:00Z',now(),now())", CLOSED_CLASS_ID, COORD_ID, ADMIN_ID);

        // Class students
        jdbc.update("insert into class_students(class_id, student_id, in_scope, created_at, updated_at) values (?,?,true,now(),now())", CLASS_ID, SV1_ID);
        jdbc.update("insert into class_students(class_id, student_id, in_scope, created_at, updated_at) values (?,?,true,now(),now())", CLASS_ID, SV2_ID);
        jdbc.update("insert into class_students(class_id, student_id, in_scope, created_at, updated_at) values (?,?,true,now(),now())", CLASS_ID, SV_OUTSIDE_ID);

        // Topics
        jdbc.update("insert into topics(id, class_id, title, description, max_groups, source, active, created_at, updated_at) values (10,?,'Đề tài A','Mô tả',1,'CATALOG',true,now(),now())", CLASS_ID);
        jdbc.update("insert into topics(id, class_id, title, description, max_groups, source, active, created_at, updated_at) values (11,?,'Đề tài B','Mô tả',1,'CATALOG',true,now(),now())", CLASS_ID);
        jdbc.update("insert into topics(id, class_id, title, description, max_groups, source, active, created_at, updated_at) values (12,?,'Đề tài C','Mô tả',1,'CATALOG',true,now(),now())", CLASS_ID);

        // Groups & Members
        jdbc.update("insert into student_groups(id, class_id, name, leader_id, membership_locked_at, created_at, updated_at) values (?,?, 'Nhóm A', ?, '2026-10-05T00:00:00Z', now(), now())", GROUP_A_ID, CLASS_ID, SV1_ID);
        jdbc.update("insert into student_groups(id, class_id, name, leader_id, membership_locked_at, created_at, updated_at) values (?,?, 'Nhóm B', ?, '2026-10-05T00:00:00Z', now(), now())", GROUP_B_ID, CLASS_ID, SV2_ID);
        jdbc.update("insert into student_groups(id, class_id, name, leader_id, membership_locked_at, created_at, updated_at) values (?,?, 'Nhóm C', ?, '2026-10-05T00:00:00Z', now(), now())", GROUP_C_ID, CLASS_ID, SV_OUTSIDE_ID);

        jdbc.update("insert into group_members(id, group_id, student_id, class_id, joined_at, created_at, updated_at) values (1,?,?,?,'2026-10-03T00:00:00Z',now(),now())", GROUP_A_ID, SV1_ID, CLASS_ID);
        jdbc.update("insert into group_members(id, group_id, student_id, class_id, joined_at, created_at, updated_at) values (2,?,?,?,'2026-10-03T00:00:00Z',now(),now())", GROUP_B_ID, SV2_ID, CLASS_ID);
        jdbc.update("insert into group_members(id, group_id, student_id, class_id, joined_at, created_at, updated_at) values (3,?,?,?,'2026-10-03T00:00:00Z',now(),now())", GROUP_C_ID, SV_OUTSIDE_ID, CLASS_ID);

        // Projects
        jdbc.update("insert into projects(id, group_id, topic_id, status, version, created_at, updated_at) values (?,?,10,'IN_PROGRESS',1,now(),now())", PROJECT_A_ID, GROUP_A_ID);
        jdbc.update("insert into projects(id, group_id, topic_id, status, version, created_at, updated_at) values (?,?,11,'IN_PROGRESS',1,now(),now())", PROJECT_B_ID, GROUP_B_ID);
        jdbc.update("insert into projects(id, group_id, topic_id, status, version, created_at, updated_at) values (?,?,12,'GRADING',2,now(),now())", PROJECT_C_ID, GROUP_C_ID);

        // Supervisor assignments
        jdbc.update("insert into supervisor_assignments(id, project_id, lecturer_id, assigned_by, started_at, created_at, updated_at) values (?,?,?,?,'2026-10-21T00:00:00Z',now(),now())", ASSIGNMENT_A_ID, PROJECT_A_ID, ADVISOR_ID, COORD_ID);
        jdbc.update("insert into supervisor_assignments(id, project_id, lecturer_id, assigned_by, started_at, created_at, updated_at) values (?,?,?,?,'2026-10-21T00:00:00Z',now(),now())", ASSIGNMENT_B_ID, PROJECT_B_ID, ADVISOR_ID, COORD_ID);
        jdbc.update("insert into supervisor_assignments(id, project_id, lecturer_id, assigned_by, started_at, created_at, updated_at) values (?,?,?,?,'2026-10-21T00:00:00Z',now(),now())", ASSIGNMENT_C_ID, PROJECT_C_ID, ADVISOR_ID, COORD_ID);
    }

    private static void insertUser(JdbcTemplate jdbc, long id, String email, String name,
                                   String type, String username, boolean enabled) {
        jdbc.update("insert into users(id, email, full_name, user_type, created_at, updated_at) values (?,?,?,?,now(),now())",
                id, email, name, type);
        jdbc.update("""
                insert into accounts(user_id, username, password_hash, must_change_password, credentials_version, enabled, created_at, updated_at)
                values (?, ?, '$2a$10$dummyhashdummyhashdummyhashdummyhashdummyhashdummyhash', false, 1, ?, now(), now())
                """, id, username, enabled);
    }

    private static Instant toInstant(java.sql.Timestamp ts) {
        return ts == null ? null : ts.toInstant();
    }
}
