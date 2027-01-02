package vn.edu.ptit.courseproject.registration.enrollment.application;

import java.util.*;
import java.sql.Timestamp;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.contracts.dto.*;
import vn.edu.ptit.courseproject.registration.enrollment.infrastructure.RosterStore;
import vn.edu.ptit.courseproject.registration.enrollment.infrastructure.RosterStore.Row;
import vn.edu.ptit.courseproject.registration.group.infrastructure.GroupStore;
import vn.edu.ptit.courseproject.registration.group.domain.GroupSizePolicy;
import vn.edu.ptit.courseproject.registration.review.application.StaffAccess;
import vn.edu.ptit.courseproject.shared.time.ServerTime;
import vn.edu.ptit.courseproject.shared.exception.*;
import static vn.edu.ptit.courseproject.registration.review.application.StaffAccess.*;

@Service
public class RosterService {
    private final StaffAccess access;
    private final RosterStore store;
    private final GroupStore groups;
    private final ServerTime time;
    public RosterService(StaffAccess access,RosterStore store,GroupStore groups,ServerTime time) {
        this.access=access;
        this.store=store;
        this.groups=groups;
        this.time=time;
    }

    public record Page(List<Row> rows,Map<Long,String> names,String stamp,Set<Long> eligible) {
        public boolean canReplace(Row leader) {
            return rows.stream().anyMatch(r -> Objects.equals(r.groupId(),leader.groupId())
                    && r.student()!=leader.student() && eligible.contains(r.student()));
        }
    }
    private static String stamp(List<Row> rows) {
        return rows.stream().map(r -> r.student()+":"+r.stamp()+":"+r.groupId()+":"+r.leader()+":"+r.locked())
                .collect(Collectors.joining("|"));
    }

    @Transactional(readOnly=true)
    public Page page(long classroom) {
        access.check(classroom,true,false);
        var rows=store.roster(classroom);
        var ids=rows.stream().map(Row::student).collect(Collectors.toSet());
        var users=ids.isEmpty()? List.<AccountSummary>of() : access.accounts().orElseThrow().getAccounts(ids);
        var eligible=users.stream().filter(u -> u.enabled() && u.userType()==UserType.STUDENT)
                .map(AccountSummary::userId).collect(Collectors.toSet());
        Map<Long,String> names=users.stream().collect(Collectors.toMap(AccountSummary::userId,AccountSummary::fullName));
        if (!ids.isEmpty()) {
            var codes = access.accounts().orElseThrow().getStudentCodes(ids);
            names.replaceAll((id, name) -> codes.containsKey(id) ? name + " · Mã sinh viên " + codes.get(id) : name);
        }
        return new Page(rows,names,stamp(rows),eligible);
    }

    @Transactional
    public String update(long classroom,boolean replace,Map<String,String> form,List<Long> removals) {
        var staff=access.check(classroom,true,true);
        groups.lockRoster(classroom);
        var rows=store.roster(classroom);
        checkVersion(stamp(rows).equals(form.get("stamp")));
        var now=time.now();
        var at=Timestamp.from(now);
        String reason=form.getOrDefault("reason","").strip();
        boolean mandatory="yes".equals(form.get("mandatory"));
        if ((mandatory || replace) && (reason.isBlank() || reason.codePointCount(0,reason.length())>2000))
            return "Cần căn cứ và lý do từ 1 đến 2.000 ký tự.";
        if (replace) {
            long previous=id(form.get("leader"));
            long next=id(form.get("next"));
            var row=rows.stream().filter(r -> r.student()==previous && r.locked() && Objects.equals(r.leader(),previous))
                    .findFirst().orElseThrow(() -> new ContractException(ErrorCode.INVALID_STATE));
            checkVersion(Set.of("SUBMITTED","REVISION_REQUIRED","REJECTED","APPROVED","IN_PROGRESS","FINAL_SUBMITTED")
                    .contains(row.status()) && next!=previous && groups.members(row.groupId()).contains(next));
            checkVersion(rows.stream().anyMatch(r -> r.student()==next && Objects.equals(r.groupId(),row.groupId())));
            var replacement=access.accounts().orElseThrow().getAccount(next);
            if (!replacement.enabled() || replacement.userId()!=next || replacement.userType()!=UserType.STUDENT)
                throw new ContractException(ErrorCode.INVALID_STATE);
            groups.transfer(row.groupId(),next,now);
            access.record("LEADER_REPLACED","student_groups",row.groupId(),""+previous,""+next,reason);
            return null;
        }
        var remove=new HashSet<>(removals);
        var add=new LinkedHashSet<Long>();
        var codes=new LinkedHashSet<String>();
        for (String token:form.getOrDefault("add","").split("[,\\s]+")) {
            if (!token.isBlank() && !codes.add(token.toUpperCase(java.util.Locale.ROOT)))
                return "Danh sách có mã sinh viên trùng.";
        }
        if (!codes.isEmpty()) {
            var resolved=access.accounts().orElseThrow().resolveStudentCodes(codes);
            if (!resolved.keySet().equals(codes) || new HashSet<>(resolved.values()).size()!=codes.size())
                return "Có mã sinh viên không hợp lệ hoặc tài khoản đã khóa.";
            for (String code:codes) add.add(resolved.get(code));
        }
        if (remove.isEmpty() && add.isEmpty()) return "Chưa chọn thay đổi nào.";
        if (!rows.stream().map(Row::student).toList().containsAll(remove)) throw new ContractException(ErrorCode.ACCESS_DENIED);
        if (rows.stream().anyMatch(r -> add.contains(r.student()))) return "Sinh viên đã có trong lớp.";
        for (long student:add) {
            var user=access.accounts().orElseThrow().getAccount(student);
            if (user.userId()!=student || !user.enabled() || user.userType()!=UserType.STUDENT)
                return "Chỉ thêm được tài khoản sinh viên đang hoạt động.";
        }
        var policy=access.classes().orElseThrow().getRegistrationPolicy(classroom);
        int remaining=add.size();
        Map<Long,Long> transfers=new LinkedHashMap<>();
        for (var row:rows) {
            if (!remove.contains(row.student())) {
                if (!row.locked() && !row.absent() && !"NOT_COMPLETED".equals(row.status())) remaining++;
                continue;
            }
            if (row.locked() || row.absent() || (row.status()!=null && !row.status().equals("DRAFT")))
                return "Không thể đưa thành viên đã khóa hoặc đã đối chiếu ra khỏi lớp.";
            if (Objects.equals(row.leader(),row.student())) {
                if (!mandatory) return "Trưởng nhóm cần chuyển quyền hoặc giải tán trước khi ra khỏi lớp.";
                var staying=new HashSet<>(groups.members(row.groupId()));
                staying.removeAll(remove);
                String selection=form.getOrDefault("next"+row.groupId(),"");
                if (staying.isEmpty()) transfers.put(row.groupId(),null);
                else if (selection.isBlank() || !staying.contains(id(selection)))
                    return "Chọn một thành viên ở lại để thay Trưởng nhóm.";
                else {
                    long next=id(selection);
                    // The account may have changed since the roster form listed eligible replacements.
                    var replacement=access.accounts().orElseThrow().getAccount(next);
                    if (replacement.userId()!=next || !replacement.enabled() || replacement.userType()!=UserType.STUDENT)
                        return "Người thay Trưởng nhóm phải là sinh viên có tài khoản đang hoạt động.";
                    transfers.put(row.groupId(),next);
                }
            }
        }
        boolean feasible=new GroupSizePolicy(policy.minMembers(),policy.maxMembers()).canPartition(remaining);
        if (!feasible && !mandatory) return "Danh sách dự kiến không thể chia nhóm theo cấu hình lớp.";
        for (var item:transfers.entrySet()) {
            long group=item.getKey();
            if (item.getValue()==null) groups.dissolve(group,now);
            else groups.transfer(group,item.getValue(),now);
            long old=rows.stream().filter(r -> Objects.equals(r.groupId(),group)).findFirst().orElseThrow().leader();
            access.record("ROSTER_LEADER_CHANGE","student_groups",group,""+old,
                    item.getValue()==null?"DISSOLVED":item.getValue().toString(),reason);
        }
        for (var row:rows) if (remove.contains(row.student())) {
            if (row.groupId()!=null) groups.leave(row.groupId(),row.student(),now);
            store.exclude(classroom,row.student(),at);
        }
        for (long student:add) store.include(classroom,student,at);
        if (!feasible) store.exception(classroom,staff.id(),reason,at);
        else store.resolveRoster(classroom,staff.id(),at);
        access.audit().orElseThrow().record(new AuditEvent("ROSTER_CHANGE","class_students",classroom,null,null,
                mandatory ? reason : null,"{\"added\":"+add+",\"removed\":"+remove+"}"));
        return null;
    }
}
