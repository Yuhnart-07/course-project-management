package vn.edu.ptit.courseproject.registration.group;

import java.time.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.ptit.courseproject.shared.time.ServerTime;
import vn.edu.ptit.courseproject.shared.pagination.*;
import vn.edu.ptit.courseproject.registration.registrationrequest.infrastructure.RegistrationReader;
import vn.edu.ptit.courseproject.registration.registrationrequest.infrastructure.ProjectTransitions;
import vn.edu.ptit.courseproject.registration.closure.infrastructure.ExceptionCommands;
import vn.edu.ptit.courseproject.registration.contracts.dto.*;
import java.util.*;
import java.util.concurrent.*;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.*;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;

import vn.edu.ptit.courseproject.academic.contracts.query.*;
import vn.edu.ptit.courseproject.academic.contracts.command.AuditLogWriter;
import vn.edu.ptit.courseproject.academic.contracts.dto.*;
import vn.edu.ptit.courseproject.support.containers.PostgresTestContainer;
import vn.edu.ptit.courseproject.support.security.TestSessions;
import vn.edu.ptit.courseproject.support.fixtures.UiEvidence;
import vn.edu.ptit.courseproject.shared.exception.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Testcontainers
@org.springframework.test.context.ActiveProfiles("registration-isolated")
@SpringBootTest(classes=GroupFlowTest.GroupContext.class, properties={"DEMO_SEED=false","courseproject.integration.registration-providers.enabled=false"})
@AutoConfigureMockMvc(print=org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint.NONE)
class GroupFlowTest {
    @org.springframework.context.annotation.Configuration(proxyBeanMethods=false)
    @org.springframework.context.annotation.Profile("registration-isolated")
    @org.springframework.boot.autoconfigure.EnableAutoConfiguration(exclude =
            org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration.class)
    @org.springframework.context.annotation.ComponentScan(basePackages = {
            "vn.edu.ptit.courseproject.registration", "vn.edu.ptit.courseproject.shared",
            "vn.edu.ptit.courseproject.config"}, excludeFilters = @org.springframework.context.annotation.ComponentScan.Filter(
                    type = org.springframework.context.annotation.FilterType.CUSTOM,
                    classes = org.springframework.boot.context.TypeExcludeFilter.class))
    static class GroupContext {}

    @Container static final PostgreSQLContainer PG = PostgresTestContainer.create();
    @Autowired MockMvc mvc;
    @Autowired JdbcClient client;
    @Autowired TransactionTemplate tx;
    @org.springframework.test.context.bean.override.mockito.MockitoSpyBean ServerTime time;
    @Autowired JdbcTemplate db;
    @MockitoBean AccountQuery accounts;
    @MockitoBean ClassQuery classes;
    @MockitoBean LecturerQuery lecturers;
    @MockitoBean vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery milestones;
    @MockitoBean AuditLogWriter audit;
    @MockitoBean vn.edu.ptit.courseproject.assessment.contracts.query.GradingQuery grading;
    @MockitoBean vn.edu.ptit.courseproject.assessment.contracts.command.GradingAssignmentCommand transfer;
    @MockitoBean vn.edu.ptit.courseproject.assessment.contracts.query.SubmissionQuery submissions;
    static final String URL = "/registration/classes/1/group";

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry p) {
        p.add("spring.datasource.url", PG::getJdbcUrl);
        p.add("spring.datasource.username", PG::getUsername);
        p.add("spring.datasource.password", PG::getPassword);
        p.add("spring.flyway.url", PG::getJdbcUrl);
        p.add("spring.flyway.user", PG::getUsername);
        p.add("spring.flyway.password", PG::getPassword);
    }

    @BeforeEach
    void setup() {
        db.execute("truncate users, semesters, courses restart identity cascade");
        db.execute("insert into semesters values(1,'HK','HK',current_date,current_date+90,now(),now())");
        db.execute("insert into courses values(1,'MH','MH',true,now(),now())");
        db.execute("insert into course_classes(id,course_id,semester_id,code,created_at,updated_at) values(1,1,1,'PTTK',now(),now())");
        for (long i=1; i<=4; i++) {
            db.update("insert into users(id,email,full_name,user_type,created_at,updated_at) values(?,?,?,'STUDENT',now(),now())",i,i+"@test.local","SV"+i);
            db.update("insert into student_profiles values(?,?,now(),now())",i,"SV"+i);
            db.update("insert into class_students(class_id,student_id,created_at,updated_at) values(1,?,now(),now())",i);
            when(accounts.getAccount(i)).thenReturn(new AccountSummary(i,"SV"+i,UserType.STUDENT,true));
        }
        when(accounts.isAccountEnabled(anyLong())).thenReturn(true);
        when(accounts.getAccounts(anySet())).thenAnswer(call -> call.<Set<Long>>getArgument(0)
                .stream().map(accounts::getAccount).toList());
        var start = Instant.now().minusSeconds(300);
        when(classes.getClassInfo(1L)).thenReturn(new ClassInfo(1L,"PTTK",1L,1L,ClassStatus.ACTIVE));
        when(classes.getClassState(1L)).thenReturn(new ClassState(ClassStatus.ACTIVE,start,start,start,null));
        when(classes.getRegistrationPolicy(1L)).thenReturn(new RegistrationPolicy(1L,2,3,start,
                start.plusSeconds(600),start.plusSeconds(300000),start.plusSeconds(400000),start,Duration.ofHours(48)));
        db.update("insert into users(id,email,full_name,user_type,created_at,updated_at) values(5,'gv@test.local','GV','LECTURER',now(),now())");
        when(accounts.getAccount(5L)).thenReturn(new AccountSummary(5L,"GV",UserType.LECTURER,true));
        when(lecturers.isCurrentCoordinator(1L,5L)).thenReturn(true);
    }

    @AfterEach
    void exportViews(TestInfo test) throws Exception {
        String root="/registration/classes/1/";
        if (test.getDisplayName().startsWith("coordinator")) {
            for (String path:List.of("topic","review/queue","assignment","closure")) {
                var html=mvc.perform(get(root+path).with(securityContext(TestSessions.forUser(5L))))
                        .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
                UiEvidence.write("m2-"+path.replace('/','-'),html);
            }
        }
    }

    String page(long actor) throws Exception {
        return mvc.perform(get(URL).with(securityContext(TestSessions.forUser(actor))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    int change(long actor, String op, long group, long target) throws Exception {
        return mvc.perform(post(URL+"/"+op).param("name","<Nhóm "+actor+">")
                .param("target",""+target).param("group",""+group)
                .with(securityContext(TestSessions.forUser(actor))).with(csrf()))
                .andReturn().getResponse().getStatus();
    }

    long number(String query) {
        return db.queryForObject(query,Long.class);
    }

    @Test void draftAndInvitationLifecycle() throws Exception {
        assertThat(page(1)).contains("Tạo nhóm nháp","name=\"_csrf\"");
        assertThat(change(1,"create",0,0)).isEqualTo(302);
        assertThat(number("select count(*) from projects where status='DRAFT'")).isOne();
        assertThat(page(1)).contains("&lt;Nhóm 1&gt;","Mời thành viên");
        UiEvidence.write("m2-group",page(1));
        assertThat(change(1,"invite",1,2)).isEqualTo(302);
        assertThat(page(2)).contains("Tham gia","Từ chối");
        assertThat(change(2,"accept",1,1)).isEqualTo(302);
        assertThat(page(1)).contains("SV2","Chuyển quyền");
        assertThat(change(2,"dissolve",1,0)).isEqualTo(403);
        assertThat(change(1,"transfer",1,2)).isEqualTo(302);
        assertThat(change(1,"leave",1,0)).isEqualTo(302);
        assertThat(change(2,"dissolve",1,0)).isEqualTo(302);
        assertThat(number("select count(*) from group_members where ended_at is null")).isZero();
        assertThat(number("select count(*) from projects")).isOne();
    }

    @Test void firstSubmissionLocksMembersAndPreservesSnapshot() throws Exception {
        String path = "/registration/classes/1/registration-request";
        assertThat(change(1,"create",0,0)).isEqualTo(302);
        mvc.perform(get(path).with(securityContext(TestSessions.forUser(1L))))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Lưu nháp")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Nhóm vẫn có thể tự đề xuất đề tài")));
        UiEvidence.write("m2-form",mvc.perform(get(path).with(securityContext(TestSessions.forUser(1L))))
                .andReturn().getResponse().getContentAsString());
        mvc.perform(post(path+"/draft").param("project","1").param("version","0").param("title","Nháp")
                .with(csrf()).with(securityContext(TestSessions.forUser(1L)))).andExpect(redirectedUrl(path));
        assertThat(change(1,"invite",1,2)).isEqualTo(302);
        assertThat(change(2,"accept",1,1)).isEqualTo(302);
        assertThat(change(1,"invite",1,3)).isEqualTo(302);
        var submit = post(path+"/submit").param("project","1").param("version","1").param("title","Đồ án")
                .param("description","Mô tả").param("objectives","Mục tiêu").param("scope","Phạm vi")
                .with(csrf()).with(securityContext(TestSessions.forUser(1L)));
        mvc.perform(submit).andExpect(redirectedUrl(path));
        mvc.perform(submit).andExpect(status().isConflict());
        assertThat(number("select count(*) from registrations where title_snapshot='Đồ án'")).isOne();
        assertThat(number("select count(*) from group_invitations where status='EXPIRED'")).isOne();
        assertThat(page(1)).contains("đã khóa").doesNotContain("Mời thành viên");
        assertThat(change(1,"remove",1,2)).isGreaterThanOrEqualTo(400);
    }

    @Test void coordinatorCanManageTopicsAndReviewLatestRevision() throws Exception {
        String root="/registration/classes/1/";
        var staff=securityContext(TestSessions.forUser(5L));
        mvc.perform(post(root+"topic/save").param("title","Đề tài A").param("description","Mô tả")
                .with(staff).with(csrf())).andExpect(redirectedUrl(root+"topic"));
        mvc.perform(get(root+"topic").with(staff)).andExpect(status().isOk());
        mvc.perform(get(root+"review/queue").with(securityContext(TestSessions.forUser(1L))))
                .andExpect(status().isForbidden());
        assertThat(change(1,"create",0,0)).isEqualTo(302);
        assertThat(change(1,"invite",1,2)).isEqualTo(302);
        assertThat(change(2,"accept",1,1)).isEqualTo(302);
        for (int i=0;i<2;i++) {
            mvc.perform(post(root+"registration-request/submit").param("topic","1")
                    .param("version",""+(2*i)).param("project","1").param("objectives","MT"+i)
                    .param("scope","PV").with(csrf()).with(securityContext(TestSessions.forUser(1L))))
                    .andExpect(redirectedUrl(root+"registration-request"));
            UiEvidence.write("m2-review-active",mvc.perform(get(root+"review/queue").with(staff))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
            mvc.perform(post(root+"review/decide").param("project","1").param("revision",""+(i+1))
                    .param("version",""+(2*i+1)).param("decision",i==0?"REVISION_REQUIRED":"APPROVED")
                    .param("reason","Mục tiêu").with(csrf()).with(staff)).andExpect(redirectedUrl(root+"review/queue"));
        }
        assertThat(number("select count(*) from topic_approvals")).isOne();
        when(lecturers.getClassLecturers(1L)).thenReturn(List.of(new LecturerSummary(5L,"GV",true,10)));
        when(lecturers.getLecturerEligibility(1L,5L)).thenReturn(new Eligibility(true,true,10));
        when(milestones.getSubmissionOpportunity(1L,1L)).thenReturn(
                new vn.edu.ptit.courseproject.assessment.contracts.dto.Opportunity(Instant.now(),List.of(),List.of(),true));
        mvc.perform(get(root+"assignment").with(staff)).andExpect(status().isOk());
        mvc.perform(post(root+"assignment/assign").param("project","1").param("version","4")
                .param("lecturer","5").with(staff).with(csrf())).andExpect(redirectedUrl(root+"assignment"));
        assertThat(number("select count(*) from supervisor_assignments where ended_at is null")).isOne();
        assertThat(number("select count(*) from business_exceptions where exception_type='LATE_ASSIGNMENT_SUBMISSION'")).isOne();
        assertThat(number("select count(distinct objectives_snapshot) from registrations")).isEqualTo(2);
        mvc.perform(get(root+"review/queue").with(staff)).andExpect(status().isOk());
    }

    @Test void enrollmentAndEndOfTermReconciliation() throws Exception {
        String root="/registration/classes/1/";
        when(accounts.getAccount(6L)).thenReturn(new AccountSummary(6L,"Giáo vụ",UserType.ADMIN,true));
        db.update("insert into users(id,email,full_name,user_type,created_at,updated_at) values(6,'admin@test.local','GVU','ADMIN',now(),now())");
        var admin=securityContext(TestSessions.forUser(6L));
        var staff=securityContext(TestSessions.forUser(5L));
        assertThat(change(1,"create",0,0)).isEqualTo(302);
        var response=mvc.perform(get(root+"enrollment").with(admin)).andExpect(status().isOk()).andReturn();
        UiEvidence.write("m2-enrollment",response.getResponse().getContentAsString());
        var roster=(vn.edu.ptit.courseproject.registration.enrollment.application.RosterService.Page)
                response.getModelAndView().getModel().get("page");
        mvc.perform(post(root+"enrollment/update").param("stamp",roster.stamp()).param("remove","4")
                .with(admin).with(csrf())).andExpect(redirectedUrl(root+"enrollment"));
        assertThat(number("select count(*) from class_students where in_scope")).isEqualTo(3);
        mvc.perform(get(root+"closure").with(staff)).andExpect(status().isOk());
        Instant start=Instant.now().minusSeconds(10000);
        when(classes.getRegistrationPolicy(1L)).thenReturn(new RegistrationPolicy(1L,2,3,start,
                start.plusSeconds(60),start.plusSeconds(600),start.plusSeconds(900),start,Duration.ofHours(48)));
        mvc.perform(post(root+"closure/project").param("project","1").param("version","0")
                .param("confirmed","yes").param("reason","Chưa đăng ký").with(staff).with(csrf()))
                .andExpect(redirectedUrl(root+"closure"));
        assertThat(number("select count(*) from project_closures")).isOne();
        mvc.perform(get(root+"enrollment").with(admin)).andExpect(status().isOk());
        mvc.perform(post(root+"closure/student").param("student","2").param("stamp",roster.rows().get(1).stamp())
                .param("confirmed","yes").param("reason","Chưa tham gia").with(staff).with(csrf()))
                .andExpect(redirectedUrl(root+"closure"));
        assertThat(number("select count(*) from class_students where non_participation_at is not null")).isOne();
    }

    @Test void lateReviewPreservesSubmissionAndRecordsOneException() throws Exception {
        String root="/registration/classes/1/";
        assertThat(change(1,"create",0,0)).isEqualTo(302);
        assertThat(change(1,"invite",1,2)).isEqualTo(302);
        assertThat(change(2,"accept",1,1)).isEqualTo(302);
        mvc.perform(post(root+"registration-request/submit").param("project","1").param("version","0")
                .param("title","Đề tài").param("description","Mô tả").param("scope","Lớp")
                .param("objectives","Mục tiêu").with(csrf()).with(securityContext(TestSessions.forUser(1L))))
                .andExpect(redirectedUrl(root+"registration-request"));
        var start=Instant.now().minusSeconds(900);
        when(classes.getRegistrationPolicy(1L)).thenReturn(new RegistrationPolicy(1L,2,3,start,
                start.plusSeconds(60),start.plusSeconds(600),start.plusSeconds(400000),start,Duration.ofHours(48)));
        for(int attempt=0;attempt<2;attempt++) {
            mvc.perform(post(root+"review/decide").param("project","1").param("revision","1")
                    .param("version","1").param("decision","REVISION_REQUIRED").param("reason","Cần bổ sung")
                    .with(csrf()).with(securityContext(TestSessions.forUser(5L))))
                    .andExpect(status().isOk()).andExpect(model().attributeExists("error"));
        }
        assertThat(number("select count(*) from projects where status='SUBMITTED'")).isOne();
        assertThat(number("select count(*) from review_decisions")).isZero();
        assertThat(number("select count(*) from business_exceptions where resolved_at is null")).isOne();
        when(accounts.getAccount(6L)).thenReturn(new AccountSummary(6L,"Giáo vụ",UserType.ADMIN,true));
        String path=root+"enrollment";
        var admin=securityContext(TestSessions.forUser(6L));
        var response=mvc.perform(get(path).with(admin)).andExpect(status().isOk()).andReturn();
        var roster=(vn.edu.ptit.courseproject.registration.enrollment.application.RosterService.Page)
                response.getModelAndView().getModel().get("page");
        assertThat(postAs(6,"group/replace-leader","stamp",roster.stamp(),"leader","1","next","2",
                "reason","  ").getResponse().getStatus()).isEqualTo(200);
        assertThat(postAs(6,"group/replace-leader","stamp",roster.stamp(),"leader","1","next","3",
                "reason","Thay trưởng nhóm").getResponse().getStatus()).isBetween(400,499);
        assertThat(number("select leader_id from student_groups")).isOne();
        mvc.perform(post(root+"group/replace-leader").param("stamp",roster.stamp()).param("leader","1")
                .param("next","2").param("reason","Không thể tiếp tục").with(admin).with(csrf()))
                .andExpect(redirectedUrl(path));
        assertThat(number("select leader_id from student_groups where membership_locked_at is not null")).isEqualTo(2);
        assertThat(number("select count(*) from group_members where ended_at is null")).isEqualTo(2);
    }

    @Test void cancelDeclineRemoveAndRejectStaleActions() throws Exception {
        assertThat(change(1,"create",0,0)).isEqualTo(302);
        assertThat(change(1,"invite",1,2)).isEqualTo(302);
        assertThat(change(1,"cancel",1,1)).isEqualTo(302);
        assertThat(change(2,"accept",1,1)).isEqualTo(403);
        assertThat(change(1,"invite",1,2)).isEqualTo(302);
        assertThat(change(2,"decline",1,2)).isEqualTo(302);
        assertThat(change(1,"invite",1,2)).isEqualTo(302);
        assertThat(change(2,"accept",1,3)).isEqualTo(302);
        assertThat(change(1,"remove",1,2)).isEqualTo(302);
        assertThat(number("select count(*) from group_members where ended_at is not null")).isOne();
        assertThat(number("select count(*) from group_invitations where status in ('DECLINED','CANCELLED')")).isEqualTo(2);
        assertThat(change(1,"leave",1,0)).isEqualTo(403);
    }

    private RegistrationReader reader(long actor) {
        return new RegistrationReader(client,classes,lecturers,accounts,()->Optional.of(actor),time,
                ids -> ids.stream().collect(java.util.stream.Collectors.toMap(x->x,x->"SV"+x)));
    }

    private void submitted() throws Exception {
        assertThat(change(1,"create",0,0)).isEqualTo(302);
        assertThat(change(1,"invite",1,2)).isEqualTo(302);
        assertThat(change(2,"accept",1,1)).isEqualTo(302);
        mvc.perform(post("/registration/classes/1/registration-request/submit")
                .param("project","1").param("version","0").param("title","Đề tài riêng")
                .param("description","Mô tả").param("objectives","Mục tiêu").param("scope","Lớp")
                .with(csrf()).with(securityContext(TestSessions.forUser(1L)))).andExpect(status().is3xxRedirection());
    }

    @Test void queriesRespectOwnershipAndLockedRoster() throws Exception {
        submitted();
        var all=new ReportFilter(null,null,null);
        var first=new PageRequest(0,1,null,false);
        var staff=reader(5);
        assertThat(staff.getClassStudents(1L,all,first).total()).isEqualTo(4);
        assertThat(staff.getClassStudents(1L,all,first).items()).hasSize(1);
        assertThat(staff.getEnrollmentSummary(1L).remainingCount()).isEqualTo(2);
        assertThat(staff.isInScope(1L,1L)).isTrue();
        assertThat(staff.getGroup(1L).lockedAt()).isNotNull();
        assertThat(staff.getLockedMembers(1L)).hasSize(2);
        assertThat(reader(2).isOfficialMember(1L,2L)).isTrue();
        assertThatThrownBy(()->reader(3).getProject(1L)).isInstanceOf(ContractException.class);
        assertThatThrownBy(()->reader(2).getClassStudents(1L,all,first)).isInstanceOf(ContractException.class);
        assertThat(reader(3).searchTopics(1L,all,first).total()).isZero();
        assertThat(reader(2).getTopicAvailability(1L,1L,1L).available()).isTrue();
        assertThat(reader(1).getProjectHistory(1L,first).items().get(0).snapshot().title()).isEqualTo("Đề tài riêng");
        assertThat(staff.getClassProjectSummary(1L,all).pendingCount()).isOne();
        assertThat(staff.getClosureReadiness(1L).pendingProjectIds()).containsExactly(1L);
        assertThat(staff.getCapacitySummary(1L).waitingGroups()).isOne();
        assertThat(staff.getCurrentAssignment(1L)).isEmpty();
    }

    @Test void exceptionsStayScopedAndRequireActualOpening() {
        var scope=new Scope(1L,null,null);
        var event=new Evidence("Thiếu lịch",time.now(),"course_classes",1L,null,null);
        var commands=new ExceptionCommands(client,classes,time,audit,(s,t,r,e)->Optional.of(5L));
        when(classes.getClassState(1L)).thenReturn(new ClassState(ClassStatus.ACTIVE,event.occurredAt(),null,null,null));
        var open=tx.execute(t -> commands.recordRegistrationOpeningBlock(1L,event));
        var plan=tx.execute(t -> commands.recordPlanAdjustment(scope,event));
        assertThat(reader(5).getRelevantExceptions(scope)).hasSize(2);
        assertThatThrownBy(()->tx.execute(t->commands.resolveRegistrationOpeningBlock(1L,time.now(),event)))
                .isInstanceOf(ContractException.class);
        tx.execute(t -> commands.resolvePlanAdjustment(scope,plan.exceptionId(),event));
        assertThat(reader(5).getOpenExceptions(1L)).extracting(ExceptionSummary::exceptionId).containsOnly(open.exceptionId());
        var at=time.now();
        when(classes.getClassState(1L)).thenReturn(new ClassState(ClassStatus.ACTIVE,at,at,at,null));
        tx.execute(t -> commands.resolveRegistrationOpeningBlock(1L,at,event));
        assertThat(reader(5).getOpenExceptions(1L)).isEmpty();
    }

    @Test void gradingRequiresFreshReferencesAndEndsAssignmentAtPublication() throws Exception {
        submitted();
        db.update("update projects set status='IN_PROGRESS' where id=1");
        db.update("insert into supervisor_assignments(project_id,lecturer_id,assigned_by,started_at,created_at,updated_at) values(1,5,5,now(),now(),now())");
        when(accounts.getAccount(6L)).thenReturn(new AccountSummary(6L,"Giáo vụ",UserType.ADMIN,true));
        var actor=new java.util.concurrent.atomic.AtomicLong(2);
        var command=new ProjectTransitions(client,()->Optional.of(actor.get()),classes,accounts,audit,time,
                (p,a,proof)->{
                    if (Objects.equals(proof.finalizationId(),99L)) throw new ContractException(ErrorCode.VERSION_CONFLICT);
                });
        var exceptions=new ExceptionCommands(client,classes,time,audit,(s,t,r,e)->Optional.of(5L));
        var evidence=new Evidence("Kiểm tra mốc",time.now(),"projects",1L,null,null);
        var issue=tx.execute(t->exceptions.recordSubmissionOpportunityIssue(1L,1L,evidence));
        tx.execute(t->exceptions.resolveSubmissionOpportunityIssue(1L,issue.exceptionId(),evidence));
        tx.execute(t->command.recordFinalSubmission(new ProjectRef(1L,1),10L));
        actor.set(5);
        assertThatThrownBy(()->tx.execute(t->command.beginGrading(new ProjectRef(1L,1),1L,10L,12L)))
                .isInstanceOf(ContractException.class);
        tx.execute(t->command.beginGrading(new ProjectRef(1L,2),1L,10L,12L));
        tx.execute(t->command.recordGradeFinalization(new ProjectRef(1L,3),1L,new SheetRef(12L,1),20L));
        actor.set(6);
        tx.execute(t->command.recordGradeReturn(new ProjectRef(1L,4),new SheetRef(12L,2),20L,"Cần rà soát"));
        actor.set(5);
        tx.execute(t->command.recordGradeFinalization(new ProjectRef(1L,5),1L,new SheetRef(12L,3),21L));
        actor.set(6);
        assertThatThrownBy(()->tx.execute(t->command.completeAfterPublication(new ProjectRef(1L,6),
                new SheetRef(12L,4),99L,1L))).isInstanceOf(ContractException.class);
        assertThat(reader(5).getCurrentAssignment(1L)).isPresent();
        tx.execute(t->command.completeAfterPublication(new ProjectRef(1L,6),new SheetRef(12L,4),21L,1L));
        assertThat(reader(5).getCurrentAssignment(1L)).isEmpty();
        assertThat(reader(5).getFinalAssignment(1L)).isPresent();
        assertThat(reader(5).getProject(1L).status()).isEqualTo(ProjectStatus.COMPLETED);
    }

    private static final String ROOT="/registration/classes/1/";

    private org.springframework.test.web.servlet.MvcResult postAs(long actor,String action,String... params) throws Exception {
        var req=post(ROOT+action).with(csrf()).with(securityContext(TestSessions.forUser(actor)));
        for (int i=0;i<params.length;i+=2) req.param(params[i],params[i+1]);
        return mvc.perform(req).andReturn();
    }

    private long team(int leader,int... others) throws Exception {
        assertThat(change(leader,"create",0,0)).isEqualTo(302);
        long group=number("select max(id) from student_groups");
        for(int other:others) {
            assertThat(change(leader,"invite",group,other)).isEqualTo(302);
            assertThat(change(other,"accept",group,number("select max(id) from group_invitations"))).isEqualTo(302);
        }
        return group;
    }

    private org.springframework.test.web.servlet.MvcResult send(int actor,int project,int version,String topic) throws Exception {
        return postAs(actor,"registration-request/submit","project",""+project,"version",""+version,
                "topic",topic,"title","Đề xuất "+actor,"description","Mô tả","scope","Lớp","objectives","Mục tiêu");
    }

    private org.springframework.test.web.servlet.MvcResult decide(long project,long revision,int version,String decision) throws Exception {
        return postAs(5,"review/decide","project",""+project,"revision",""+revision,"version",""+version,
                "decision",decision,"reason","Căn cứ xét duyệt");
    }

    private <T> List<T> race(Callable<T> left,Callable<T> right) throws Exception {
        var pool=Executors.newFixedThreadPool(2);
        var gate=new CyclicBarrier(2);
        try {
            var a=pool.submit(()->{gate.await(5,TimeUnit.SECONDS);return left.call();});
            var b=pool.submit(()->{gate.await(5,TimeUnit.SECONDS);return right.call();});
            return List.of(a.get(20,TimeUnit.SECONDS),b.get(20,TimeUnit.SECONDS));
        } finally { pool.shutdownNow(); }
    }

    @Test void at03_6_concurrentGroupsUseFreshRoster() throws Exception {
        for(long n=6;n<=8;n++) {
            db.update("insert into users(id,email,full_name,user_type,created_at,updated_at) values(?,?,?,'STUDENT',now(),now())",
                    n,n+"@test.local","SV"+n);
            db.update("insert into student_profiles values(?,?,now(),now())",n,"SV"+n);
            db.update("insert into class_students(class_id,student_id,created_at,updated_at) values(1,?,now(),now())",n);
            when(accounts.getAccount(n)).thenReturn(new AccountSummary(n,"SV"+n,UserType.STUDENT,true));
        }
        team(1,2,3);
        team(4,6,7);
        var results=race(()->send(1,1,0,""),()->send(4,2,0,""));
        assertThat(results).allMatch(r->r.getResponse().getStatus()==302);
        assertThat(results.stream().filter(r->r.getFlashMap().get("notice").toString().contains("chưa thể")).count()).isOne();
        assertThat(reader(5).getEnrollmentSummary(1L).remainingCount()).isOne();
        assertThat(number("select count(*) from registrations")).isEqualTo(2);
    }

    private void sameTopic() throws Exception {
        team(1,2);
        team(3,4);
        assertThat(postAs(5,"topic/save","title","Danh mục","description","Mô tả").getResponse().getStatus()).isEqualTo(302);
        send(1,1,0,"1");
        send(3,2,0,"1");
    }

    @RepeatedTest(3) void at05_1_competingApprovalsLeaveTheOtherGroupAChoice() throws Exception {
        sameTopic();
        var results=race(()->decide(1,1,1,"APPROVED"),()->decide(2,2,1,"APPROVED"));
        assertThat(results).extracting(r->r.getResponse().getStatus()).containsExactlyInAnyOrder(302,200);
        assertThat(results.stream().filter(r->r.getResponse().getStatus()==200).findFirst().orElseThrow()
                .getModelAndView().getModel()).containsKey("error");
        assertThat(results.stream().filter(r->r.getResponse().getStatus()==302).count()).isOne();
        long losing=number("select id from projects where status='SUBMITTED'");
        assertThat(number("select count(*) from topic_approvals")).isOne();
        assertThat(number("select count(*) from business_exceptions where resolved_at is null")).isOne();
        assertThat(decide(losing,losing,1,"REJECTED").getResponse().getStatus()).isEqualTo(302);
        assertThat(number("select count(*) from business_exceptions where resolved_at is null")).isZero();
        assertThat(send(losing==1?1:3,(int)losing,2,"").getResponse().getStatus()).isEqualTo(302);
        assertThat(number("select count(*) from registrations")).isEqualTo(3);
    }

    @Test void at05_2_revisingGroupCanBeRejectedAfterLosingTopic() throws Exception {
        sameTopic();
        decide(1,1,1,"REVISION_REQUIRED");
        assertThat(change(1,"remove",1,2)).isGreaterThanOrEqualTo(400);
        decide(2,2,1,"APPROVED");
        assertThat(postAs(5,"review/extend","project","1","revision","1","version","2","reason","Gia hạn",
                "until","2027-01-01T12:00").getResolvedException()).hasMessage("INVALID_STATE");
        assertThat(number("select count(*) from registration_extensions")).isZero();
        assertThat(number("select count(*) from business_exceptions where exception_type='RESUBMISSION_OPPORTUNITY' and resolved_at is null")).isOne();
        assertThat(decide(1,1,2,"REJECTED").getResponse().getStatus()).isEqualTo(302);
        var history=reader(1).getProjectHistory(1L,new PageRequest(0,5,"revisionNo",true));
        assertThat(history.items().get(0).decisions()).hasSize(2);
        assertThat(number("select count(*) from group_members where ended_at is null")).isEqualTo(4);
        assertThat(send(1,1,3,"").getResponse().getStatus()).isEqualTo(302);
    }

    @Test void at04_10_failureOfNotificationRollsBackThenRetryRecomputes() throws Exception {
        submitted();
        doThrow(new ContractException(ErrorCode.INVALID_STATE)).doNothing().when(audit).record(any());
        assertThat(decide(1,1,1,"REVISION_REQUIRED").getResponse().getStatus()).isGreaterThanOrEqualTo(400);
        assertThat(number("select count(*) from review_decisions")).isZero();
        var now=Instant.now();
        when(classes.getRegistrationPolicy(1L)).thenReturn(new RegistrationPolicy(1L,2,3,now.minusSeconds(900),
                now.minusSeconds(10),now.plusSeconds(60),now.plusSeconds(200000),now.minusSeconds(900),Duration.ofHours(48)));
        decide(1,1,1,"REVISION_REQUIRED");
        assertThat(number("select count(*) from review_decisions")).isZero();
        assertThat(number("select count(*) from business_exceptions where resolved_at is null")).isOne();
    }

    @Test void at02_2_fullAndDissolvedGroupsExpirePendingInvitations() throws Exception {
        team(1,2);
        change(1,"invite",1,3);
        change(1,"invite",1,4);
        assertThat(change(3,"accept",1,2)).isEqualTo(302);
        assertThat(change(4,"accept",1,3)).isGreaterThanOrEqualTo(400);
        change(1,"remove",1,3);
        change(1,"invite",1,4);
        change(1,"dissolve",1,0);
        assertThat(change(4,"accept",1,4)).isGreaterThanOrEqualTo(400);
        assertThat(number("select count(*) from group_members where ended_at is null")).isZero();
        assertThat(number("select count(*) from group_invitations where status='EXPIRED'")).isEqualTo(2);
    }

    private void offerAdvisers() {
        when(lecturers.getClassLecturers(1L)).thenReturn(List.of(
                new LecturerSummary(5L,"GV1",true,10),new LecturerSummary(7L,"GV2",true,10)));
        when(lecturers.getLecturerEligibility(eq(1L),anyLong())).thenReturn(new Eligibility(true,true,10));
    }

    private void assigned() throws Exception {
        submitted();
        decide(1,1,1,"APPROVED");
        db.update("insert into users(id,email,full_name,user_type,created_at,updated_at) values(7,'gv2@test.local','GV2','LECTURER',now(),now())");
        offerAdvisers();
        var now=Instant.now();
        var schedule=new vn.edu.ptit.courseproject.assessment.contracts.dto.EffectiveSchedule(1L,2L,
                vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType.FINAL,now,now.plusSeconds(2000),
                now.plusSeconds(3000),false);
        when(milestones.getSubmissionOpportunity(1L,1L)).thenReturn(
                new vn.edu.ptit.courseproject.assessment.contracts.dto.Opportunity(now,List.of(schedule),List.of("Đủ thời gian"),false));
        assertThat(postAs(5,"assignment/assign","project","1","version","2","lecturer","5").getResponse().getStatus()).isEqualTo(302);
        assertThat(number("select count(*) from business_exceptions")).isZero();
    }

    @Test void at06_10_verifiedScheduleAndSpecialTransferRollback() throws Exception {
        assigned();
        db.update("update projects set status='GRADING' where id=1");
        var state=new vn.edu.ptit.courseproject.assessment.contracts.dto.GradingContext(8L,4,1L,10L,
                vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus.DRAFT,false);
        when(grading.getGradingAssignmentContext(1L)).thenReturn(state);
        when(transfer.transferGradingResponsibility(eq(1L),eq(1L),anyLong(),eq(4),anyString()))
                .thenThrow(new ContractException(ErrorCode.VERSION_CONFLICT))
                .thenReturn(new vn.edu.ptit.courseproject.assessment.contracts.dto.GradingContext(8L,5,3L,10L,
                        vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus.DRAFT,true));
        var missing=postAs(5,"assignment/replace","project","1","version","3","lecturer","7","previous","1",
                "sheet","4","reason","GVHD nghỉ");
        assertThat(missing.getResponse().getStatus()).isEqualTo(200);
        assertThat(missing.getResponse().getContentAsString()).contains("Cần xác nhận","GVHD nghỉ");
        String[] form={"project","1","version","3","lecturer","7","previous","1","sheet","4","confirmed","yes","reason","GVHD nghỉ"};
        assertThat(postAs(5,"assignment/replace",form).getResponse().getStatus()).isEqualTo(409);
        assertThat(number("select lecturer_id from supervisor_assignments where ended_at is null")).isEqualTo(5);
        assertThat(postAs(5,"assignment/replace",form).getResponse().getStatus()).isEqualTo(302);
        assertThat(number("select lecturer_id from supervisor_assignments where ended_at is null")).isEqualTo(7);
        assertThat(number("select count(*) from supervisor_assignments")).isEqualTo(2);
        assertThat(number("select count(*) from projects where status='GRADING'")).isOne();
    }

    @Test void at06_4_finalizedSheetBlocksReplacement() throws Exception {
        assigned();
        db.update("update projects set status='GRADED' where id=1");
        assertThat(postAs(5,"assignment/replace","project","1","version","3","lecturer","7","previous","1",
                "confirmed","yes","reason","Kiểm tra").getResponse().getStatus()).isEqualTo(409);
        verifyNoInteractions(transfer);
        assertThat(number("select count(*) from supervisor_assignments")).isOne();
    }

    @Test void at06_1_and_5_tenAssignmentsKeepNextGroupWaiting() throws Exception {
        submitted();
        decide(1,1,1,"APPROVED");
        when(lecturers.getClassLecturers(1L)).thenReturn(List.of(new LecturerSummary(5L,"GV",true,10)));
        when(lecturers.getLecturerEligibility(1L,5L)).thenReturn(new Eligibility(true,true,10));
        seedLoad(10);
        assertThat(reader(5).getCapacitySummary(1L).availableSlots()).isZero();
        assertThat(postAs(5,"assignment/assign","project","1","version","2","lecturer","5")
                .getResolvedException()).hasMessage("CAPACITY_EXCEEDED");
        assertThat(number("select count(*) from supervisor_assignments")).isEqualTo(10);
        assertThat(number("select count(*) from business_exceptions where exception_type='SUPERVISOR_CAPACITY'")).isOne();
        assertThat(reader(5).getProject(1L).status()).isEqualTo(ProjectStatus.APPROVED);
    }

    @Test void at22_2MissingFinalReleasesOneSlotAtCapacity() throws Exception {
        assigned();
        when(lecturers.getClassLecturers(1L)).thenReturn(List.of(new LecturerSummary(5L,"GV",true,10)));
        seedLoad(9);
        assertThat(reader(5).getCapacitySummary(1L).availableSlots()).isZero();
        Instant close = time.now().minusSeconds(1);
        when(submissions.getFinalSubmissionEvidence(1L)).thenReturn(
                new vn.edu.ptit.courseproject.assessment.contracts.dto.FinalEvidence(
                        null,close,false,List.of("Đã hết thời gian nhận bài")));
        assertThat(postAs(5,"closure/project","project","1","version","3","basis","missing",
                "confirmed","yes","reason","Thiếu bài cuối kỳ").getResponse().getStatus()).isEqualTo(302);
        assertThat(reader(5).getProject(1L).status()).isEqualTo(ProjectStatus.NOT_COMPLETED);
        assertThat(reader(5).getCapacitySummary(1L).availableSlots()).isOne();
    }

    private void seedLoad(int count) {
        for(int n=10;n<10+count;n++) {
            db.update("insert into users values(?,?,?,'STUDENT',now(),now())",n,n+"@test.local","SV"+n);
            db.update("insert into student_profiles values(?,?,now(),now())",n,"SV"+n);
            db.update("insert into class_students(class_id,student_id,created_at,updated_at) values(1,?,now(),now())",n);
            db.update("insert into student_groups(id,class_id,name,leader_id,membership_locked_at,created_at,updated_at) values(?,1,?,?,now(),now(),now())",n,"Nhóm "+n,n);
            db.update("insert into group_members(group_id,class_id,student_id,joined_at,created_at,updated_at) values(?,1,?,now(),now(),now())",n,n);
            db.update("insert into topics(id,class_id,title,description,source,created_at,updated_at) values(?,1,?,'MT','CATALOG',now(),now())",n,"Đề tài "+n);
            db.update("insert into projects(id,group_id,topic_id,status,created_at,updated_at) values(?,?,?,'IN_PROGRESS',now(),now())",n,n,n);
            db.update("insert into supervisor_assignments(project_id,lecturer_id,assigned_by,started_at,created_at,updated_at) values(?,5,5,now(),now(),now())",n);
        }
    }

    @Test void at22_5_and_7_closureStopsAssignmentAndPreventsDoubleAccounting() throws Exception {
        assigned();
        assertThat(postAs(5,"closure/project","project","1","version","3","confirmed","yes","basis","stopped",
                "reason","Nhóm có quyết định dừng").getResponse().getStatus()).isEqualTo(302);
        assertThat(reader(5).getFinalAssignment(1L)).isPresent();
        assertThat(reader(5).getClosureReadiness(1L).unresolvedStudentIds()).containsExactlyInAnyOrder(3L,4L);
        assertThat(postAs(5,"closure/student","student","1","confirmed","yes","reason","Đối chiếu").getResponse().getStatus()).isEqualTo(403);
        assertThat(number("select count(*) from class_students where non_participation_at is not null")).isZero();
    }

    private Instant freeze() {
        var now=Instant.parse("2026-12-10T01:00:00Z");
        doReturn(now).when(time).now();
        var start=now.minusSeconds(1000);
        when(classes.getRegistrationPolicy(1L)).thenReturn(new RegistrationPolicy(1L,2,3,start,
                now,now.plus(Duration.ofHours(60)),now.plus(Duration.ofHours(120)),start,Duration.ofHours(48)));
        return now;
    }

    @Test void at20_1_and_2_firstDeadlineIsInclusiveThenDraftCanClose() throws Exception {
        var now=freeze();
        team(1,2);
        team(3,4);
        assertThat(send(1,1,0,"").getResponse().getStatus()).isEqualTo(302);
        String[] close={"project","2","version","0","reason","Đã hết hạn","confirmed","yes"};
        assertThat(postAs(5,"closure/project",close).getResponse().getStatus()).isEqualTo(200);
        doReturn(now.plusSeconds(1)).when(time).now();
        assertThat(send(3,2,0,"").getResponse().getStatus()).isBetween(400,499);
        assertThat(postAs(5,"closure/project",close).getResponse().getStatus()).isEqualTo(302);
        assertThat(reader(5).getProject(2L).status()).isEqualTo(ProjectStatus.NOT_COMPLETED);
        assertThat(change(3,"invite",2,1)).isBetween(400,499);
        assertThat(reader(5).getGroup(2L).lockedAt()).isNull();
        assertThatThrownBy(()->reader(5).getLockedMembers(2L)).hasMessage("INVALID_STATE");
        assertThat(reader(5).isOfficialMember(2L,3L)).isFalse();
        assertThat(reader(5).getEnrollmentSummary(1L).lockedCount()).isEqualTo(2);
        assertThat(reader(5).getEnrollmentSummary(1L).remainingCount()).isZero();
        assertThat(reader(5).getClosureReadiness(1L).unresolvedStudentIds()).doesNotContain(3L,4L);
        when(accounts.getAccount(6L)).thenReturn(new AccountSummary(6L,"GVU",UserType.ADMIN,true));
        assertThat(html(6,"enrollment")).doesNotContain("Đưa ra khỏi lớp","Người thay nếu bắt buộc");
        assertThat(number("select count(*) from registrations")).isOne();
    }

    @Test void at20_3_overdueNeverClosesAutomatically() throws Exception {
        var now=freeze();
        submitted();
        doReturn(now.plus(Duration.ofDays(6))).when(time).now();
        mvc.perform(get(ROOT+"review/queue").with(securityContext(TestSessions.forUser(5L))))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Đã quá hạn xét duyệt")));
        assertThat(reader(5).getClassProjectSummary(1L,new ReportFilter(null,null,null)).overdueCount()).isOne();
        assertThat(html(5,"review/queue")).contains("review/decide").doesNotContain("Hạn riêng khi");
        assertThat(postAs(5,"review/decide","project","1","revision","1","version","1","reason","Hết hạn",
                "decision","REVISION_REQUIRED","until","2026-12-22T08:00").getResponse().getStatus()).isEqualTo(200);
        assertThat(number("select count(*) from registration_extensions")).isZero();
        for(int i=0;i<2;i++) assertThat(decide(1,1,1,"REVISION_REQUIRED").getResponse().getStatus()).isEqualTo(200);
        assertThat(number("select count(*) from business_exceptions where exception_type='RESUBMISSION_OPPORTUNITY'")).isOne();
        assertThat(postAs(5,"closure/project","project","1","version","1","confirmed","yes","reason","Hết hạn")
                .getResponse().getStatus()).isEqualTo(200);
        assertThat(reader(5).getProject(1L).status()).isEqualTo(ProjectStatus.SUBMITTED);
        assertThat(decide(1,1,1,"APPROVED").getResponse().getStatus()).isEqualTo(302);
        assertThat(reader(5).getOpenExceptions(1L)).isEmpty();
    }

    @Test void at20_6_9_10_onlyPriorRequirementsMaySupportClosure() throws Exception {
        var now=freeze();
        submitted();
        decide(1,1,1,"REVISION_REQUIRED");
        doReturn(now.plus(Duration.ofHours(24))).when(time).now();
        assertThat(send(1,1,2,"").getResponse().getStatus()).isEqualTo(302);
        doReturn(now.plus(Duration.ofHours(62))).when(time).now();
        for (String same : List.of("no","yes")) {
            assertThat(postAs(5,"closure/project","project","1","version","3","revision","2","requirement","1",
                    "reason",same.equals("yes")?"":"Yêu cầu mới","confirmed","yes","sameRequirement",same,
                    "opportunityConfirmed","yes").getResponse().getStatus()).isEqualTo(200);
        }
        assertThat(number("select count(*) from project_closures")).isZero();
        assertThat(postAs(5,"closure/project","project","1","version","3","revision","2","requirement","1",
                "reason","Chưa sửa theo nội dung đã thông báo","confirmed","yes","sameRequirement","yes",
                "opportunityConfirmed","yes").getResponse().getStatus()).isEqualTo(302);
        assertThat(number("select count(*) from project_closures where prior_requirement_id=1 and evaluated_registration_id=2")).isOne();
    }

    private void allowExtensions(Instant now) {
        when(classes.getClassPlan(1L)).thenReturn(new ClassPlan(1L,now.minusSeconds(1000),
                now.plus(Duration.ofDays(10)),now.plus(Duration.ofDays(5))));
        when(milestones.checkScheduleConsistency(eq(1L),any())).thenReturn(
                new vn.edu.ptit.courseproject.assessment.contracts.dto.ScheduleCheck(true,Set.of(),Set.of(),List.of()));
    }

    @Test void at04_5_specialDueAllowsResubmissionAtTheLastSecond() throws Exception {
        var now=freeze();
        allowExtensions(now);
        submitted();
        doReturn(now.plus(Duration.ofHours(20))).when(time).now();
        assertThat(postAs(5,"review/decide","project","1","revision","1","version","1","reason","Chọn lại",
                "decision","REJECTED","until","2026-12-13T08:00").getResponse().getStatus()).isEqualTo(302);
        assertThat(reader(5).getClosureReadiness(1L).effectiveRegistrationEnd()).isEqualTo(now.plus(Duration.ofHours(72)));
        assertThat(html(1,"registration-request")).contains("Hạn gửi lại của nhóm · 13/12/2026 08:00")
                .doesNotContain("Lần gửi đầu tiên sẽ khóa");
        assertThat(html(5,"review/queue")).contains("13/12/2026 08:00");
        assertThat(html(5,"closure")).contains("13/12/2026 08:00","SV3");
        doReturn(now.plus(Duration.ofHours(72))).when(time).now();
        assertThat(postAs(5,"closure/project","project","1","version","2","reason","Kiểm tra hạn","confirmed","yes")
                .getResponse().getStatus()).isEqualTo(200);
        assertThat(send(1,1,2,"").getResponse().getStatus()).isEqualTo(302);
        assertThat(decide(1,2,3,"APPROVED").getResponse().getStatus()).isEqualTo(302);
        assertThat(reader(5).getProject(1L).status()).isEqualTo(ProjectStatus.APPROVED);
        assertThat(send(1,1,4,"").getResponse().getStatus()).isBetween(400,499);
    }

    @Test void at20_8_extensionAndClosureSerialize() throws Exception {
        var now=freeze();
        allowExtensions(now);
        submitted();
        decide(1,1,1,"REVISION_REQUIRED");
        doReturn(now.plus(Duration.ofHours(49))).when(time).now();
        var results=race(()->postAs(5,"review/extend","project","1","revision","1","version","2",
                "reason","Gia hạn riêng","until","2026-12-14T12:00"),
                ()->postAs(5,"closure/project","project","1","version","2","reason","Hết hạn","confirmed","yes"));
        assertThat(results).allMatch(r->r.getResponse().getStatus()<500);
        assertThat(results.stream().filter(r->r.getResponse().getStatus()==302).count()).isOne();
        assertThat(number("select count(*) from registration_extensions")+number("select count(*) from project_closures")).isOne();
    }

    @Test void at05_3_lostTopicCannotBeUsedToFailAGroup() throws Exception {
        var now=freeze();
        sameTopic();
        decide(1,1,1,"REVISION_REQUIRED");
        doReturn(now.plus(Duration.ofHours(59))).when(time).now();
        decide(2,2,1,"APPROVED");
        decide(1,1,2,"REJECTED");
        assertThat(postAs(5,"closure/project","project","1","version","2","reason","Hết chỗ","confirmed","yes")
                .getResponse().getStatus()).isEqualTo(200);
        assertThat(reader(5).getProject(1L).status()).isEqualTo(ProjectStatus.REVISION_REQUIRED);
        assertThat(reader(5).getOpenExceptions(1L)).hasSize(1);
    }

    @Test void at02_2_acceptAndSubmitUseTheSameMembershipSnapshot() throws Exception {
        team(1,2);
        assertThat(change(1,"invite",1,3)).isEqualTo(302);
        var results=race(()->change(3,"accept",1,2),()->send(1,1,0,"").getResponse().getStatus());
        assertThat(results.get(1)).isEqualTo(302);
        assertThat(results.get(0)).isIn(302,403,409);
        var members=reader(5).getLockedMembers(1L);
        assertThat(members).hasSize(results.get(0)==302?3:2);
        assertThat(number("select count(*) from group_invitations where status='PENDING'")).isZero();
        assertThat(change(3,"accept",1,2)).isBetween(400,499);
    }

    @Test void at02_2_and_19_6_dissolveWhileAcceptingReleasesAllMembers() throws Exception {
        team(1,2);
        assertThat(change(1,"invite",1,3)).isEqualTo(302);
        var results=race(()->change(3,"accept",1,2),()->change(1,"dissolve",1,0));
        assertThat(results.get(1)).isEqualTo(302);
        assertThat(results.get(0)).isIn(302,403,409);
        assertThat(number("select count(*) from group_members where ended_at is null")).isZero();
        assertThat(reader(5).getClosureReadiness(1L).pendingProjectIds()).isEmpty();
        team(3,1,2);
        assertThat(reader(5).getGroup(2L).lockedAt()).isNull();
        assertThat(reader(5).getClosureReadiness(1L).pendingProjectIds()).containsExactly(2L);
    }

    @Test void at22_6_leftStudentCanBeAccountedForWithoutFakeProject(
            @Autowired vn.edu.ptit.courseproject.registration.enrollment.infrastructure.RosterStore roster) throws Exception {
        var now=freeze();
        team(1,2);
        assertThat(change(2,"leave",1,0)).isEqualTo(302);
        var stamp=roster.roster(1).stream().filter(r->r.student()==2).findFirst().orElseThrow().stamp();
        String[] data={"student","2","stamp",stamp,"confirmed","yes","reason","Đã rời nhóm"};
        doReturn(now.plus(Duration.ofHours(60))).when(time).now();
        assertThat(postAs(5,"closure/student",data).getResponse().getStatus()).isEqualTo(200);
        doReturn(now.plus(Duration.ofHours(60)).plusSeconds(1)).when(time).now();
        assertThat(postAs(5,"closure/student",data).getResponse().getStatus()).isEqualTo(302);
        assertThat(reader(5).getClosureReadiness(1L).unresolvedStudentIds()).doesNotContain(2L);
        assertThat(reader(5).getEnrollmentSummary(1L).remainingCount()).isEqualTo(3);
        db.update("update class_students set in_scope=false where student_id in (3,4)");
        assertThat(reader(5).getEnrollmentSummary(1L).remainingCount()).isOne();
        var capacity=reader(5).getCapacitySummary(1L);
        assertThat(capacity.minGroups()).isEqualTo(capacity.maxGroups()).isZero();
        assertThat(number("select count(*) from projects")).isOne();
        assertThat(number("select count(*) from class_students where student_id=2 and non_participation_at is not null")).isOne();
    }

    @Test void at22_1_approvedRequiresExplicitStopAndReason() throws Exception {
        submitted();
        assertThat(decide(1,1,1,"APPROVED").getResponse().getStatus()).isEqualTo(302);
        for (String[] input : List.of(new String[]{"missing","Thiếu GVHD"},new String[]{"stopped"," "})) {
            assertThat(postAs(5,"closure/project","project","1","version","2","confirmed","yes",
                    "basis",input[0],"reason",input[1]).getResponse().getStatus()).isEqualTo(200);
        }
        assertThat(number("select count(*) from project_closures")).isZero();
        assertThat(postAs(5,"closure/project","project","1","version","2","confirmed","yes",
                "basis","stopped","reason","Có quyết định dừng").getResponse().getStatus()).isEqualTo(302);
        assertThat(reader(5).getProject(1L).status()).isEqualTo(ProjectStatus.NOT_COMPLETED);
        assertThat(number("select count(*) from review_decisions")).isOne();
    }

    private String html(long user,String path) throws Exception {
        return mvc.perform(get(ROOT+path).with(securityContext(TestSessions.forUser(user))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    @Test void rejectedCatalogDraftSwitchesToNewProposalAfterReload() throws Exception {
        team(1,2);
        assertThat(postAs(5,"topic/save","title","Cũ","description","Mô tả").getFlashMap().get("notice")).isNotNull();
        send(1,1,0,"1");
        assertThat(decide(1,1,1,"REJECTED").getFlashMap().get("notice")).isNotNull();
        assertThat(postAs(1,"registration-request/draft","project","1","version","2","topic","",
                "title","Ý tưởng mới","description","Nội dung mới").getResponse().getStatus()).isEqualTo(302);
        var view=mvc.perform(get(ROOT+"registration-request").with(securityContext(TestSessions.forUser(1L))))
                .andExpect(status().isOk()).andReturn();
        var fields=(Map<?,?>)view.getModelAndView().getModel().get("fields");
        assertThat(fields.get("topic")).isEqualTo("");
        assertThat(fields.get("title")).isEqualTo("Ý tưởng mới");
        assertThat(fields.get("description")).isEqualTo("Nội dung mới");
        assertThat(send(1,1,3,"").getResponse().getStatus()).isEqualTo(302);
        assertThat(number("select count(*) from projects p join topics t on p.topic_id=t.id where t.source='PROPOSED'")).isOne();
    }

    @Test void proposedRevisionUpdatesTopicButKeepsFirstSnapshot() throws Exception {
        submitted();
        assertThat(send(1,1,1,"").getResolvedException()).hasMessage("INVALID_STATE");
        decide(1,1,1,"REVISION_REQUIRED");
        assertThat(send(1,1,2,"").getResponse().getStatus()).isEqualTo(302);
        assertThat(number("select count(*) from topics where title='Đề xuất 1' and description='Mô tả'")).isOne();
        assertThat(number("select count(*) from registrations where revision_no=1 and title_snapshot='Đề tài riêng'")).isOne();
    }

    @Test void retiredTopicRequiresExplicitChoiceAndNewDecision() throws Exception {
        var now=freeze();
        allowExtensions(now);
        team(1,2);
        team(3,4);
        postAs(5,"topic/save","title","Cũ","description","Mô tả");
        send(1,1,0,"1");
        assertThat(html(3,"registration-request")).contains("Số đề tài còn trống");
        postAs(3,"registration-request/draft","project","2","version","0","topic","1");
        decide(1,1,1,"REVISION_REQUIRED");
        db.update("update topics set active=false where id=1");
        assertThat(html(3,"registration-request")).contains("Chọn lại đề tài");
        assertThat(send(3,2,1,"unavailable").getResponse().getStatus()).isEqualTo(200);
        assertThat(postAs(5,"topic/save","topic","1","operation","retire").getResolvedException()).hasMessage("INVALID_STATE");
        assertThat(html(5,"review/queue")).contains("Từ chối").doesNotContain("Gia hạn riêng");
        assertThat(postAs(5,"review/decide","project","1","revision","1","version","2","reason","Ngừng dùng",
                "decision","REJECTED","until","2026-12-12T08:00").getResponse().getStatus()).isEqualTo(302);
        assertThat(number("select count(*) from registration_extensions where due_before is null")).isOne();
    }

    @Test void concurrentEmptyClassExceptionsPreserveJsonEvidence() throws Exception {
        db.update("delete from class_students");
        var event=new Evidence("Thiếu lịch",time.now(),"course_classes",1L,"cũ \"x\"","mới\n2026");
        when(classes.getClassState(1L)).thenReturn(new ClassState(ClassStatus.ACTIVE,event.occurredAt(),null,null,null));
        var commands=new ExceptionCommands(client,classes,time,audit,(s,t,r,e)->Optional.of(5L));
        Callable<Long> open=()->tx.execute(t->commands.recordRegistrationOpeningBlock(1L,event).exceptionId());
        var keys=race(open,open);
        assertThat(keys.get(0)).isEqualTo(keys.get(1));
        var at=time.now();
        when(classes.getClassState(1L)).thenReturn(new ClassState(ClassStatus.ACTIVE,at,at,at,null));
        tx.execute(t->commands.resolveRegistrationOpeningBlock(1L,at,event));
        var events=org.mockito.ArgumentCaptor.forClass(AuditEvent.class);
        verify(audit,times(2)).record(events.capture());
        for (var entry:events.getAllValues()) {
            var json=tools.jackson.databind.json.JsonMapper.builder().build().readValue(entry.details(),Evidence.class);
            assertThat(json).isEqualTo(event);
        }
    }

    @Test void finalLecturerSurvivesLaterProjectUpdateButPredecessorLosesAccess() throws Exception {
        assigned();
        when(accounts.getAccount(7L)).thenReturn(new AccountSummary(7L,"GV2",UserType.LECTURER,true));
        assertThat(postAs(5,"assignment/replace","project","1","version","3","previous","1","lecturer","7",
                "reason","Đổi GV").getResponse().getStatus()).isEqualTo(302);
        db.update("update projects set status='COMPLETED',updated_at=now()+interval '2 days'");
        assertThat(reader(5).getFinalAssignment(1L)).isEmpty();
        db.update("update supervisor_assignments set ended_at=now() where ended_at is null");
        when(lecturers.isCurrentCoordinator(1L,5L)).thenReturn(false);
        var filter=new ReportFilter(null,null,null);
        assertThat(reader(7).getFinalAssignment(1L).orElseThrow().lecturerId()).isEqualTo(7L);
        assertThat(reader(7).getProject(1L).supervisorId()).isEqualTo(7L);
        assertThat(reader(7).getProject(1L).currentAssignmentId()).isNull();
        assertThat(reader(7).getClassProjectSummary(1L,filter).countsByStatus()).containsEntry(ProjectStatus.COMPLETED,1L);
        assertThat(reader(5).getClassProjectSummary(1L,filter).countsByStatus()).isEmpty();
        assertThatThrownBy(()->reader(5).getProject(1L)).hasMessage("ACCESS_DENIED");
    }

    @Test void concurrentAssignmentsCompeteForOneRemainingSlot() throws Exception {
        submitted();
        team(3,4);
        send(3,2,0,"");
        decide(1,1,1,"APPROVED");
        decide(2,2,1,"APPROVED");
        seedLoad(9);
        when(lecturers.getClassLecturers(1L)).thenReturn(List.of(new LecturerSummary(5L,"GV",true,10)));
        when(lecturers.getLecturerEligibility(1L,5L)).thenReturn(new Eligibility(true,true,10));
        when(milestones.getSubmissionOpportunity(anyLong(),anyLong())).thenReturn(
                new vn.edu.ptit.courseproject.assessment.contracts.dto.Opportunity(Instant.now(),List.of(),List.of(),true));
        var slots=race(()->postAs(5,"assignment/assign","project","1","version","2","lecturer","5"),
                ()->postAs(5,"assignment/assign","project","2","version","2","lecturer","5"));
        assertThat(slots).extracting(r->r.getResponse().getStatus()).containsExactlyInAnyOrder(302,409);
        assertThat(number("select count(*) from supervisor_assignments where lecturer_id=5 and ended_at is null")).isEqualTo(10);
        assertThat(number("select count(*) from projects where status='APPROVED'")).isOne();
    }

    @Test void at19_1AndAt19_3LockedMembersSurviveWithdrawal() throws Exception {
        submitted();
        assertThat(decide(1,1,1,"REVISION_REQUIRED").getResponse().getStatus()).isEqualTo(302);
        assertThat(change(2,"leave",1,0)).isBetween(400,499);
        when(accounts.getAccount(6L)).thenReturn(new AccountSummary(6L,"Giáo vụ",UserType.ADMIN,true));
        var response=postAs(6,"enrollment/update","stamp",rosterStamp(),"remove","2",
                "mandatory","yes","reason","Quyết định rút học phần sau khóa");
        assertThat(response.getResponse().getStatus()).isNotEqualTo(302);
        assertThat(number("select count(*) from group_members where group_id=1 and ended_at is null")).isEqualTo(2);
        assertThat(number("select count(*) from registrations where project_id=1")).isOne();
        assertThat(number("select count(*) from class_students where student_id=2 and in_scope")).isOne();
    }

    @Test void at19_11MandatoryTransferRechecksStudentAfterFormWasOpened() throws Exception {
        team(1,2);
        db.update("insert into users values(6,'admin@test.local','GVU','ADMIN',now(),now())");
        when(accounts.getAccount(6L)).thenReturn(new AccountSummary(6L,"GVU",UserType.ADMIN,true));
        String stamp=rosterStamp();
        when(accounts.getAccount(2L)).thenReturn(new AccountSummary(2L,"SV2",UserType.STUDENT,false));
        var response=postAs(6,"enrollment/update","stamp",stamp,"mandatory","yes","reason","Điều chuyển lớp",
                "remove","1","next1","2");
        assertThat(response.getResponse().getStatus()).isEqualTo(200);
        assertThat(response.getModelAndView().getModel()).containsKey("error");
        assertThat(number("select leader_id from student_groups where id=1")).isOne();
        assertThat(number("select count(*) from group_members where group_id=1 and ended_at is null")).isEqualTo(2);
        assertThat(number("select count(*) from class_students where in_scope")).isEqualTo(4);
        when(accounts.getAccount(2L)).thenReturn(new AccountSummary(2L,"SV2",UserType.STUDENT,true));
        var retry=postAs(6,"enrollment/update","stamp",rosterStamp(),"mandatory","yes","reason","Điều chuyển lớp",
                "remove","1","next1","2");
        assertThat(retry.getResponse().getStatus()).isEqualTo(302);
        assertThat(number("select leader_id from student_groups where id=1")).isEqualTo(2);
        assertThat(number("select count(*) from class_students where in_scope")).isEqualTo(3);
    }

    @Test void at19_11OutsiderAndLecturerCannotForceTransfer() throws Exception {
        team(1,2);
        when(accounts.getAccount(6L)).thenReturn(new AccountSummary(6L,"GVU",UserType.ADMIN,true));
        String stamp=rosterStamp();
        var response=postAs(6,"enrollment/update","stamp",stamp,"mandatory","yes","reason","Điều chuyển lớp",
                "remove","1","next1","3");
        assertThat(response.getResponse().getStatus()).isEqualTo(200);
        assertThat(response.getModelAndView().getModel()).containsKey("error");
        assertThat(postAs(5,"enrollment/update","stamp",stamp,"mandatory","yes","reason","Điều chuyển lớp",
                "remove","1","next1","2").getResponse().getStatus()).isEqualTo(403);
        assertThat(number("select leader_id from student_groups where id=1")).isOne();
        assertThat(number("select count(*) from class_students where in_scope")).isEqualTo(4);
    }

    @Test void at04_3RejectedProposalCannotChangeAfterDeadline() throws Exception {
        var now=freeze();
        submitted();
        assertThat(decide(1,1,1,"REJECTED").getResponse().getStatus()).isEqualTo(302);
        doReturn(now.plus(Duration.ofHours(48)).plusSeconds(1)).when(time).now();
        assertThat(send(1,1,2,"").getResolvedException()).hasMessage("DEADLINE_VIOLATION");
        assertThat(number("select count(*) from registrations where project_id=1")).isOne();
        assertThat(number("select count(*) from projects where status='REJECTED'")).isOne();
    }

    private String rosterStamp() throws Exception {
        var view=mvc.perform(get(ROOT+"enrollment").with(securityContext(TestSessions.forUser(6L))))
                .andExpect(status().isOk()).andReturn();
        return ((vn.edu.ptit.courseproject.registration.enrollment.application.RosterService.Page)
                view.getModelAndView().getModel().get("page")).stamp();
    }

    @Test void mandatoryRosterChangesReuseThenResolveException() throws Exception {
        when(accounts.getAccount(6L)).thenReturn(new AccountSummary(6L,"GVU",UserType.ADMIN,true));
        db.update("insert into users values(6,'admin@test.local','GVU','ADMIN',now(),now())");
        var now=Instant.now();
        when(classes.getRegistrationPolicy(1L)).thenReturn(new RegistrationPolicy(1L,4,4,now,
                now.plusSeconds(600),now.plusSeconds(300000),now.plusSeconds(400000),now,Duration.ofHours(48)));
        String open="select count(*) from business_exceptions where exception_type='ACADEMIC_ROSTER_CHANGE' and resolved_at is null";
        for (String student:List.of("4","3")) {
            var update=postAs(6,"enrollment/update","stamp",rosterStamp(),"mandatory","yes","reason","Điều chuyển","remove",student);
            assertThat(update.getResponse().getStatus()).isEqualTo(302);
            assertThat(update.getFlashMap().get("notice")).isNotNull();
            assertThat(number(open)).isOne();
        }
        verify(audit,times(2)).record(argThat(e->e.action().equals("ROSTER_CHANGE")));
        when(accounts.resolveStudentCodes(Set.of("SV3","SV4"))).thenReturn(Map.of("SV3",3L,"SV4",4L));
        assertThat(postAs(6,"enrollment/update","stamp",rosterStamp(),"add","sv3,SV4").getResponse().getStatus()).isEqualTo(302);
        assertThat(number(open)).isZero();
    }

    @Test void invalidReplacementPreservesInputAndClosedClassHidesForm() throws Exception {
        assigned();
        assertThat(postAs(5,"closure/project","project","1","version","3","basis","missing",
                "confirmed","yes","reason","Thiếu minh chứng").getResponse().getStatus()).isEqualTo(200);
        var response=postAs(5,"assignment/replace","project","1","version","3","previous","1","lecturer","7","reason"," ");
        assertThat(response.getResponse().getStatus()).isEqualTo(200);
        assertThat(response.getResponse().getContentAsString()).contains("cần ghi lý do","selected=\"selected\"");
        assertThat(response.getFlashMap().get("notice")).isNull();
        assertThat(number("select count(*) from supervisor_assignments")).isOne();
        when(classes.getClassInfo(1L)).thenReturn(new ClassInfo(1L,"PTTK",1L,1L,ClassStatus.CLOSED));
        assertThat(html(5,"assignment")).doesNotContain("assignment/replace");
    }

    @Test void disabledMemberCannotReplaceLeader() throws Exception {
        submitted();
        when(accounts.getAccount(6L)).thenReturn(new AccountSummary(6L,"GVU",UserType.ADMIN,true));
        when(accounts.getAccount(2L)).thenReturn(new AccountSummary(2L,"SV2",UserType.STUDENT,false));
        assertThat(html(6,"enrollment")).doesNotContain("Thay Trưởng nhóm đặc biệt");
        assertThat(postAs(6,"group/replace-leader","stamp",rosterStamp(),"leader","1","next","2",
                "reason","Thay đại diện").getResolvedException()).hasMessage("INVALID_STATE");
        assertThat(number("select leader_id from student_groups")).isOne();
    }

    @Test void fullDraftAllowsDecliningPendingInvitationAfterPolicyChange() throws Exception {
        team(1,2);
        change(1,"invite",1,3);
        var p=classes.getRegistrationPolicy(1L);
        when(classes.getRegistrationPolicy(1L)).thenReturn(new RegistrationPolicy(1L,2,2,p.registrationOpensAt(),
                p.registrationDueAt(),p.resubmissionDueAt(),p.reviewDueAt(),p.actualOpenAt(),p.resendDuration()));
        assertThat(change(3,"decline",1,2)).isEqualTo(302);
    }

    @Test void newDecisionReplacesOldPrivateDeadlineWithoutErasingIt(
            @Autowired vn.edu.ptit.courseproject.registration.closure.infrastructure.ClosureStore store) throws Exception {
        var now=freeze();
        allowExtensions(now);
        team(1,2);
        postAs(5,"topic/save","title","Danh mục","description","Mô tả");
        send(1,1,0,"1");
        assertThat(postAs(5,"review/decide","project","1","revision","1","version","1","reason","Sửa hồ sơ",
                "decision","REVISION_REQUIRED","until","2026-12-14T08:00").getResponse().getStatus()).isEqualTo(302);
        var later=java.sql.Timestamp.from(now.plus(Duration.ofHours(80)));
        assertThat(store.blocked(1,3,later)).isTrue();
        db.update("update topics set active=false where id=1");
        assertThat(postAs(5,"review/decide","project","1","revision","1","version","2","reason","Chọn lại",
                "decision","REJECTED","until","2026-12-13T08:00").getResponse().getStatus()).isEqualTo(302);
        assertThat(store.blocked(1,3,later)).isFalse();
        assertThat(reader(5).getClosureReadiness(1L).effectiveRegistrationEnd()).isEqualTo(now.plus(Duration.ofHours(72)));
        assertThat(number("select count(*) from registration_extensions")).isEqualTo(2);
    }

    @Test void csrfScopeAndValidation() throws Exception {
        mvc.perform(post(URL+"/create").with(securityContext(TestSessions.forUser(1L))))
                .andExpect(status().isForbidden());
        mvc.perform(post("/registration/classes/2/group/create").with(csrf())
                .with(securityContext(TestSessions.forUser(1L)))).andExpect(status().isForbidden());
        mvc.perform(post(URL+"/create").param("name","a".repeat(101)).with(csrf())
                .with(securityContext(TestSessions.forUser(1L)))).andExpect(status().isOk())
                .andExpect(model().attributeExists("nameError"));
        assertThat(number("select count(*) from student_groups")).isZero();
    }

    @Test void auditFailureRollsBackEverything() throws Exception {
        doThrow(new ContractException(ErrorCode.INVALID_STATE)).when(audit).record(any());
        assertThat(change(1,"create",0,0)).isGreaterThanOrEqualTo(400);
        for (String table : List.of("projects","student_groups","group_members"))
            assertThat(number("select count(*) from "+table)).isZero();
    }

    @Test void simultaneousInvitationsAllowOneMembership() throws Exception {
        for (int i=1;i<=2;i++) {
            assertThat(change(i,"create",0,0)).isEqualTo(302);
            assertThat(change(i,"invite",i,3)).isEqualTo(302);
        }
        var gate = new CyclicBarrier(2);
        var pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<Integer>> results = new ArrayList<>();
            for (long id : List.of(1L,2L)) results.add(pool.submit(() -> {
                gate.await(5,TimeUnit.SECONDS);
                return change(3,"accept",id,id);
            }));
            var codes = List.of(results.get(0).get(15,TimeUnit.SECONDS),results.get(1).get(15,TimeUnit.SECONDS));
            assertThat(codes).containsOnlyOnce(302).allMatch(c -> c==302 || c==409 || c==403);
        } finally {
            pool.shutdownNow();
        }
        assertThat(number("select count(*) from group_members where student_id=3 and ended_at is null")).isOne();
        assertThat(number("select count(*) from group_invitations where status='EXPIRED'")).isOne();
    }
}
