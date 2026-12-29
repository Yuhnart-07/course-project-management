package vn.edu.ptit.courseproject.contracts;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.LecturerQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.RubricQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.EnrollmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.BusinessExceptionQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.GroupQuery;
import vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.academic.contracts.dto.Criterion;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.registration.contracts.dto.ExceptionType;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.registration.contracts.dto.StudentSummary;
import vn.edu.ptit.courseproject.shared.exception.*;
import vn.edu.ptit.courseproject.support.fixtures.ConsumerFixtures;

import static org.assertj.core.api.Assertions.*;
import static vn.edu.ptit.courseproject.support.fixtures.ConsumerFixtures.key;

final class ConsumerExpectations {
    private ConsumerExpectations() {}

    interface Queries {
        <Q> Q get(Class<Q> query);
    }

    record Scenario(Queries queries,AtomicReference<Long> actor) {
        void as(String login) { actor.set(key(login)); }
        <Q> Q query(Class<Q> type) { return queries.get(type); }
    }

    static void verify(Consumer<Scenario> checks) {
        var actor=new AtomicReference<Long>();
        var fixtures=new ConsumerFixtures(actor::get);
        checks.accept(new Scenario(new Queries() {
            @Override public <Q> Q get(Class<Q> type) { return fixtures.get(type); }
        },actor));
        if (ProviderSelectionTest.isDevBuild()) {
            try (var context=ProviderSelectionTest.devContext(()->Optional.ofNullable(actor.get()),"dev")) {
                context.refresh();
                checks.accept(new Scenario(new Queries() {
                    @Override public <Q> Q get(Class<Q> type) { return context.getBean(type); }
                },actor));
            }
        }
    }

    static void academic(Scenario s) {
        s.as("admin01");
        var roster=s.query(EnrollmentQuery.class);
        var assignments=s.query(AssignmentQuery.class);
        var calendar=s.query(MilestoneQuery.class);
        var exceptions=s.query(BusinessExceptionQuery.class);
        var classes=s.query(ClassQuery.class);
        Long l1=key("L01"), l2=key("L02");
        assertThat(classes.getClassInfo(l1).status()).isEqualTo(ClassStatus.PREPARING);
        assertThat(classes.getClassInfo(l2).status()).isEqualTo(ClassStatus.ACTIVE);
        assertThat(classes.getRegistrationPolicy(l2).actualOpenAt()).isNull();
        assertThat(classes.getRegistrationPolicy(l2).registrationOpensAt()).isNotNull();
        assertThat(roster.getEnrollmentSummary(l1).remainingCount()).isEqualTo(10);
        assertThat(roster.getEnrollmentSummary(l2).inScopeCount()).isEqualTo(32);
        assertThat(roster.getEnrollmentSummary(l2).lockedCount()).isZero();
        assertThat(assignments.getCapacitySummary(l1).minGroups()).isEqualTo(4);
        var capacity=assignments.getCapacitySummary(l2);
        assertThat(capacity.minGroups()).isEqualTo(11);
        assertThat(capacity.maxGroups()).isEqualTo(16);
        assertThat(capacity.availableSlots()).isEqualTo(10);
        Long adjusted=key("L02/đủ định mức");
        assertThat(assignments.getCapacitySummary(adjusted).availableSlots()).isEqualTo(20);
        var expired=classes.getRegistrationPolicy(adjusted);
        assertThat(expired.actualOpenAt()).isNull();
        assertThat(expired.registrationDueAt()).isBefore(ConsumerFixtures.T);
        assertThat(exceptions.getOpenExceptions(l1)).isEmpty();
        assertThat(exceptions.getOpenExceptions(l2)).singleElement().satisfies(exception->{
            assertThat(exception.exceptionType()).isEqualTo(ExceptionType.REGISTRATION_NOT_OPENED);
            assertThat(exception.scope().classId()).isEqualTo(l2);
        });
        var milestones=calendar.getClassMilestones(l2);
        assertThat(milestones).extracting(m->m.type()).containsExactly(MilestoneType.PROGRESS,MilestoneType.FINAL);
        assertThat(milestones).allSatisfy(m->{
            assertThat(m.opensAt()).isBefore(m.dueAt());
            assertThat(m.dueAt()).isBeforeOrEqualTo(m.closesAt());
        });
        s.as("gv03");
        denied(()->roster.getEnrollmentSummary(l2));
        denied(()->assignments.getCapacitySummary(l2));
        denied(()->calendar.getClassMilestones(l2));
        denied(()->exceptions.getOpenExceptions(l2));
        s.as("sv10");
        denied(()->classes.getClassInfo(l1));
        s.actor().set(null);
        denied(()->roster.getEnrollmentSummary(l2));
    }

    static void registration(Scenario s) {
        var classes=s.query(ClassQuery.class);
        var lecturers=s.query(LecturerQuery.class);
        var calendar=s.query(MilestoneQuery.class);
        Long l3=key("L03"), l4=key("L04");
        s.as("gv03");
        assertThat(classes.getClassInfo(l3).code()).isEqualTo("L03");
        assertThat(classes.getRegistrationPolicy(l3).actualOpenAt()).isNotNull();
        denied(()->classes.getRegistrationPolicy(l4));
        s.as("gv04");
        assertThat(classes.getClassInfo(l4).status()).isEqualTo(ClassStatus.ACTIVE);
        var policy=classes.getRegistrationPolicy(l4);
        assertThat(policy.minMembers()).isEqualTo(2);
        assertThat(policy.maxMembers()).isEqualTo(3);
        assertThat(policy.actualOpenAt()).isEqualTo(policy.registrationOpensAt());
        assertThat(policy.resubmissionDueAt()).isAfter(policy.registrationDueAt());
        assertThat(policy.reviewDueAt()).isAfter(policy.resubmissionDueAt());
        var eligible=lecturers.getLecturerEligibility(l4,key("gv07"));
        assertThat(eligible.isActive()).isTrue();
        assertThat(eligible.enabled()).isTrue();
        assertThat(eligible.maxSupervisedGroups()).isEqualTo(10);
        assertThat(lecturers.getLecturerEligibility(l4,key("gv08")).isActive()).isFalse();
        for (String sample : List.of("Nhóm 6","sau đóng","nhận trễ","gia hạn")) {
            String label="L04/"+sample;
            var result=calendar.getSubmissionOpportunity(key(label),key(label+"/assignment"));
            assertThat(result.evidence()).isNotEmpty();
            var end=result.schedules().stream().filter(m->m.milestoneType()==MilestoneType.FINAL).findFirst().orElseThrow();
            switch (sample) {
                case "Nhóm 6","gia hạn" -> {
                    assertThat(result.unresolved()).isFalse();
                    assertThat(result.accessFrom()).isBefore(end.dueAt());
                }
                case "sau đóng" -> {
                    assertThat(result.unresolved()).isTrue();
                    assertThat(result.accessFrom()).isAfter(end.closesAt());
                }
                default -> {
                    assertThat(result.unresolved()).isTrue();
                    assertThat(result.accessFrom()).isBetween(end.dueAt(),end.closesAt());
                }
            }
        }
        Long project=key("L04/Nhóm 6"), stale=key("L04/Nhóm 6/old");
        failure(ErrorCode.VERSION_CONFLICT,()->calendar.getSubmissionOpportunity(project,stale));
        s.as("gv03");
        denied(()->lecturers.getLecturerEligibility(l4,key("gv07")));
        denied(()->calendar.getSubmissionOpportunity(project,stale));
    }

    static void assessment(Scenario s) {
        var projects=s.query(ProjectQuery.class);
        var groups=s.query(GroupQuery.class);
        var assignments=s.query(AssignmentQuery.class);
        var rubric=s.query(RubricQuery.class);
        Long l5=key("L05"), p4=key("L05/Nhóm 4"), p5=key("L05/Nhóm 5");
        s.as("gv07");
        var project=projects.getProject(p4);
        assertThat(project.projectId()).isEqualTo(p4);
        assertThat(project.classId()).isEqualTo(l5);
        assertThat(project.version()).isEqualTo(1);
        assertThat(project.status()).isEqualTo(ProjectStatus.GRADING);
        assertThat(groups.getLockedMembers(p4)).extracting(StudentSummary::studentCode)
                .containsExactly("SV77","SV78");
        assertThat(groups.getLockedMembers(p5)).hasSize(3);
        assertThat(assignments.getCurrentAssignment(p4)).hasValueSatisfying(assignment->{
            assertThat(assignment.assignmentId()).isEqualTo(project.currentAssignmentId());
            assertThat(assignment.lecturerId()).isEqualTo(key("gv07"));
            assertThat(assignment.endedAt()).isNull();
        });
        var locked=rubric.getLockedRubric(project.classId());
        assertThat(locked.lockedAt()).isBefore(Instant.parse("2026-12-29T03:00:00Z"));
        assertThat(locked.criteria()).extracting(c->c.code().name()).containsExactly("PROGRESS","PRODUCT","REPORT");
        assertThat(locked.criteria()).extracting(Criterion::weightPercent)
                .usingElementComparator(BigDecimal::compareTo)
                .containsExactly(BigDecimal.valueOf(30),BigDecimal.valueOf(40),BigDecimal.valueOf(30));
        failure(ErrorCode.INVALID_STATE,()->groups.getLockedMembers(key("L05/chưa khóa")));
        assertThat(assignments.getCurrentAssignment(key("L05/chưa phân công"))).isEmpty();
        assertThat(assignments.getCurrentAssignment(key("L05/Nhóm 1")))
                .hasValueSatisfying(a->assertThat(a.lecturerId()).isEqualTo(key("gv08")));
        s.as("gv08");
        assertThat(assignments.getCurrentAssignment(key("L05/Nhóm 1"))).isPresent();
        denied(()->projects.getProject(p4));
        s.as("sv77");
        assertThat(projects.getProject(p4).classId()).isEqualTo(l5);
        denied(()->rubric.getLockedRubric(key("L03")));
        s.as("gv05");
        denied(()->assignments.getCurrentAssignment(key("L05/chưa phân công")));
        denied(()->groups.getLockedMembers(p4));
        s.as("gv09");
        denied(()->assignments.getCurrentAssignment(key("L05/đổi GVHD")));
        s.as("admin01");
        failure(ErrorCode.INVALID_STATE,()->rubric.getLockedRubric(key("L02")));
        assertThatThrownBy(()->rubric.getRubric(l5)).isInstanceOf(UnsupportedOperationException.class);
    }

    private static void denied(ThrowingCallable call) { failure(ErrorCode.ACCESS_DENIED,call); }

    private static void failure(ErrorCode code,ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOfSatisfying(ContractException.class,e->assertThat(e.code()).isEqualTo(code));
    }
}
