package vn.edu.ptit.courseproject.support.stubs;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import vn.edu.ptit.courseproject.academic.contracts.dto.*;
import vn.edu.ptit.courseproject.assessment.contracts.dto.*;
import vn.edu.ptit.courseproject.registration.contracts.dto.*;
import vn.edu.ptit.courseproject.shared.exception.*;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;

/** Read-only scenarios. Synthetic keys cannot be mistaken for IDs from PostgreSQL. */
public final class DevScenarioData {
    private static final Instant T=Instant.parse("2026-12-29T03:00:00Z");
    private static final List<String> CLASSES=List.of("L01","L02","L03","L04","L05","L06");
    private static final Set<String> OFFICE=Set.of("admin01","admin02");
    private static final Map<String,String> COORDINATORS=Map.of(
            "L01","gv01","L02","gv02","L03","gv03","L04","gv04","L05","gv07","L06","gv06");
    private static final Map<String,String> PROJECT_CLASSES=Map.ofEntries(
            Map.entry("L04/Nhóm 6","L04"),Map.entry("L04/sau đóng","L04"),
            Map.entry("L04/nhận trễ","L04"),Map.entry("L04/gia hạn","L04"),
            Map.entry("L05/Nhóm 1","L05"),Map.entry("L05/Nhóm 4","L05"),Map.entry("L05/Nhóm 5","L05"),
            Map.entry("L05/chưa khóa","L05"),Map.entry("L05/chưa phân công","L05"),
            Map.entry("L06/Nhóm 1","L06"),Map.entry("L05/đổi GVHD","L05"));
    private static final Map<String,String> CURRENT_ADVISORS=Map.of(
            "L04/Nhóm 6","gv07","L04/sau đóng","gv07","L04/nhận trễ","gv07","L04/gia hạn","gv07",
            "L05/Nhóm 1","gv08","L05/Nhóm 4","gv07","L05/Nhóm 5","gv07","L05/đổi GVHD","gv08");
    private static final Map<String,List<Integer>> STUDENTS=Map.of(
            "L05/Nhóm 1",List.of(71,72),"L05/Nhóm 4",List.of(77,78),
            "L05/Nhóm 5",List.of(79,80,81),"L06/Nhóm 1",List.of(1,2,3));
    private static final Set<String> ACTORS=Set.of("admin01","admin02","gv01","gv02","gv03","gv04",
            "gv05","gv06","gv07","gv08","gv09","sv01","sv10","sv43","sv77","sv78","sv90");
    private final CurrentUser current;

    public DevScenarioData(CurrentUser current) { this.current=current; }

    public static Long key(String label) { return -1L-Integer.toUnsignedLong(label.hashCode()); }

    private String authorizedActor() {
        Long id=current.requireUserId();
        return ACTORS.stream().filter(actor->!actor.equals("sv10") && key(actor).equals(id))
                .findFirst().orElseThrow(DevScenarioData::denied);
    }

    private String classCode(Long id) {
        authorizedActor();
        if (key("L02/đủ định mức").equals(id)) return "L02";
        return CLASSES.stream().filter(code->key(code).equals(id)).findFirst()
                .orElseThrow(()->new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
    }

    private String officeOrCoordinator(Long id) {
        String code=classCode(id);
        String actor=authorizedActor();
        if (!OFFICE.contains(actor) && !actor.equals(COORDINATORS.get(code))) throw denied();
        return code;
    }

    private String projectCode(Long id) {
        String actor=authorizedActor();
        String project=PROJECT_CLASSES.keySet().stream().filter(code->key(code).equals(id)).findFirst()
                .orElseThrow(()->new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
        String owner=PROJECT_CLASSES.get(project);
        boolean member=STUDENTS.getOrDefault(project,List.of()).stream().anyMatch(n->studentCode(n).equals(actor));
        if (!OFFICE.contains(actor) && !actor.equals(COORDINATORS.get(owner))
                && !actor.equals(CURRENT_ADVISORS.get(project))
                && !(project.equals("L06/Nhóm 1") && actor.equals("gv07")) && !member) throw denied();
        return project;
    }

    private String classInScope(Long id) {
        String code=classCode(id);
        String actor=authorizedActor();
        boolean lecturer=actor.equals("gv07") && !code.equals("L02") || actor.equals("gv08") && code.equals("L05");
        boolean student=actor.equals("sv01") && (code.equals("L01") || code.equals("L06"))
                || actor.equals("sv43") && code.equals("L03")
                || Set.of("sv77","sv78","sv90").contains(actor) && code.equals("L05");
        if (!OFFICE.contains(actor) && !actor.equals(COORDINATORS.get(code)) && !lecturer && !student)
            throw denied();
        return code;
    }

    public ClassInfo classInfo(Long id) {
        String code=classInScope(id);
        ClassStatus status=switch(code) {
            case "L01" -> ClassStatus.PREPARING;
            case "L06" -> ClassStatus.CLOSED;
            default -> ClassStatus.ACTIVE;
        };
        int sequence=CLASSES.indexOf(code);
        return new ClassInfo(id,code,key("MH0"+(1+sequence%3)),key(code.equals("L06")?"HK01":"HK02"),status);
    }

    public RegistrationPolicy policy(Long id) {
        String code=classInScope(id);
        Instant base=base(code);
        boolean early=code.compareTo("L05")<0;
        return new RegistrationPolicy(id,2,3,days(base,-60),days(base,code.equals("L02")?-1:early?4:-45),
                days(base,early?10:-40),days(base,early?14:-35),
                Set.of("L01","L02").contains(code)?null:days(base,-60),Duration.ofHours(48));
    }

    public Eligibility eligibility(Long id,Long lecturer) {
        String code=officeOrCoordinator(id);
        boolean eligible=lecturer.equals(key(COORDINATORS.get(code)))
                || lecturer.equals(key("gv07")) && !code.equals("L02")
                || lecturer.equals(key("gv08")) && code.equals("L05");
        boolean enabled=ACTORS.stream().filter(actor->actor.startsWith("gv")).anyMatch(actor->key(actor).equals(lecturer));
        return new Eligibility(eligible,enabled,10);
    }

    public Rubric lockedRubric(Long id) {
        String code=classInScope(id);
        if (Set.of("L01","L02").contains(code)) throw new ContractException(ErrorCode.INVALID_STATE);
        int[] weights=code.equals("L05")?new int[]{30,40,30}:new int[]{20,50,30};
        return new Rubric(id,List.of(
                criterion(code,CriterionCode.PROGRESS,"Tiến độ",weights[0]),
                criterion(code,CriterionCode.PRODUCT,"Sản phẩm",weights[1]),
                criterion(code,CriterionCode.REPORT,"Báo cáo",weights[2])),days(base(code),-60));
    }

    public EnrollmentSummary enrollment(Long id) {
        String code=officeOrCoordinator(id);
        return switch(code) {
            case "L01" -> new EnrollmentSummary(10,0,10,true,List.of());
            case "L02" -> new EnrollmentSummary(32,0,32,true,List.of());
            default -> throw unsupported("getEnrollmentSummary for "+code);
        };
    }

    public CapacitySummary capacity(Long id) {
        String code=officeOrCoordinator(id);
        return switch(code) {
            case "L01" -> new CapacitySummary(4,5,20,0,List.of());
            case "L02" -> key("L02/đủ định mức").equals(id)
                    ?new CapacitySummary(11,16,20,0,List.of())
                    :new CapacitySummary(11,16,10,0,List.of("Thiếu định mức hướng dẫn"));
            default -> throw unsupported("getCapacitySummary for "+code);
        };
    }

    public List<ExceptionSummary> exceptions(Long id) {
        String code=officeOrCoordinator(id);
        return switch(code) {
            case "L01" -> List.of();
            case "L02" -> List.of(new ExceptionSummary(key("L02/chưa mở"),new Scope(id,null,null),
                    ExceptionType.REGISTRATION_NOT_OPENED,"Thiếu định mức hướng dẫn",days(T,-60)));
            default -> throw unsupported("getOpenExceptions for "+code);
        };
    }

    public ProjectContext project(Long id) {
        String code=projectCode(id);
        var advisor=currentAssignment(code).orElse(null);
        ProjectStatus state=switch(code) {
            case "L05/chưa khóa" -> ProjectStatus.DRAFT;
            case "L05/chưa phân công" -> ProjectStatus.APPROVED;
            case "L05/Nhóm 4","L05/Nhóm 5" -> ProjectStatus.GRADING;
            case "L06/Nhóm 1" -> ProjectStatus.COMPLETED;
            default -> ProjectStatus.IN_PROGRESS;
        };
        return new ProjectContext(id,key(PROJECT_CLASSES.get(code)),key(code+"/group"),
                state==ProjectStatus.DRAFT?null:key(code+"/topic"),state,state==ProjectStatus.DRAFT?0:1,
                advisor==null?null:advisor.assignmentId(),advisor==null?null:advisor.lecturerId());
    }

    public Optional<Assignment> assignment(Long id) { return currentAssignment(projectCode(id)); }

    private Optional<Assignment> currentAssignment(String code) {
        String actor=CURRENT_ADVISORS.get(code);
        return actor==null?Optional.empty():Optional.of(new Assignment(key(code+"/assignment"),key(actor),
                code.equals("L05/Nhóm 1")?days(T,-32):code.startsWith("L04/") && !code.endsWith("Nhóm 6")?T:days(T,-52),null));
    }

    public List<StudentSummary> members(Long id) {
        String code=projectCode(id);
        if (code.equals("L05/chưa khóa")) throw new ContractException(ErrorCode.INVALID_STATE);
        var students=STUDENTS.get(code);
        if (students==null) throw unsupported("getLockedMembers for "+code);
        return students.stream().map(n->new StudentSummary(key(studentCode(n)),
                "SV%02d".formatted(n),"Sinh viên %02d".formatted(n),true)).toList();
    }

    public List<Milestone> milestones(Long id) {
        String code=classInScope(id);
        int shift=code.compareTo("L05")<0?50:0;
        Instant base=base(code);
        return List.of(new Milestone(key(code+"/progress"),MilestoneType.PROGRESS,
                        days(base,-31+shift),days(base,-24+shift),days(base,-22+shift)),
                new Milestone(key(code+"/final"),MilestoneType.FINAL,
                        days(base,-18+shift),days(base,-10+shift),days(base,-8+shift)));
    }

    public Opportunity opportunity(Long project,Long assignmentId) {
        String code=projectCode(project);
        if (!code.startsWith("L04/")) throw unsupported("getSubmissionOpportunity for "+code);
        officeOrCoordinator(key("L04"));
        var assignment=currentAssignment(code).orElseThrow(()->new ContractException(ErrorCode.INVALID_STATE));
        if (!assignment.assignmentId().equals(assignmentId)) throw new ContractException(ErrorCode.VERSION_CONFLICT);
        if (code.endsWith("Nhóm 6")) {
            var schedules=milestones(key("L04")).stream().map(m->new EffectiveSchedule(project,m.milestoneId(),
                    m.type(),m.opensAt(),m.dueAt(),m.closesAt(),false)).toList();
            return new Opportunity(assignment.startedAt(),schedules,List.of("Đã lưu căn cứ thời gian nộp"),false);
        }
        Instant due=code.endsWith("gia hạn")?days(T,7):days(T,-3);
        Instant closes=code.endsWith("gia hạn")?days(T,9):code.endsWith("nhận trễ")?days(T,2):days(T,-2);
        var schedule=new EffectiveSchedule(project,key("L04/final"),MilestoneType.FINAL,days(T,-10),due,closes,false);
        boolean unresolved=!code.endsWith("gia hạn");
        return new Opportunity(assignment.startedAt(),List.of(schedule),
                List.of(unresolved?"Cần khôi phục thời gian nộp đúng hạn":"Đã áp dụng hạn đúng hạn mới"),unresolved);
    }

    private static Criterion criterion(String code,CriterionCode kind,String name,int weight) {
        return new Criterion(key(code+"/"+kind),kind,name,BigDecimal.valueOf(weight));
    }

    private static Instant base(String code) { return code.equals("L06")?days(T,-200):T; }
    private static Instant days(Instant instant,int days) { return instant.plus(Duration.ofDays(days)); }
    private static String studentCode(int number) { return "sv%02d".formatted(number); }

    private static ContractException denied() { return new ContractException(ErrorCode.ACCESS_DENIED); }

    public static UnsupportedOperationException unsupported(String operation) {
        return new UnsupportedOperationException("Dev scenario does not implement "+operation);
    }
}
