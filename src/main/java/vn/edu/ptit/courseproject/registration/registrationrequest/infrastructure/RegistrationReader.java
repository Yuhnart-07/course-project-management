package vn.edu.ptit.courseproject.registration.registrationrequest.infrastructure;

import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import vn.edu.ptit.courseproject.registration.contracts.dto.*;
import vn.edu.ptit.courseproject.shared.exception.*;
import vn.edu.ptit.courseproject.shared.pagination.*;
import vn.edu.ptit.courseproject.shared.time.ServerTime;
import vn.edu.ptit.courseproject.academic.contracts.query.*;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.registration.group.domain.GroupSizePolicy;
import vn.edu.ptit.courseproject.registration.contracts.query.*;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;
import java.util.stream.Collectors;
import java.util.function.Function;

/** Construct only after the module owners have agreed on provider selection. */
public class RegistrationReader implements EnrollmentQuery, GroupQuery, TopicQuery,
        ProjectQuery, AssignmentQuery, BusinessExceptionQuery {
    private final JdbcClient db;
    private final ClassQuery classes;
    private final LecturerQuery lecturers;
    private final AccountQuery accounts;
    private final CurrentUser current;
    private final ServerTime time;
    private final Function<Set<Long>,Map<Long,String>> studentCodes;

    public RegistrationReader(JdbcClient db, ClassQuery classes, LecturerQuery lecturers,
            AccountQuery accounts, CurrentUser current, ServerTime time,
            Function<Set<Long>,Map<Long,String>> studentCodes) {
        this.db=db;
        this.classes=classes;
        this.lecturers=lecturers;
        this.accounts=accounts;
        this.current=current;
        this.time=time;
        this.studentCodes=studentCodes;
    }

    private static ContractException denied() { return new ContractException(ErrorCode.ACCESS_DENIED); }
    private static ContractException invalid() { return new ContractException(ErrorCode.INVALID_STATE); }

    private record Access(long actor,boolean staff,boolean student) {}

    private Access access(long classroom) {
        long actor=current.requireUserId();
        var user=accounts.getAccount(actor);
        if (user.userId()!=actor || !user.enabled() || classes.getClassInfo(classroom).classId()!=classroom)
            throw denied();
        boolean staff=user.userType()==UserType.ADMIN || (user.userType()==UserType.LECTURER
                && lecturers.isCurrentCoordinator(classroom,actor));
        boolean student=user.userType()==UserType.STUDENT;
        if (student && !enrolled(classroom,actor)) throw denied();
        return new Access(actor,staff,student);
    }

    private void staff(long classroom) {
        if (!access(classroom).staff()) throw denied();
    }

    private boolean enrolled(long classroom,long student) {
        return db.sql("select exists(select 1 from class_students where class_id=? and student_id=? and in_scope)")
                .params(classroom,student).query(Boolean.class).single();
    }

    private List<StudentSummary> students(List<Long> ids) {
        if (ids.isEmpty()) return List.of();
        var keys=Set.copyOf(ids);
        var codes=studentCodes.apply(keys);
        var names=new HashMap<Long,String>();
        accounts.getAccounts(keys).forEach(a -> names.put(a.userId(),a.fullName()));
        return ids.stream().map(id -> {
            if (!codes.containsKey(id) || !names.containsKey(id)) throw denied();
            return new StudentSummary(id,codes.get(id),names.get(id),true);
        }).toList();
    }

    private static <T> PageResult<T> page(List<T> items,PageRequest page,Comparator<T> order) {
        return new PageResult<>(items.stream().sorted(page.descending()?order.reversed():order)
                .skip((long)page.page()*page.size()).limit(page.size()).toList(),items.size());
    }

    private static void basic(ReportFilter filter) {
        if (filter.assignmentId()!=null || filter.milestoneId()!=null || filter.status()!=null)
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
    }

    private long studentActor() {
        long actor = current.requireUserId();
        var account = accounts.getAccount(actor);
        if (account.userId()!=actor || !account.enabled() || account.userType()!=UserType.STUDENT) throw denied();
        return actor;
    }

    @Override public List<Long> getMyClassIds() {
        return db.sql("select class_id from class_students where student_id=? and in_scope order by class_id desc")
                .param(studentActor()).query(Long.class).list();
    }

    @Override public Optional<StudentProject> getMyProject(Long classId) {
        long actor = studentActor();
        if (!enrolled(classId, actor)) throw denied();
        return db.sql("""
                select p.id project_id, g.name group_name, (g.leader_id=m.student_id) leader, p.status
                from group_members m join student_groups g on g.id=m.group_id and g.class_id=m.class_id
                join projects p on p.group_id=g.id
                join class_students cs on cs.class_id=m.class_id and cs.student_id=m.student_id
                where m.student_id=? and m.class_id=? and m.ended_at is null
                  and g.dissolved_at is null and cs.in_scope
                """).params(actor, classId).query(StudentProject.class).optional();
    }

    @Override public boolean isInScope(Long classroom,Long student) {
        // A student's class permission already depends on this query in Academic.
        long actor=current.requireUserId();
        var account=accounts.getAccount(actor);
        if (account.userId()!=actor || !account.enabled()) throw denied();
        if (account.userType()==UserType.STUDENT) {
            if (actor!=student) throw denied();
            return enrolled(classroom,actor);
        }
        var a=access(classroom);
        if (!a.staff() && a.actor()!=student) throw denied();
        return enrolled(classroom,student);
    }

    @Override public PageResult<StudentSummary> getClassStudents(Long classroom,ReportFilter filter,PageRequest request) {
        staff(classroom);
        basic(filter);
        request.validateSort(Set.of("studentId","studentCode","fullName"));
        var ids=db.sql("select student_id from class_students where class_id=? and in_scope order by student_id")
                .param(classroom).query(Long.class).list();
        Comparator<StudentSummary> order=switch(Objects.toString(request.sortBy(),"")) {
            case "studentCode" -> Comparator.comparing(StudentSummary::studentCode);
            case "fullName" -> Comparator.comparing(StudentSummary::fullName);
            default -> Comparator.comparing(StudentSummary::studentId);
        };
        return page(students(ids),request,order.thenComparing(StudentSummary::studentId));
    }

    @Override public EnrollmentSummary getEnrollmentSummary(Long classroom) {
        if (!classes.isRegistrationOpeningTask(classroom)) staff(classroom);
        var policy=classes.getRegistrationPolicy(classroom);
        return db.sql("""
                select count(*) total,count(g.membership_locked_at) locked,
                    count(*) filter (where s.non_participation_at is null and g.membership_locked_at is null
                        and p.status is distinct from 'NOT_COMPLETED') remaining
                from class_students s
                left join group_members m on m.class_id=s.class_id and m.student_id=s.student_id and m.ended_at is null
                left join student_groups g on g.id=m.group_id and g.dissolved_at is null
                left join projects p on p.group_id=g.id
                where s.class_id=? and s.in_scope
                """).param(classroom).query((rs,i)->{
                    int n=rs.getInt("total"),locked=rs.getInt("locked"),remaining=rs.getInt("remaining");
                    boolean feasible=new GroupSizePolicy(policy.minMembers(),policy.maxMembers()).canPartition(remaining);
                    return new EnrollmentSummary(n,locked,remaining,feasible,
                            feasible?List.of():List.of("Số sinh viên còn lại chưa thể chia nhóm."));
                }).single();
    }

    private boolean member(long group,long actor) {
        return db.sql("select exists(select 1 from group_members where group_id=? and student_id=? and ended_at is null)")
                .params(group,actor).query(Boolean.class).single();
    }

    // Prefer the active assignment, otherwise only the last supervisor of a terminal project.
    private static final String VISIBLE_ASSIGNMENT = """
                left join lateral (
                    select * from supervisor_assignments sa where sa.project_id=p.id
                      and (sa.ended_at is null or p.status in ('COMPLETED','NOT_COMPLETED'))
                    order by sa.ended_at desc nulls first,sa.started_at desc,sa.id desc limit 1
                ) a on true
                """;

    @Override public List<AssessmentProject> getAssessmentProjects(Long classId) {
        var actor=access(classId);
        if (actor.student()) throw denied();
        return db.sql("""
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
                """).params(classId,actor.staff(),actor.actor()).query(AssessmentProject.class).list();
    }

    @Override public List<StudentSummary> getAssessmentStudents(Long classId, Set<Long> projectIds) {
        var allowed=getAssessmentProjects(classId).stream().map(AssessmentProject::projectId).collect(Collectors.toSet());
        if (!allowed.containsAll(projectIds)) throw denied();
        if (projectIds.isEmpty()) return List.of();
        var scope=db.sql("""
                select distinct m.student_id, cs.in_scope
                from projects p join student_groups g on g.id=p.group_id
                join group_members m on m.group_id=g.id and m.ended_at is null
                join class_students cs on cs.class_id=g.class_id and cs.student_id=m.student_id
                where g.class_id=:classId and g.dissolved_at is null and p.id in (:projects)
                order by m.student_id
                """).param("classId",classId).param("projects",projectIds)
                .query((rs,i)->Map.entry(rs.getLong(1),rs.getBoolean(2))).list();
        var ids=scope.stream().map(Map.Entry::getKey).toList();
        var roster=students(ids);
        var result=new ArrayList<StudentSummary>();
        for (int i=0;i<roster.size();i++) {
            var student=roster.get(i);
            result.add(new StudentSummary(ids.get(i),student.studentCode(),student.fullName(),scope.get(i).getValue()));
        }
        return result;
    }

    @Override public ProjectContext getProject(Long project) {
        var p=db.sql("""
                select p.id project_id,g.class_id,p.group_id,p.topic_id,p.status,p.version,
                  case when a.ended_at is null then a.id end current_assignment_id,a.lecturer_id supervisor_id
                from projects p join student_groups g on g.id=p.group_id
                """ + VISIBLE_ASSIGNMENT + """
                where p.id=? and g.dissolved_at is null
                """).param(project).query(ProjectContext.class).optional().orElseThrow(RegistrationReader::denied);
        var a=access(p.classId());
        if (!a.staff() && !(a.student() ? member(p.groupId(),a.actor()) : Objects.equals(p.supervisorId(),a.actor())))
            throw denied();
        return p;
    }

    @Override public GroupSummary getGroup(Long group) {
        var g=db.sql("""
                select id group_id,class_id,name,leader_id,membership_locked_at locked_at,dissolved_at
                from student_groups where id=?
                """).param(group).query(GroupSummary.class).optional().orElseThrow(RegistrationReader::denied);
        if (!access(g.classId()).staff())
            getProject(db.sql("select id from projects where group_id=?").param(group).query(Long.class).single());
        return g;
    }

    @Override public List<StudentSummary> getLockedMembers(Long project) {
        var p=getProject(project);
        if (getGroup(p.groupId()).lockedAt()==null) throw invalid();
        return students(db.sql("""
                select m.student_id from group_members m join class_students s
                on s.class_id=m.class_id and s.student_id=m.student_id
                where m.group_id=? and m.ended_at is null and s.in_scope order by m.student_id
                """).param(p.groupId()).query(Long.class).list());
    }

    @Override public boolean isOfficialMember(Long project,Long student) {
        var p=getProject(project);
        return getGroup(p.groupId()).lockedAt()!=null && enrolled(p.classId(),student) && member(p.groupId(),student);
    }

    @Override public List<AssignmentOption> getVisibleAssignments(Long classId) {
        var actor = access(classId);
        if (actor.student()) throw denied();
        return db.sql("""
                select a.id assignment_id, p.id project_id, g.name group_name, p.status
                from projects p join student_groups g on g.id=p.group_id
                """ + VISIBLE_ASSIGNMENT + """
                where g.class_id=? and g.dissolved_at is null and a.id is not null
                  and (? or a.lecturer_id=?)
                order by g.name,p.id
                """).params(classId,actor.staff(),actor.actor()).query(AssignmentOption.class).list();
    }

    @Override public Optional<Assignment> getCurrentAssignment(Long project) {
        getProject(project);
        return db.sql("select id assignment_id,lecturer_id,started_at,ended_at from supervisor_assignments where project_id=? and ended_at is null")
                .param(project).query(Assignment.class).optional();
    }

    private Optional<Assignment> finalAssignment(long project) {
        return db.sql("""
                select a.id assignment_id,a.lecturer_id,a.started_at,a.ended_at from supervisor_assignments a
                join projects p on a.project_id=p.id where p.id=? and p.status in ('COMPLETED','NOT_COMPLETED')
                and a.ended_at is not null and not exists (
                    select 1 from supervisor_assignments cur where cur.project_id=p.id and cur.ended_at is null)
                order by a.ended_at desc,a.started_at desc,a.id desc limit 1
                """).param(project).query(Assignment.class).optional();
    }

    @Override public Optional<Assignment> getFinalAssignment(Long project) {
        getProject(project);
        return finalAssignment(project);
    }

    @Override public CapacitySummary getCapacitySummary(Long classroom) {
        var enrollment=getEnrollmentSummary(classroom);
        var policy=classes.getRegistrationPolicy(classroom);
        var loads=db.sql("""
                select a.lecturer_id,count(*) from supervisor_assignments a join projects p on p.id=a.project_id
                join student_groups g on g.id=p.group_id where g.class_id=? and a.ended_at is null
                and p.status in ('IN_PROGRESS','FINAL_SUBMITTED','GRADING','GRADED') group by a.lecturer_id
                """).param(classroom).query((rs,i)->Map.entry(rs.getLong(1),rs.getLong(2))).list().stream()
                .collect(Collectors.toMap(Map.Entry::getKey,Map.Entry::getValue));
        long available=0;
        for (var l:lecturers.getClassLecturers(classroom)) {
            var e=lecturers.getLecturerEligibility(classroom,l.lecturerId());
            if (l.isActive() && e.enabled() && e.isActive())
                available+=Math.max(0,Math.min(10,e.maxSupervisedGroups())-loads.getOrDefault(l.lecturerId(),0L));
        }
        long waiting=db.sql("""
                select count(*) from student_groups g join projects p on p.group_id=g.id
                where g.class_id=? and g.membership_locked_at is not null and g.dissolved_at is null
                  and p.status in ('SUBMITTED','REVISION_REQUIRED','REJECTED','APPROVED')
                """).param(classroom).query(Long.class).single();
        long n=enrollment.feasible()?enrollment.remainingCount():0;
        long min=waiting+(n+policy.maxMembers()-1)/policy.maxMembers();
        long max=waiting+n/policy.minMembers();
        var warnings=new ArrayList<>(enrollment.warnings());
        if (available<min) warnings.add("Thiếu năng lực hướng dẫn.");
        else if (available<max) warnings.add("Có nguy cơ thiếu năng lực hướng dẫn.");
        return new CapacitySummary(min,max,available,waiting,warnings);
    }

    private List<TopicSummary> topics(long classroom,Long group) {
        var a=access(classroom);
        if (!a.staff() && !a.student()) throw denied();
        if (group!=null && getGroup(group).classId()!=classroom) throw denied();
        return db.sql("""
                select t.id topic_id,t.title,t.description,t.source,
                  (t.active and not exists(select 1 from topic_approvals ta where ta.topic_id=t.id)) available
                  ,case when t.source='PROPOSED' then owner.name end owner_group_name
                from topics t left join student_groups owner on owner.id=t.owner_group_id and owner.class_id=t.class_id
                where t.class_id=? and (t.active or ?)
                and (t.source='CATALOG' or ((? or exists(select 1 from group_members m
                  where m.group_id=t.owner_group_id and m.student_id=? and m.ended_at is null))
                  and (cast(? as bigint) is null or t.owner_group_id=?))) order by t.id
                """).params(classroom,a.staff(),a.staff(),a.actor()).param(group).param(group)
                .query(TopicSummary.class).list();
    }

    @Override public PageResult<TopicSummary> searchTopics(Long classroom,ReportFilter filter,PageRequest request) {
        var items=topics(classroom,null);
        basic(filter);
        request.validateSort(Set.of("topicId","title"));
        Comparator<TopicSummary> order="title".equals(request.sortBy()) ?
                Comparator.comparing(TopicSummary::title) : Comparator.comparing(TopicSummary::topicId);
        return page(items,request,order.thenComparing(TopicSummary::topicId));
    }

    @Override public Availability getTopicAvailability(Long classroom,Long topic,Long group) {
        var t=topics(classroom,group).stream().filter(x -> x.topicId().equals(topic)).findFirst()
                .orElseThrow(RegistrationReader::denied);
        return new Availability(t.available(),t.available()?null:"Đề tài không còn khả dụng.");
    }

    private record Revision(long id,int number,String title,String description,String objectives,String scope,Instant submitted) {}

    @Override public PageResult<HistoryItem> getProjectHistory(Long project,PageRequest request) {
        getProject(project);
        request.validateSort(Set.of("revisionNo","submittedAt"));
        var revisions=db.sql("""
                select id,revision_no number,title_snapshot title,description_snapshot description,
                  objectives_snapshot objectives,scope_snapshot scope,submitted_at submitted
                from registrations where project_id=?
                """).param(project).query(Revision.class).list();
        Comparator<Revision> order="submittedAt".equals(request.sortBy()) ?
                Comparator.comparing(Revision::submitted) : Comparator.comparingInt(Revision::number);
        var slice=page(revisions,request,order.thenComparingInt(Revision::number));
        var history=new ArrayList<HistoryItem>();
        for (var r:slice.items()) {
            var decisions=db.sql("""
                    select decision,decided_at,reason,notified_at,resubmit_due_at,
                      extract(epoch from required_resend_duration)::bigint seconds
                    from review_decisions where registration_id=? order by id
                    """).param(r.id()).query((rs,i)->new ReviewDecision(Decision.valueOf(rs.getString(1)),
                        rs.getTimestamp(2).toInstant(),rs.getString(3),instant(rs.getTimestamp(4)),
                        instant(rs.getTimestamp(5)),rs.getObject(6)==null?null:Duration.ofSeconds(rs.getLong(6)))).list();
            var due=db.sql("""
                    select greatest(d.resubmit_due_at,(select max(due_after) from registration_extensions
                      where decision_id=d.id)) from review_decisions d where registration_id=? order by d.id desc limit 1
                    """).param(r.id()).query(Timestamp.class).optional().map(Timestamp::toInstant).orElse(null);
            history.add(new HistoryItem(r.number(),new RegistrationSnapshot(r.title(),r.description(),r.objectives(),
                    r.scope()),r.submitted(),decisions,due));
        }
        return new PageResult<>(history,revisions.size());
    }

    private static Instant instant(Timestamp value) { return value==null?null:value.toInstant(); }

    @Override public ProjectSummary getClassProjectSummary(Long classroom,ReportFilter filter) {
        var a=access(classroom);
        if (a.student()) throw denied();
        if (filter.milestoneId()!=null) throw new ContractException(ErrorCode.VALIDATION_FAILED);
        var counts=new EnumMap<ProjectStatus,Long>(ProjectStatus.class);
        var rows=db.sql("""
                select p.status,count(*) from projects p join student_groups g on g.id=p.group_id
                """ + VISIBLE_ASSIGNMENT + """
                where g.class_id=? and g.dissolved_at is null and (? or a.lecturer_id=?)
                  and (cast(? as bigint) is null or a.id=?) group by p.status
                """).params(classroom,a.staff(),a.actor()).param(filter.assignmentId()).param(filter.assignmentId())
                .query((rs,i)->Map.entry(ProjectStatus.valueOf(rs.getString(1)),rs.getLong(2))).list();
        if (filter.status()!=null && Arrays.stream(ProjectStatus.values()).noneMatch(x->x.name().equals(filter.status())))
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        for (var row:rows) if (filter.status()==null || row.getKey().name().equals(filter.status()))
            counts.put(row.getKey(),row.getValue());
        long pending=counts.getOrDefault(ProjectStatus.SUBMITTED,0L);
        var end=classes.getRegistrationPolicy(classroom).reviewDueAt();
        long late=end!=null && time.now().isAfter(end)?pending:0;
        return new ProjectSummary(counts,pending,late,late>0?List.of("Còn hồ sơ quá hạn xét duyệt."):List.of());
    }

    @Override public List<ExceptionSummary> getOpenExceptions(Long classroom) {
        if (!classes.isRegistrationOpeningTask(classroom)) staff(classroom);
        return db.sql("""
                select id,project_id,student_id,exception_type,reason,recorded_at from business_exceptions
                where class_id=? and resolved_at is null order by id
                """).param(classroom).query((rs,i)->new ExceptionSummary(rs.getLong(1),
                    new Scope(classroom,rs.getObject(2,Long.class),rs.getObject(3,Long.class)),
                    ExceptionType.valueOf(rs.getString(4)),rs.getString(5),rs.getTimestamp(6).toInstant())).list();
    }

    @Override public List<ExceptionSummary> getRelevantExceptions(Scope scope) {
        var open=getOpenExceptions(scope.classId());
        var project=scope.projectId()==null?null:getProject(scope.projectId());
        if (project!=null && !project.classId().equals(scope.classId())) throw denied();
        if (scope.studentId()!=null && (!enrolled(scope.classId(),scope.studentId()) ||
                (project!=null && !member(project.groupId(),scope.studentId())))) throw denied();
        return open.stream().filter(e->{
            var s=e.scope();
            if (s.projectId()==null && s.studentId()==null) return true;
            if (project!=null && project.projectId().equals(s.projectId())) return true;
            if (scope.studentId()!=null && scope.studentId().equals(s.studentId())) return true;
            if (project!=null && s.studentId()!=null && member(project.groupId(),s.studentId())) return true;
            return scope.studentId()!=null && s.projectId()!=null &&
                    member(getProject(s.projectId()).groupId(),scope.studentId());
        }).toList();
    }

    @Override public ClosureReadiness getClosureReadiness(Long classroom) {
        staff(classroom);
        var policy=classes.getRegistrationPolicy(classroom);
        if (policy.actualOpenAt()==null || policy.resubmissionDueAt()==null) throw invalid();
        Set<Long> pending=new TreeSet<>(),missing=new TreeSet<>(),duplicate=new TreeSet<>(),
                assignments=new TreeSet<>(),exceptions=new TreeSet<>();
        db.sql("""
                select p.id,p.status,a.id from projects p join student_groups g on g.id=p.group_id
                left join supervisor_assignments a on a.project_id=p.id and a.ended_at is null
                where g.class_id=? and g.dissolved_at is null
                """).param(classroom).query((rs,i)->{
                    if (!Set.of("COMPLETED","NOT_COMPLETED").contains(rs.getString(2))) pending.add(rs.getLong(1));
                    if (rs.getObject(3)!=null) assignments.add(rs.getLong(3));
                    return true;
                }).list();
        db.sql("""
                select s.student_id, (s.non_participation_at is not null)::int +
                    count(p.id) filter (where p.status in ('COMPLETED','NOT_COMPLETED')) n
                from class_students s left join group_members m on m.class_id=s.class_id
                    and m.student_id=s.student_id and m.ended_at is null
                left join student_groups g on g.id=m.group_id and g.dissolved_at is null
                left join projects p on p.group_id=g.id where s.class_id=? and s.in_scope
                group by s.student_id,s.non_participation_at
                """).param(classroom).query((rs,i)->{
                    if (rs.getLong(2)==0) missing.add(rs.getLong(1));
                    if (rs.getLong(2)>1) duplicate.add(rs.getLong(1));
                    return true;
                }).list();
        getOpenExceptions(classroom).forEach(e->exceptions.add(e.exceptionId()));
        var end=db.sql("""
                select max(e.due_after) from registration_extensions e join projects p on e.project_id=p.id
                join student_groups g on p.group_id=g.id where g.class_id=? and g.dissolved_at is null
                and p.status in ('SUBMITTED','REVISION_REQUIRED','REJECTED')
                and (e.decision_id is null or e.decision_id=(
                    select d.id from review_decisions d join registrations r on r.id=d.registration_id
                    where r.project_id=p.id order by r.revision_no desc,d.id desc limit 1))
                """).param(classroom).query(Timestamp.class).optional().map(Timestamp::toInstant)
                .filter(x->x.isAfter(policy.resubmissionDueAt())).orElse(policy.resubmissionDueAt());
        return new ClosureReadiness(pending,missing,duplicate,assignments,exceptions,end);
    }
}
