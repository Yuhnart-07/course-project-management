package vn.edu.ptit.courseproject.integration;

import java.nio.file.Path;
import java.util.UUID;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import vn.edu.ptit.courseproject.support.containers.PostgresTestContainer;
import vn.edu.ptit.courseproject.support.seed.SeedImporter;
import vn.edu.ptit.courseproject.support.seed.SeedSettings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@org.springframework.test.annotation.DirtiesContext
@Testcontainers
@SpringBootTest(properties = {"DEMO_SEED=false", "academic.registration-opener.initial-delay-ms=500",
        "academic.registration-opener.delay-ms=500"})
@AutoConfigureMockMvc(print = org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint.NONE)
class ThreeModuleContextTest {
    @Container static final PostgreSQLContainer postgres = PostgresTestContainer.create();
    @TempDir static Path storage;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry props) {
        props.add("spring.datasource.url", postgres::getJdbcUrl);
        props.add("spring.datasource.username", postgres::getUsername);
        props.add("spring.datasource.password", postgres::getPassword);
        props.add("submission.storage-root", () -> storage.resolve("files").toString());
    }

    private MockHttpSession login(MockMvc mvc, String username) throws Exception {
        return (MockHttpSession) mvc.perform(post("/login").with(csrf())
                        .param("username", username).param("password", password))
                .andExpect(redirectedUrl("/dashboard")).andReturn().getRequest().getSession(false);
    }

    @Test
    void everyRoleLandsOnDashboardAndCanOpenProfile(@Autowired MockMvc mvc) throws Exception {
        for (String username : java.util.List.of("admin01", "gv03", "gv07", "sv01")) {
            var session = login(mvc, username);
            mvc.perform(get("/login").session(session))
                    .andExpect(redirectedUrl("/dashboard"));
            mvc.perform(get("/dashboard").session(session))
                    .andExpect(status().isOk())
                    .andExpect(content().string(org.hamcrest.Matchers.containsString(
                            "<a href=\"/profile\">Thông tin cá nhân</a>")));
            mvc.perform(get("/profile").session(session))
                    .andExpect(status().isOk())
                    .andExpect(view().name("academic/authentication/profile"));
        }
    }

    @Test
    void selectedClassSurvivesNavigationWithoutShowingAnotherClassResult(
            @Autowired MockMvc mvc, @Autowired DataSource source) throws Exception {
        var db = new JdbcTemplate(source);
        Long active = db.queryForObject("select id from course_classes where code='L05'", Long.class);
        Long first = db.queryForObject("select id from course_classes where code='L01'", Long.class);
        var admin = login(mvc, "admin01");
        mvc.perform(get("/dashboard").session(admin))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Đang hoạt động")));
        mvc.perform(get("/dashboard").session(admin).param("classId", active.toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("/reports/results?classId=" + active)));
        mvc.perform(get("/reports/results").session(admin))
                .andExpect(model().attribute("selectedClassId", active));
        var student = login(mvc, "sv01");
        mvc.perform(get("/dashboard").session(student).param("classId", first.toString()))
                .andExpect(status().isOk());
        mvc.perform(get("/reports/results").session(student))
                .andExpect(model().attribute("selectedClassId", first))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Điểm tổng kết"))));
        mvc.perform(get("/dashboard").session(student).param("classId", active.toString()))
                .andExpect(status().isForbidden());
    }

    private long project(JdbcTemplate db, String code, int group) {
        return db.queryForObject("""
                select p.id from projects p join student_groups g on g.id=p.group_id
                join course_classes c on c.id=g.class_id where c.code=? and g.name=?
                """, Long.class, code, "Nhóm " + group);
    }

    @Test
    void draftResultsStayEmpty(@Autowired MockMvc mvc, @Autowired DataSource source) throws Exception {
        var session = login(mvc, "sv43");
        var db = new JdbcTemplate(source);
        long id = project(db, "L03", 1);
        assertThat(db.queryForObject("select status from projects where id=?", String.class, id)).isEqualTo("DRAFT");
        mvc.perform(get("/reports/results").session(session)).andExpect(status().isOk())
                .andExpect(model().attributeDoesNotExist("personalResult"));
        mvc.perform(get("/reports/results/personal/{id}", id).session(session)).andExpect(status().isForbidden());
    }

    @Test
    void rejectInconsistentResultClass(@Autowired MockMvc mvc, @Autowired DataSource source) throws Exception {
        var db = new JdbcTemplate(source);
        var session = login(mvc, "sv01");
        long id = project(db, "L06", 1);
        long other = db.queryForObject("select id from course_classes where code='L01'", Long.class);
        mvc.perform(get("/reports/results").session(session).param("projectId", "" + id)
                .param("classId", "" + other)).andExpect(status().isBadRequest());
        mvc.perform(get("/reports/results").session(session).param("projectId", "" + id))
                .andExpect(status().isOk()).andExpect(model().attribute("selectedClassId",
                        db.queryForObject("select id from course_classes where code='L06'", Long.class)))
                .andExpect(model().attributeExists("personalResult"));
    }

    @Test
    void coordinatorSeesOnlyOwnSupervision(@Autowired MockMvc mvc, @Autowired DataSource source) throws Exception {
        var db = new JdbcTemplate(source);
        var session = login(mvc, "gv07");
        var id = db.queryForObject("select id from course_classes where code='L05'", Long.class);
        var page = mvc.perform(get("/dashboard").session(session).param("classId", "" + id))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(page).contains("/classes/" + id + "/lifecycle",
                        "/projects/" + project(db, "L05", 4) + "/supervision",
                        "/projects/" + project(db, "L05", 8) + "/supervision")
                .doesNotContain("/projects/" + project(db, "L05", 1) + "/supervision");
    }

    @Test
    void unlockedClosureHasNoPrivateLinks(@Autowired MockMvc mvc, @Autowired DataSource source) throws Exception {
        var db = new JdbcTemplate(source);
        long id = project(db, "L03", 2);
        assertThat(db.update("update projects set status='NOT_COMPLETED' where id=? and status='DRAFT'", id)).isOne();
        try {
            for (String user : java.util.List.of("sv44", "sv45")) {
                var session = login(mvc, user);
                String history = "/lookup/projects/" + id + "/history";
                String submissions = "/projects/" + id + "/submissions";
                var page = mvc.perform(get("/dashboard").session(session)).andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString();
                assertThat(page).contains("Nhóm 2").doesNotContain(history, submissions);
                mvc.perform(get(history).session(session)).andExpect(status().isForbidden());
                mvc.perform(get(submissions).session(session)).andExpect(status().isForbidden());
            }
        } finally {
            db.update("update projects set status='DRAFT' where id=?", id);
        }
    }

    @Test
    void newClassToStudentGroup(@Autowired MockMvc mvc, @Autowired DataSource source)
            throws Exception {
        var db = new JdbcTemplate(source);
        var admin = login(mvc, "admin01");
        var lecturer = login(mvc, "gv01");
        var student = login(mvc, "sv01");
        mvc.perform(post("/admin/classes").session(admin).with(csrf()).param("code", "INTEGRATION01")
                .param("courseId", db.queryForObject("select id from courses where code='MH01'", String.class))
                .param("semesterId", db.queryForObject("select id from semesters where code='HK02'", String.class)))
                .andExpect(status().is3xxRedirection());
        Long id = db.queryForObject("select id from course_classes where code='INTEGRATION01'", Long.class);
        String lifecycle = "/classes/" + id + "/lifecycle";
        String root = "/registration/classes/" + id;
        String staff = db.queryForObject("select user_id from accounts where username='gv01'", String.class);
        for (String path : java.util.List.of("/lecturers", "/coordinator")) {
            mvc.perform(post("/admin/classes/" + id + path).session(admin).with(csrf()).param("lecturerId", staff))
                    .andExpect(status().is3xxRedirection());
        }
        String html = mvc.perform(get(root + "/enrollment").session(admin)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        var stamp = java.util.regex.Pattern.compile("name=\"stamp\"[^>]*value=\"([^\"]*)\"").matcher(html);
        assertThat(stamp.find()).isTrue();
        var codes = db.queryForList("""
                select student_code from student_profiles join accounts using(user_id)
                where username in ('sv01','sv02') order by username
                """,String.class);
        for (String invalid : java.util.List.of(codes.get(0) + ",unknown", codes.get(0) + "," + codes.get(0))) {
            mvc.perform(post(root + "/enrollment/update").session(admin).with(csrf())
                    .param("stamp", stamp.group(1)).param("add", invalid));
            assertThat(db.queryForObject("select count(*) from class_students where class_id=?", Integer.class,id)).isZero();
        }
        mvc.perform(post(root + "/enrollment/update").session(admin).with(csrf())
                .param("stamp", stamp.group(1)).param("add", String.join(",",codes)))
                .andExpect(status().is3xxRedirection());
        assertThat(db.queryForObject("select count(*) from class_students where class_id=?", Integer.class,id)).isEqualTo(2);
        var now = java.time.LocalDateTime.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh")).withNano(0).withSecond(0);
        for (String type : java.util.List.of("PROGRESS","FINAL")) {
            int day = type.equals("FINAL") ? 10 : 7;
            mvc.perform(post("/classes/" + id + "/milestones").session(lecturer).with(csrf())
                    .param("name", type).param("type", type).param("opensAt",now.plusDays(day).toString())
                    .param("dueAt",now.plusDays(day+2).toString()).param("allowLate","false"))
                    .andExpect(status().is3xxRedirection());
        }
        mvc.perform(post(lifecycle + "/policy").session(lecturer).with(csrf())
                .param("minMembers","2").param("maxMembers","3").param("resendDurationHours","48")
                .param("registrationOpensAt", now.minusMinutes(1).toString())
                .param("registrationDueAt", now.plusDays(2).toString())
                .param("resubmissionDueAt", now.plusDays(5).toString())
                .param("reviewDueAt", now.plusDays(6).toString())).andExpect(status().is3xxRedirection());
        mvc.perform(post(lifecycle + "/activate").session(lecturer).with(csrf())).andExpect(status().is3xxRedirection());
        // Wait for Spring's scheduler on its own thread with no authenticated request.
        org.awaitility.Awaitility.await().atMost(java.time.Duration.ofSeconds(15)).until(() ->
                Boolean.TRUE.equals(db.queryForObject(
                        "select registration_actual_open_at is not null from course_classes where id=?", Boolean.class, id)));
        Long milestone = db.queryForObject("select min(id) from milestones where class_id=?", Long.class, id);
        mvc.perform(get("/dashboard").session(lecturer).param("classId",id.toString())
                .param("milestoneId",milestone.toString())).andExpect(status().isOk());
        assertThat(db.queryForObject("select registration_actual_open_at is not null from course_classes where id=?",
                Boolean.class, id)).isTrue();
        mvc.perform(get("/classes/{id}/rubric", id).session(student)).andExpect(status().isOk());
        mvc.perform(post(root + "/group/create").session(student).with(csrf()).param("name","Nhóm tích hợp"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/dashboard").session(student).param("classId", id.toString()))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Nhóm tích hợp")));
    }

    @Test
    void oneRealProviderPerContract(@Autowired ApplicationContext context) throws Exception {
        var api = new org.springframework.core.io.ClassPathResource("contracts/public-api.txt");
        var names = api.getContentAsString(java.nio.charset.StandardCharsets.UTF_8).lines()
                .filter(line -> line.contains(".command.") || line.contains(".query.")).map(line -> line.split(" ")[0]).distinct().toList();
        assertThat(names).hasSize(20);
        for (String name : names) {
            String type = name.replaceFirst("[.]", ".contracts.");
            var beans = context.getBeansOfType(Class.forName("vn.edu.ptit.courseproject." + type));
            assertThat(beans).as(name).hasSize(1);
            assertThat(org.springframework.aop.support.AopUtils.getTargetClass(beans.values().iterator().next()).getName())
                    .startsWith("vn.edu.ptit.courseproject." + name.split("[.]")[0] + ".");
        }
    }

    private static final String password = UUID.randomUUID().toString();

    @org.junit.jupiter.api.BeforeAll
    static void prepare(@Autowired DataSource source) throws Exception {
        new SeedImporter(source, new BCryptPasswordEncoder(4))
                .load(new SeedSettings(storage.resolve("files"), java.time.Instant.now().truncatedTo(java.time.temporal.ChronoUnit.SECONDS), password));
    }

    @Test
    void scheduledOpeningChecksCapacityAndResolvesOnlyOnce(
            @Autowired vn.edu.ptit.courseproject.academic.courseclass.application.RegistrationOpeningScheduler task,
            @Autowired vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery classes,
            @Autowired DataSource source) {
        var db = new JdbcTemplate(source);
        Long id = db.queryForObject("select id from course_classes where code='L02'", Long.class);
        db.update("""
                update course_classes set registration_opens_at=now()-interval '1 day',
                registration_due_at=now()+interval '1 day', resubmission_due_at=now()+interval '2 days',
                review_due_at=now()+interval '3 days' where id=?
                """,id);
        String blocks = "select count(*) from business_exceptions where class_id=? "
                + "and exception_type='REGISTRATION_NOT_OPENED' and resolved_at is null";
        task.openDueRegistrations();
        task.openDueRegistrations();
        assertThat(db.queryForObject(blocks, Integer.class, id)).isOne();
        assertThat(classes.isRegistrationOpeningTask(id)).isFalse();
        db.update("update class_lecturers set is_active=true where class_id=?",id);
        task.openDueRegistrations();
        task.openDueRegistrations();
        assertThat(db.queryForObject(blocks, Integer.class, id)).isZero();
        assertThat(db.queryForObject("select registration_actual_open_at is not null and rubric_locked_at is not null "
                + "from course_classes where id=?", Boolean.class, id)).isTrue();
        assertThat(classes.isRegistrationOpeningTask(id)).isFalse();
    }

    @Test
    void coordinatorCanRequestButCannotDecide(@Autowired MockMvc mvc, @Autowired DataSource source)
            throws Exception {
        var db = new JdbcTemplate(source);
        Long id = db.queryForObject("select id from course_classes where code='L03'", Long.class);
        var session = (MockHttpSession) mvc.perform(post("/login").with(csrf())
                        .param("username", "gv03").param("password", password))
                .andExpect(redirectedUrl("/dashboard")).andReturn().getRequest().getSession(false);
        String path = "/classes/" + id + "/lifecycle";
        mvc.perform(get(path).session(session)).andExpect(status().isOk());
        mvc.perform(post(path + "/plan-adjustment").session(session).with(csrf()))
                .andExpect(status().isForbidden());
        for (int i=0; i<2; i++) {
            mvc.perform(post(path + "/plan-adjustment-request").session(session).with(csrf())
                    .param("reason", "Cần kéo dài thời gian xét duyệt thêm ba ngày để bố trí gửi lại"))
                    .andExpect(redirectedUrl(path));
        }
        mvc.perform(post(path + "/plan-adjustment-request").session(session).with(csrf())
                .param("reason", "Đề nghị khác")).andExpect(status().isBadRequest());
        assertThat(db.queryForObject("select count(*) from business_exceptions where class_id=? "
                + "and exception_type='PLAN_ADJUSTMENT' and resolved_at is null", Integer.class, id)).isOne();
    }

    @Test
    void historicalSupervisorCanReadPublishedResultsButNotLiveRubric(@Autowired MockMvc mvc,
            @Autowired DataSource source) throws Exception {
        var db = new JdbcTemplate(source);
        Long id = db.queryForObject("select id from course_classes where code='L06'", Long.class);
        db.update("update class_lecturers set is_active=false where class_id=? "
                + "and lecturer_id=(select user_id from accounts where username='gv07')", id);
        var session = (MockHttpSession) mvc.perform(post("/login").with(csrf())
                        .param("username", "gv07").param("password", password))
                .andExpect(redirectedUrl("/dashboard")).andReturn().getRequest().getSession(false);
        mvc.perform(get("/classes/{id}/rubric", id).session(session)).andExpect(status().isForbidden());
        Long progress = db.queryForObject("select min(id) from milestones where class_id=? and type='PROGRESS'",
                Long.class, id);
        mvc.perform(get("/reports/results").param("classId", id.toString())
                .param("milestoneId", progress.toString()).session(session)).andExpect(status().isBadRequest());
        mvc.perform(get("/dashboard").param("classId", id.toString()).session(session))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("/supervision")));
        mvc.perform(get("/reports/results").param("classId", id.toString()).session(session))
                .andExpect(status().isOk());
        var csv = mvc.perform(post("/reports/results/export").param("classId", id.toString())
                        .session(session).with(csrf()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(csv, java.nio.charset.StandardCharsets.UTF_8).lines().count()).isGreaterThan(1);
    }

    @Test
    void studentSessionCrossesAcademicAndRegistration(@Autowired MockMvc mvc, @Autowired DataSource source)
            throws Exception {
        var db = new JdbcTemplate(source);
        Long id = db.queryForObject("select id from course_classes where code='L06'", Long.class);
        mvc.perform(get("/login")).andExpect(status().isOk());
        mvc.perform(post("/login")).andExpect(status().isForbidden());
        var session = (MockHttpSession) mvc.perform(post("/login").with(csrf())
                        .param("username", "sv19").param("password", password))
                .andExpect(redirectedUrl("/dashboard")).andReturn().getRequest().getSession(false);
        db.update("""
                insert into course_classes(course_id, semester_id, code, status, created_at, updated_at)
                select c.course_id,c.semester_id,'OUTSIDE-'||n,'PREPARING',now(),now()
                from course_classes c cross join generate_series(1,201) n where c.id=?
                """,id);
        mvc.perform(get("/dashboard").param("classId", id.toString()).session(session))
                .andExpect(status().isOk());
        mvc.perform(get("/classes/{id}/rubric", id).session(session)).andExpect(status().isOk());
        mvc.perform(get("/classes/{id}/rubric", -1).session(session)).andExpect(status().isForbidden());
    }

    @Test
    void rootRouteNavigationAndPreBindingGuardsWorkAcrossThreeModules(
            @Autowired MockMvc mvc, @Autowired DataSource source) throws Exception {
        var db = new JdbcTemplate(source);
        Long l6Id = db.queryForObject("select id from course_classes where code='L06'", Long.class);

        // 1. GET / routing by session state (POST / stays protected)
        mvc.perform(get("/")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
        mvc.perform(post("/")).andExpect(status().isForbidden());

        var admin = login(mvc, "admin01");
        mvc.perform(get("/").session(admin)).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/dashboard"));

        Long tempUserId = db.queryForObject("select user_id from accounts where username='sv03'", Long.class);
        var tempSession = login(mvc, "sv03");
        try {
            db.update("update accounts set must_change_password=true where user_id=?", tempUserId);
            mvc.perform(get("/").session(tempSession))
                    .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/change-password"));
            // Account with must_change_password=true gets 403 before 400 on M1/M2 non-numeric routes
            mvc.perform(get("/registration/classes/abc/group").session(tempSession)).andExpect(status().isForbidden());
            mvc.perform(get("/classes/abc/milestones").session(tempSession)).andExpect(status().isForbidden());
        } finally {
            db.update("update accounts set must_change_password=false where user_id=?", tempUserId);
        }

        Long lockedUserId = db.queryForObject("select user_id from accounts where username='sv04'", Long.class);
        var lockedSession = login(mvc, "sv04");
        try {
            db.update("update accounts set enabled=false where user_id=?", lockedUserId);
            mvc.perform(get("/").session(lockedSession))
                    .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login?expired=1"));
        } finally {
            db.update("update accounts set enabled=true where user_id=?", lockedUserId);
        }

        // 2. Admin navigation: /publications linked on /dashboard and /admin/classes, single lifecycle button,
        //    and /publications provides /dashboard and /profile links
        String adminDashboard = mvc.perform(get("/dashboard").param("classId", l6Id.toString()).session(admin))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(adminDashboard).contains("/publications");
        String lifecycleHref = "href=\"/classes/" + l6Id + "/lifecycle\"";
        int first = adminDashboard.indexOf(lifecycleHref);
        assertThat(first).isGreaterThanOrEqualTo(0);
        assertThat(adminDashboard.indexOf(lifecycleHref, first + 1)).isEqualTo(-1);

        String classesPage = mvc.perform(get("/admin/classes").session(admin))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(classesPage).contains("/publications?classId=" + l6Id);

        String publicationsPage = mvc.perform(get("/publications").session(admin))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(publicationsPage).contains("href=\"/dashboard\"", "href=\"/profile\"", "href=\"/change-password\"");

        // 3. Student with COMPLETED project on L06 keeps read-only submissions link & sees /reports/results directly
        var completed = db.queryForMap("""
                select a.username, p.id as project_id
                from projects p
                join student_groups g on g.id=p.group_id
                join group_members m on m.group_id=g.id and m.ended_at is null
                join accounts a on a.user_id=m.student_id
                where g.class_id=? and p.status='COMPLETED'
                order by a.username limit 1
                """, l6Id);
        String studentUsername = (String) completed.get("username");
        Long completedProjectId = ((Number) completed.get("project_id")).longValue();
        var student = login(mvc, studentUsername);

        String studentDashboard = mvc.perform(get("/dashboard").param("classId", l6Id.toString()).session(student))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(studentDashboard).contains("/projects/" + completedProjectId + "/submissions");

        String submissionsPage = mvc.perform(get("/projects/{id}/submissions", completedProjectId).session(student))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(submissionsPage).contains("href=\"/dashboard?classId=" + l6Id + "\"", "href=\"/profile\"");

        String resultsPage = mvc.perform(get("/reports/results").session(student))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(resultsPage)
                .contains("Điểm tổng kết", "Thời điểm công bố")
                .doesNotContain("Hồ sơ đồ án #", "Chưa có kết quả được công bố");

        // 4. Pre-binding 403 before 400 on M2 & M1 non-numeric IDs
        mvc.perform(get("/registration/classes/abc/enrollment").session(student)).andExpect(status().isForbidden());
        mvc.perform(get("/registration/classes/abc/assignment").session(student)).andExpect(status().isForbidden());
        mvc.perform(get("/classes/abc/milestones").session(student)).andExpect(status().isForbidden());
        mvc.perform(get("/registration/classes/abc/group").session(admin)).andExpect(status().isForbidden());
        mvc.perform(get("/projects/abc/milestones").session(admin)).andExpect(status().isForbidden());

        // 5. Lecturer allocated to a class with 0 assigned projects can still open /dashboard?classId=...
        //    (safeCall catching inner ACCESS_DENIED must not poison an outer @Transactional boundary)
        Long zeroProjectClassId = db.queryForObject("""
                select cl.class_id
                from class_lecturers cl
                join accounts a on a.user_id=cl.lecturer_id
                where a.username='gv07' and cl.is_active=true
                  and not exists (
                    select 1 from supervisor_assignments sa
                    join projects p on p.id=sa.project_id
                    join student_groups g on g.id=p.group_id
                    where g.class_id=cl.class_id and sa.lecturer_id=cl.lecturer_id
                  )
                order by cl.class_id limit 1
                """, Long.class);
        assertThat(zeroProjectClassId).isNotNull();
        var gv07 = login(mvc, "gv07");
        mvc.perform(get("/dashboard").param("classId", zeroProjectClassId.toString()).session(gv07))
                .andExpect(status().isOk());
    }
}
