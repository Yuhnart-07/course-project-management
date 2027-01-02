package vn.edu.ptit.courseproject.registration.assignment.application;

import java.util.*;
import java.sql.Timestamp;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.assessment.contracts.command.GradingAssignmentCommand;
import vn.edu.ptit.courseproject.assessment.contracts.query.*;
import vn.edu.ptit.courseproject.registration.assignment.infrastructure.AssignmentStore;
import vn.edu.ptit.courseproject.registration.assignment.infrastructure.AssignmentStore.Entry;
import vn.edu.ptit.courseproject.registration.review.application.StaffAccess;
import vn.edu.ptit.courseproject.shared.exception.*;
import vn.edu.ptit.courseproject.shared.time.ServerTime;
import static vn.edu.ptit.courseproject.registration.review.application.StaffAccess.*;

@Service
public class AssignmentService {
    private final AssignmentStore store;
    private final StaffAccess access;
    private final Optional<MilestoneQuery> milestones;
    private final Optional<GradingQuery> grading;
    private final Optional<GradingAssignmentCommand> transfer;
    private final ServerTime time;

    public AssignmentService(AssignmentStore store,StaffAccess access,Optional<MilestoneQuery> milestones,
            Optional<GradingQuery> grading,Optional<GradingAssignmentCommand> transfer,ServerTime time) {
        this.store=store;
        this.access=access;
        this.milestones=milestones;
        this.grading=grading;
        this.transfer=transfer;
        this.time=time;
    }

    public record Choice(long lecturer,String name,long load,boolean eligible,int limit) {
        public boolean available() { return eligible && load<limit; }
    }
    public record Page(List<Entry> entries,List<Choice> choices,Map<Long,Integer> grades) {
        public boolean canAssign(Entry entry) {
            return choices.stream().anyMatch(c -> c.available() && !Long.valueOf(c.lecturer()).equals(entry.lecturer()));
        }

        public String advisor(Entry entry) {
            if (entry.lecturer() == null) return "Chưa phân công";
            return choices.stream().filter(c -> entry.lecturer().equals(c.lecturer()))
                    .map(Choice::name).findFirst().orElse("Ngoài danh sách hiện hành");
        }
    }

    @Transactional(readOnly=true)
    public Page page(long classroom) {
        access.check(classroom,false,false);
        var entries=store.list(classroom,false);
        Map<Long,Integer> grades=new HashMap<>();
        for (var e:entries) if (e.status().equals("GRADING") && grading.isPresent())
            grades.put(e.project(),grading.get().getGradingAssignmentContext(e.project()).version());
        return new Page(entries,choices(classroom,entries),grades);
    }

    private List<Choice> choices(long classroom,List<Entry> entries) {
        var query=access.lecturers().orElseThrow();
        return query.getClassLecturers(classroom).stream().map(l -> {
            var eligibility=query.getLecturerEligibility(classroom,l.lecturerId());
            long load=entries.stream().filter(e -> l.lecturerId().equals(e.lecturer())).count();
            return new Choice(l.lecturerId(),l.fullName(),load,l.isActive() && eligibility.isActive()
                    && eligibility.enabled(),Math.min(10,eligibility.maxSupervisedGroups()));
        }).toList();
    }

    public record Result(String error,String notice,boolean capacityExceeded) {
        Result(String error,String notice) { this(error,notice,false); }
    }

    @Transactional
    public Result assign(long classroom,boolean replace,Map<String,String> form) {
        var staff=access.check(classroom,false,true);
        checkVersion(staff.course().status()==ClassStatus.ACTIVE);
        var entries=store.list(classroom,true);
        long project=id(form.get("project"));
        var e=entries.stream().filter(x -> x.project()==project).findFirst()
                .orElseThrow(() -> new ContractException(ErrorCode.ACCESS_DENIED));
        checkVersion(Integer.toString(e.version()).equals(form.get("version")));
        if (replace) {
            if (e.assignment()==null || e.assignment()!=id(form.get("previous")))
                throw new ContractException(ErrorCode.VERSION_CONFLICT);
            if (!Set.of("IN_PROGRESS","FINAL_SUBMITTED","GRADING").contains(e.status()))
                throw new ContractException(ErrorCode.INVALID_STATE);
        } else {
            checkVersion(e.assignment()==null && e.status().equals("APPROVED"));
        }
        String reason=form.getOrDefault("reason","").strip();
        if ((replace && reason.isBlank()) || reason.codePointCount(0,reason.length())>2000)
            return new Result("Khi thay giảng viên cần ghi lý do, tối đa 2.000 ký tự.",null);
        var candidates=choices(classroom,entries).stream()
                .filter(c -> !Objects.equals(e.lecturer(),c.lecturer())).toList();
        var requested=form.getOrDefault("lecturer","");
        Choice selected=null;
        if (!requested.isBlank()) {
            long key=id(requested);
            selected=candidates.stream().filter(c -> c.lecturer()==key).findFirst()
                    .orElseThrow(() -> new ContractException(ErrorCode.ACCESS_DENIED));
            if (!selected.eligible()) throw new ContractException(ErrorCode.INVALID_STATE);
        }
        var now=Timestamp.from(time.now());
        if (candidates.stream().noneMatch(Choice::available)) {
            store.exception(classroom,project,staff.id(),"SUPERVISOR_CAPACITY","Không có GVHD đủ điều kiện",now);
            access.record("ASSIGNMENT_BLOCKED","projects",project,e.status(),e.status(),reason);
            return new Result(null,"Chưa có giảng viên đủ điều kiện. Đã ghi nhận nhu cầu điều phối.",
                    selected!=null);
        }
        if (selected==null) return new Result("Hãy chọn giảng viên hướng dẫn.",null);
        if (!selected.available()) throw new ContractException(ErrorCode.CAPACITY_EXCEEDED);
        long lecturer=selected.lecturer();
        boolean special=e.status().equals("GRADING");
        if (special && (!"yes".equals(form.get("confirmed")) || grading.isEmpty() || transfer.isEmpty()))
            return new Result("Cần xác nhận giảng viên hướng dẫn không thể tiếp tục và kiểm tra bảng điểm nháp.",null);
        if (!replace && milestones.isEmpty()) return new Result("Chưa thể kiểm tra lịch nộp. Chưa ghi phân công.",null);
        Integer sheetVersion=null;
        if (special) {
            var context=grading.orElseThrow().getGradingAssignmentContext(project);
            checkVersion(context.assignmentId().equals(e.assignment()) && context.version().toString().equals(form.get("sheet")));
            if (context.status()!=vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus.DRAFT)
                throw new ContractException(ErrorCode.INVALID_STATE);
            sheetVersion=context.version();
        }
        long next=store.assign(e,lecturer,staff.id(),reason,now);
        if (special) {
            transfer.orElseThrow().transferGradingResponsibility(project,e.assignment(),next,sheetVersion,reason);
        }
        boolean waitedForCapacity=store.resolved(project,staff.id(),now);
        String warning=null;
        if (!replace) {
            var opportunity=milestones.orElseThrow().getSubmissionOpportunity(project,next);
            // AT06.10 requires explicit coordinator evidence even if the window is still open.
            if (waitedForCapacity || opportunity.unresolved() || opportunity.schedules().isEmpty() || opportunity.evidence().isEmpty() ||
                    opportunity.schedules().stream().anyMatch(s -> s.projectId()!=project) ||
                    opportunity.schedules().stream().anyMatch(s -> opportunity.accessFrom().isAfter(s.dueAt()))) {
                warning="Đã phân công. Cần đối chiếu cơ hội nộp đúng hạn.";
                store.exception(classroom,project,staff.id(),"LATE_ASSIGNMENT_SUBMISSION",warning,now);
            }
            access.record("SUBMISSION_OPPORTUNITY","supervisor_assignments",next,null,
                    warning==null?"CHECKED":"UNRESOLVED",String.join(" · ",opportunity.evidence()));
        }
        access.record("SUPERVISOR_ASSIGN","supervisor_assignments",next,null,"ACTIVE",reason);
        if (replace) access.record("SUPERVISOR_END","supervisor_assignments",e.assignment(),"ACTIVE","ENDED",reason);
        return new Result(null,warning);
    }
}
