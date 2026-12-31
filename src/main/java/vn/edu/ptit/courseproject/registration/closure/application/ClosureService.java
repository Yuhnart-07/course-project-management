package vn.edu.ptit.courseproject.registration.closure.application;

import java.sql.Timestamp;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.assessment.contracts.query.SubmissionQuery;
import vn.edu.ptit.courseproject.registration.closure.infrastructure.ClosureStore;
import vn.edu.ptit.courseproject.registration.enrollment.infrastructure.RosterStore;
import vn.edu.ptit.courseproject.registration.group.infrastructure.GroupStore;
import vn.edu.ptit.courseproject.registration.review.application.StaffAccess;
import vn.edu.ptit.courseproject.shared.time.ServerTime;
import vn.edu.ptit.courseproject.shared.exception.*;
import static vn.edu.ptit.courseproject.registration.review.application.StaffAccess.*;

@Service
public class ClosureService {
    private final StaffAccess access;
    private final ClosureStore store;
    private final GroupStore groups;
    private final RosterStore roster;
    private final Optional<SubmissionQuery> submissions;
    private final ServerTime time;
    public ClosureService(StaffAccess access,ClosureStore store,GroupStore groups,RosterStore roster,
            Optional<SubmissionQuery> submissions,ServerTime time) {
        this.access=access;
        this.store=store;
        this.groups=groups;
        this.roster=roster;
        this.submissions=submissions;
        this.time=time;
    }

    @Transactional
    public String confirm(long classroom,boolean student,Map<String,String> data) {
        var staff=access.check(classroom,false,true);
        var policy=access.classes().orElseThrow().getRegistrationPolicy(classroom);
        checkVersion(staff.course().status()==ClassStatus.ACTIVE && policy.actualOpenAt()!=null);
        groups.lockRoster(classroom);
        String reason=data.getOrDefault("reason","").strip();
        if (reason.isEmpty() || reason.codePointCount(0,reason.length())>2000 || !"yes".equals(data.get("confirmed")))
            return "Cần xác nhận căn cứ và nhập lý do từ 1 đến 2.000 ký tự.";
        if (student) {
            long user=id(data.get("student"));
            var row=roster.roster(classroom).stream().filter(r -> r.student()==user && !r.absent() && r.groupId()==null)
                    .findFirst().orElseThrow(() -> new ContractException(ErrorCode.ACCESS_DENIED));
            checkVersion(row.stamp().equals(data.get("stamp")));
            var now=Timestamp.from(time.now());
            if (policy.resubmissionDueAt()==null || !now.toInstant().isAfter(policy.resubmissionDueAt())
                    || store.blocked(classroom,user,now)) return "Còn hạn đăng ký hoặc ngoại lệ cần xử lý.";
            store.absent(classroom,user,staff.id(),reason,now);
            access.record("NON_PARTICIPATION","class_students",user,null,"ABSENT",reason);
            return null;
        }
        long project=id(data.get("project"));
        var c=store.cases(classroom,true).stream().filter(x -> x.project()==project).findFirst()
                .orElseThrow(() -> new ContractException(ErrorCode.ACCESS_DENIED));
        checkVersion(Integer.toString(c.version()).equals(data.get("version")));
        var now=time.now();
        boolean valid=switch(c.status()) {
            case "DRAFT" -> c.revision()==null && policy.registrationDueAt()!=null && now.isAfter(policy.registrationDueAt());
            case "REVISION_REQUIRED","REJECTED" -> c.enough() && c.due()!=null && now.isAfter(c.due().toInstant());
            case "SUBMITTED" -> "yes".equals(data.get("sameRequirement"))
                    && "yes".equals(data.get("opportunityConfirmed")) && c.enough() && c.requirement()!=null && c.due()!=null && now.isAfter(c.due().toInstant())
                    && policy.resubmissionDueAt()!=null && now.isAfter(policy.resubmissionDueAt())
                    && c.requirement().toString().equals(data.get("requirement"))
                    && c.revision().toString().equals(data.get("revision"));
            case "APPROVED" -> "stopped".equals(data.get("basis"));
            case "IN_PROGRESS" -> {
                if ("stopped".equals(data.get("basis"))) yield true;
                if (!"missing".equals(data.get("basis")) || submissions.isEmpty()) yield false;
                var evidence=submissions.get().getFinalSubmissionEvidence(project);
                yield evidence!=null && evidence.finalSubmissionId()==null && !evidence.gradingLocked()
                        && evidence.effectiveClose()!=null && now.isAfter(evidence.effectiveClose())
                        && !evidence.opportunityEvidence().isEmpty();
            }
            default -> false;
        };
        if (c.blocked() || !valid) return "Chưa đủ căn cứ kết thúc hoặc còn ngoại lệ chưa giải quyết.";
        store.close(c,staff.id(),reason,Timestamp.from(now));
        groups.expire(c.groupId(),now);
        access.record("PROJECT_CLOSE","projects",project,c.status(),"NOT_COMPLETED",reason);
        return null;
    }
}
