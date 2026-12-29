package vn.edu.ptit.courseproject.integration;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;

import vn.edu.ptit.courseproject.academic.contracts.query.*;
import vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery;
import vn.edu.ptit.courseproject.registration.contracts.dto.StudentSummary;
import vn.edu.ptit.courseproject.registration.contracts.query.*;
import vn.edu.ptit.courseproject.support.containers.PostgresTestContainer;
import vn.edu.ptit.courseproject.support.fixtures.ConsumerFixtures;
import vn.edu.ptit.courseproject.support.seed.*;

import static org.assertj.core.api.Assertions.assertThat;
import static vn.edu.ptit.courseproject.support.fixtures.ConsumerFixtures.*;

@Testcontainers
class ConsumerSeedParityTest {
    @Container static final PostgreSQLContainer POSTGRES=PostgresTestContainer.create();
    @TempDir static Path store;
    private static final TimeZone ORIGINAL_ZONE=TimeZone.getDefault();
    private static JdbcTemplate db;

    @BeforeAll static void loadCpm01() throws Exception {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
        var source=new DriverManagerDataSource(POSTGRES.getJdbcUrl(),POSTGRES.getUsername(),POSTGRES.getPassword());
        Flyway.configure().dataSource(source).load().migrate();
        db=new JdbcTemplate(source);
        new SeedImporter(source,new BCryptPasswordEncoder(4)).load(new SeedSettings(store,T,UUID.randomUUID().toString()));
    }

    @AfterAll static void restoreZone() { TimeZone.setDefault(ORIGINAL_ZONE); }

    @Test void academicCasesMatchClassSizeCapacityCalendarAndOpenExceptions() {
        var fixtures=new ConsumerFixtures(()->key("admin01"));
        for (String code : List.of("L01","L02")) {
            Long id=key(code);
            assertThat(fixtures.get(ClassQuery.class).getClassInfo(id).status().name())
                    .isEqualTo(db.queryForObject("select status from course_classes where code=?",String.class,code));
            assertThat(fixtures.get(ClassQuery.class).getRegistrationPolicy(id).actualOpenAt())
                    .isEqualTo(instant(db.queryForObject("select registration_actual_open_at from course_classes where code=?",OffsetDateTime.class,code)));
            assertThat(fixtures.get(EnrollmentQuery.class).getEnrollmentSummary(id).inScopeCount())
                    .isEqualTo(db.queryForObject("""
                            select count(*) from class_students s join course_classes c on c.id=s.class_id
                            where c.code=? and s.in_scope
                            """,Long.class,code));
            assertThat(fixtures.get(AssignmentQuery.class).getCapacitySummary(id).availableSlots())
                    .isEqualTo(db.queryForObject("""
                            select sum(l.max_supervised_groups) from class_lecturers l join course_classes c on c.id=l.class_id
                            where c.code=? and l.is_active
                            """,Long.class,code));
            var types=db.queryForList("""
                    select m.type from milestones m join course_classes c on c.id=m.class_id
                    where c.code=? order by m.opens_at
                    """,String.class,code);
            assertThat(fixtures.get(MilestoneQuery.class).getClassMilestones(id)).extracting(m->m.type().name())
                    .containsExactlyElementsOf(types);
            var exceptions=db.queryForList("""
                    select e.exception_type from business_exceptions e join course_classes c on c.id=e.class_id
                    where c.code=? and e.resolved_at is null order by e.id
                    """,String.class,code);
            assertThat(fixtures.get(BusinessExceptionQuery.class).getOpenExceptions(id))
                    .extracting(e->e.exceptionType().name()).containsExactlyElementsOf(exceptions);
        }
    }

    @Test void registrationCasesMatchActualOpeningAndAssignmentTiming() {
        var actor=new AtomicReference<>(key("gv03"));
        var fixtures=new ConsumerFixtures(actor::get);
        for (String code : List.of("L03","L04")) {
            if(code.equals("L04")) actor.set(key("gv04"));
            var policy=fixtures.get(ClassQuery.class).getRegistrationPolicy(key(code));
            var actual=db.queryForObject("select registration_actual_open_at from course_classes where code=?",OffsetDateTime.class,code);
            assertThat(policy.actualOpenAt()).isEqualTo(instant(actual));
        }
        var opportunity=fixtures.get(MilestoneQuery.class)
                .getSubmissionOpportunity(key("L04/Nhóm 6"),key("L04/Nhóm 6/assignment"));
        var actual=db.queryForObject("""
                select a.started_at from supervisor_assignments a join projects p on p.id=a.project_id
                join student_groups g on g.id=p.group_id join course_classes c on c.id=g.class_id
                where c.code='L04' and g.name='Nhóm 6' and a.ended_at is null
                """,OffsetDateTime.class);
        assertThat(opportunity.accessFrom()).isEqualTo(instant(actual));
        assertThat(opportunity.schedules().get(0).dueAt()).isAfter(opportunity.accessFrom());
        assertThat(opportunity.unresolved()).isFalse();
        assertThat(db.queryForObject("""
                select count(*) from student_groups g join course_classes c on c.id=g.class_id
                where c.code='L03' and g.membership_locked_at is null
                """,Integer.class)).isEqualTo(2);
    }

    @Test void assessmentCasesMatchVersionMembersRubricAndAdvisor() {
        var fixtures=new ConsumerFixtures(()->key("gv07"));
        for (String group : List.of("Nhóm 4","Nhóm 5")) {
            var sampleId=key("L05/"+group);
            var actual=db.queryForMap("""
                    select p.id,p.status,p.version,g.membership_locked_at from projects p
                    join student_groups g on g.id=p.group_id join course_classes c on c.id=g.class_id
                    where c.code='L05' and g.name=?
                    """,group);
            var sample=fixtures.get(ProjectQuery.class).getProject(sampleId);
            assertThat(actual).containsEntry("status",sample.status().name()).containsEntry("version",sample.version());
            assertThat(actual.get("membership_locked_at")).isNotNull();
            var roster=db.queryForList("""
                    select upper(a.username) from projects p join group_members m on m.group_id=p.group_id
                    join accounts a on a.user_id=m.student_id where p.id=? and m.ended_at is null
                    order by a.username
                    """,String.class,actual.get("id"));
            assertThat(fixtures.get(GroupQuery.class).getLockedMembers(sampleId)).extracting(StudentSummary::studentCode)
                    .containsExactlyElementsOf(roster);
            var active=db.queryForObject("""
                    select a.username from supervisor_assignments s join accounts a on a.user_id=s.lecturer_id
                    where s.project_id=? and s.ended_at is null
                    """,String.class,actual.get("id"));
            assertThat(fixtures.get(AssignmentQuery.class).getCurrentAssignment(sampleId)).hasValueSatisfying(a->
                    assertThat(a.lecturerId()).isEqualTo(key(active)));
        }
        var weights=db.queryForList("""
                select r.weight_percent from rubric_criteria r join course_classes c on c.id=r.class_id
                where c.code='L05' order by case r.code when 'PROGRESS' then 1 when 'PRODUCT' then 2 else 3 end
                """,BigDecimal.class);
        assertThat(fixtures.get(RubricQuery.class).getLockedRubric(key("L05")).criteria())
                .extracting(r->r.weightPercent()).usingElementComparator(BigDecimal::compareTo)
                .containsExactlyElementsOf(weights);
        assertThat(db.queryForObject("""
                select count(*) from supervisor_assignments s join projects p on p.id=s.project_id
                join student_groups g on g.id=p.group_id join course_classes c on c.id=g.class_id
                join accounts a on a.user_id=s.lecturer_id
                where c.code='L05' and g.name='Nhóm 1' and a.username='gv07' and s.ended_at is not null
                and exists(select from coordinator_assignments k where k.class_id=c.id and k.lecturer_id=s.lecturer_id and k.ended_at is null)
                """,Integer.class)).isOne();
    }

    @Test void closedClassKeepsPublishedHistoryAndSeparatesAbsentStudents() {
        assertThat(db.queryForObject("select status from course_classes where code='L06'",String.class)).isEqualTo("CLOSED");
        assertThat(db.queryForMap("""
                select count(*) filter (where p.status='COMPLETED') as finished,
                       count(*) filter (where p.status='NOT_COMPLETED') as incomplete,
                       count(*) filter (where s.status='PUBLISHED' and s.published_finalization_id is not null) as published
                from projects p join student_groups g on g.id=p.group_id join course_classes c on c.id=g.class_id
                left join grade_sheets s on s.project_id=p.id where c.code='L06'
                """)).containsEntry("finished",5L).containsEntry("incomplete",1L).containsEntry("published",5L);
        assertThat(db.queryForObject("""
                select count(*) from supervisor_assignments a join projects p on p.id=a.project_id
                join student_groups g on g.id=p.group_id join course_classes c on c.id=g.class_id
                where c.code='L06' and a.ended_at is null
                """,Integer.class)).isZero();
        assertThat(db.queryForObject("""
                select count(*) from class_students s join course_classes c on c.id=s.class_id where c.code='L06'
                """,Integer.class)).isEqualTo(19);
        assertThat(db.queryForList("""
                select a.username from class_students s join course_classes c on c.id=s.class_id
                join accounts a on a.user_id=s.student_id where c.code='L06' and s.non_participation_at is not null
                """,String.class)).containsExactly("sv19");
    }

    private static Instant instant(OffsetDateTime value) { return value==null?null:value.toInstant(); }
}
