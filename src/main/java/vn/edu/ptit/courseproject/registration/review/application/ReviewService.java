package vn.edu.ptit.courseproject.registration.review.application;

import java.sql.Timestamp;
import vn.edu.ptit.courseproject.registration.review.domain.ResubmissionWindow;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.assessment.contracts.dto.ProposedPlan;
import vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery;
import vn.edu.ptit.courseproject.registration.review.infrastructure.ReviewStore;
import vn.edu.ptit.courseproject.shared.exception.*;
import vn.edu.ptit.courseproject.shared.time.ServerTime;
import static vn.edu.ptit.courseproject.registration.review.application.StaffAccess.*;

@Service
public class ReviewService {
    private final StaffAccess access;
    private final ReviewStore store;
    private final ServerTime time;
    private final Optional<MilestoneQuery> milestones;
    public ReviewService(StaffAccess access,ReviewStore store,ServerTime time,Optional<MilestoneQuery> milestones) {
        this.access=access;
        this.store=store;
        this.time=time;
        this.milestones=milestones;
    }

    @Transactional
    public String decide(long classroom,Map<String,String> form,boolean extend) {
        var staff = access.check(classroom,false,true);
        checkVersion(staff.course().status()==ClassStatus.ACTIVE);
        var e=store.lock(classroom,id(form.get("project")));
        checkVersion(e.revision()==id(form.get("revision")) && Integer.toString(e.version()).equals(form.get("version")));
        var academic=access.classes().orElseThrow();
        var policy=academic.getRegistrationPolicy(classroom);
        var now=time.now();
        if (policy.actualOpenAt()==null || policy.reviewDueAt()==null)
            throw new ContractException(ErrorCode.DEADLINE_VIOLATION);
        boolean lost=e.taken() || !e.active();
        if (extend && e.status().equals("REVISION_REQUIRED") && lost)
            throw new ContractException(ErrorCode.INVALID_STATE);
        String reason=form.getOrDefault("reason","").strip();
        String decision=extend ? "EXTEND" : form.getOrDefault("decision","");
        if (reason.codePointCount(0,reason.length())>2000 || (!decision.equals("APPROVED") && reason.isBlank()))
            return "Vui lòng nhập lý do từ 1 đến 2.000 ký tự.";
        if (extend || (!decision.equals("APPROVED") && !form.getOrDefault("until","").isBlank())) {
            if (extend) checkVersion(e.due()!=null && e.decision()!=null);
            Instant due;
            try {
                due=LocalDateTime.parse(extend && form.containsKey("extensionUntil") ? form.get("extensionUntil") : form.getOrDefault("until","")).atZone(ServerTime.DISPLAY_ZONE).toInstant();
            } catch (DateTimeException ex) {
                return "Hãy nhập hạn mới theo giờ Việt Nam.";
            }
            if (!due.isBefore(policy.reviewDueAt()))
                return "Hạn riêng phải trước hạn xét duyệt. Hãy liên hệ Phòng Giáo vụ để điều chỉnh kế hoạch.";
            var plan=academic.getClassPlan(classroom);
            if ((extend && !due.isAfter(e.due().toInstant())) || (!extend && due.isBefore(policy.registrationDueAt())) || due.isBefore(now.plus(policy.resendDuration()))
                    || (plan.planEndsAt()!=null && due.isAfter(plan.planEndsAt())))
                return "Hạn mới phải dài hơn hạn cũ, đủ thời gian sửa và còn thời gian xét duyệt.";
            var proposal=new ProposedPlan(plan.planStartsAt(),plan.planEndsAt(),policy.registrationOpensAt(),
                    policy.registrationDueAt(),due,policy.reviewDueAt(),List.of());
            if (milestones.isEmpty() || !milestones.get().checkScheduleConsistency(classroom,proposal).valid())
                return "Chưa xác nhận được lịch nộp phù hợp. Hạn cũ vẫn có hiệu lực.";
            var confirmed=time.now();
            if (due.isBefore(confirmed.plus(policy.resendDuration())) || confirmed.isAfter(policy.reviewDueAt()))
                return "Không còn đủ thời gian từ lúc thông báo. Hãy chọn hạn mới.";
            now=confirmed;
            if (!extend) {
                checkVersion((e.status().equals("SUBMITTED") || (e.status().equals("REVISION_REQUIRED") && lost))
                        && Set.of("REVISION_REQUIRED","REJECTED").contains(decision));
                checkVersion(decision.equals("REJECTED") || (e.active() && !e.taken()));
                long key=store.decide(e,staff.id(),decision,reason,Timestamp.from(now),Timestamp.from(due),policy.resendDuration());
                // A new decision has no earlier private deadline of its own.
                store.logExtension(e.project(),key,null,staff.id(),Timestamp.from(now),Timestamp.from(due),reason);
                access.record("REGISTRATION_REVIEW","projects",e.project(),e.status(),decision,reason);
                return null;
            }
            store.extend(e,staff.id(),Timestamp.from(now),Timestamp.from(due),reason);
            access.record("REGISTRATION_EXTEND","projects",e.project(),e.due().toInstant().toString(),due.toString(),reason);
            return null;
        }
        checkVersion(e.status().equals("SUBMITTED") || (e.status().equals("REVISION_REQUIRED")
                && lost && decision.equals("REJECTED")));
        checkVersion(Set.of("APPROVED","REJECTED","REVISION_REQUIRED").contains(decision));
        if ((e.taken() || !e.active()) && !decision.equals("REJECTED"))
            return "Đề tài không còn khả dụng. Hãy xem xét từ chối kèm lý do.";
        Timestamp deadline=null;
        if (!decision.equals("APPROVED")) {
            var window=new ResubmissionWindow(policy.registrationDueAt(),policy.resubmissionDueAt(),policy.resendDuration());
            var due=window.ordinary(now,now);
            if (due.isEmpty()) {
                store.blocked(classroom,e,staff.id(),reason,Timestamp.from(now));
                access.record("RESUBMISSION_BLOCKED","projects",e.project(),e.status(),e.status(),reason);
                return "Đã ghi ngoại lệ và giữ nguyên hồ sơ. Hãy bố trí hạn riêng hoặc điều chỉnh kế hoạch.";
            }
            deadline=Timestamp.from(due.orElseThrow());
        }
        store.decide(e,staff.id(),decision,reason,Timestamp.from(now),deadline,policy.resendDuration());
        if (decision.equals("APPROVED")) {
            for (var other:store.queue(classroom)) {
                if (other.topic()!=e.topic() || other.status().equals("REJECTED")) continue;
                store.blocked(classroom,other,staff.id(),"Đề tài đã hết chỗ, cần thông báo và bố trí hạn chọn lại.",Timestamp.from(now));
                access.record("TOPIC_CAPACITY_LOST","projects",other.project(),other.status(),other.status(),
                        "Đề tài đã được duyệt cho nhóm khác.");
            }
        }
        access.record("REGISTRATION_REVIEW","projects",e.project(),e.status(),decision,reason);
        return null;
    }
}
