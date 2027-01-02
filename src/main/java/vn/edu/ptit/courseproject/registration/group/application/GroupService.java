package vn.edu.ptit.courseproject.registration.group.application;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.HashSet;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.ptit.courseproject.academic.contracts.command.AuditLogWriter;
import vn.edu.ptit.courseproject.academic.contracts.dto.AccountSummary;
import vn.edu.ptit.courseproject.academic.contracts.dto.AuditEvent;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.contracts.query.AccountQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.registration.group.infrastructure.GroupStore;
import vn.edu.ptit.courseproject.registration.group.infrastructure.GroupStore.Invite;
import vn.edu.ptit.courseproject.registration.group.infrastructure.GroupStore.Team;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

@Service
public class GroupService {
    private final CurrentUser current;
    private final ServerTime time;
    private final GroupStore store;
    private final Optional<AccountQuery> accounts;
    private final Optional<ClassQuery> classes;
    private final Optional<AuditLogWriter> audit;

    public GroupService(CurrentUser current, ServerTime time, GroupStore store,
            Optional<AccountQuery> accounts, Optional<ClassQuery> classes, Optional<AuditLogWriter> audit) {
        this.current = current;
        this.time = time;
        this.store = store;
        this.accounts = accounts;
        this.classes = classes;
        this.audit = audit;
    }

    public record View(long actor, String user, String code, int min, int max, boolean open,
            Team team, boolean leader, List<Long> members, Map<Long,String> names, Map<Long,String> candidates, List<Invite> invitations) {}

    private static ContractException denied() {
        return new ContractException(ErrorCode.ACCESS_DENIED);
    }

    private static void require(boolean condition) {
        if (!condition) throw new ContractException(ErrorCode.VERSION_CONFLICT);
    }

    public void requireStudent() {
        long actor = current.requireUserId();
        var user = accounts.orElseThrow(GroupService::denied).getAccount(actor);
        if (user.userId() != actor || !user.enabled() || user.userType() != UserType.STUDENT) throw denied();
    }

    private AccountSummary authorize(long classroom) {
        long actor = current.requireUserId();
        var user = accounts.orElseThrow(GroupService::denied).getAccount(actor);
        if (user.userId() != actor || !user.enabled() || user.userType() != UserType.STUDENT
                || !store.enrolled(classroom, actor)) throw denied();
        return user;
    }

    @Transactional(readOnly = true)
    public View view(long classroom) {
        var user = authorize(classroom);
        var academic = classes.orElseThrow(GroupService::denied);
        var info = academic.getClassInfo(classroom);
        var policy = academic.getRegistrationPolicy(classroom);
        if (info.classId() != classroom || policy.classId() != classroom) throw denied();
        long actor = user.userId();
        Team team = store.team(classroom, actor).orElse(null);
        boolean leader = team != null && team.leaderId() == actor;
        List<Long> members = team == null ? List.of() : store.members(team.id());
        var now = time.now();
        boolean open = info.status() == ClassStatus.ACTIVE && policy.actualOpenAt() != null
                && !now.isBefore(policy.actualOpenAt()) && policy.registrationDueAt() != null
                && !now.isAfter(policy.registrationDueAt()) && (team == null || !team.locked());
        List<Invite> pending = open && (team == null || leader)
                ? store.pending(classroom, actor, leader ? team.id() : -1) : List.of();
        var ids = new HashSet<>(members);
        if (leader) pending.forEach(i -> ids.add(i.studentId()));
        var codes = ids.isEmpty() ? Map.<Long,String>of() : accounts.orElseThrow().getStudentCodes(ids);
        Map<Long,String> names = ids.isEmpty() ? Map.of() : accounts.orElseThrow().getAccounts(ids)
                .stream().filter(a -> ids.contains(a.userId()))
                .collect(Collectors.toMap(AccountSummary::userId, a -> studentLabel(a, codes)));
        Map<Long,String> candidates = new java.util.LinkedHashMap<>();
        if (leader && open && members.size() < policy.maxMembers()) {
            var available = new HashSet<>(store.candidates(classroom));
            pending.forEach(i -> available.remove(i.studentId()));
            var candidateCodes = available.isEmpty() ? Map.<Long,String>of() : accounts.orElseThrow().getStudentCodes(available);
            if (!available.isEmpty()) accounts.orElseThrow().getAccounts(available).stream()
                    .filter(a -> available.contains(a.userId()) && a.enabled() && a.userType() == UserType.STUDENT)
                    .sorted(java.util.Comparator.comparing(AccountSummary::fullName).thenComparing(AccountSummary::userId))
                    .forEach(a -> candidates.put(a.userId(), studentLabel(a, candidateCodes)));
        }
        return new View(actor, user.fullName(), info.code(), policy.minMembers(), policy.maxMembers(),
                open, team, leader, members, names, candidates, pending);
    }

    private static long id(String value) {
        try {
            long result = Long.parseLong(value);
            if (result > 0) return result;
        } catch (NumberFormatException ignored) {
            // Handle missing and malformed identifiers alike, after authorization.
        }
        throw new ContractException(ErrorCode.VALIDATION_FAILED);
    }

    @Transactional
    public String change(long classroom, String action, String group, String target, String name) {
        authorize(classroom);
        var writer = audit.orElseThrow(GroupService::denied);
        var state = classes.orElseThrow(GroupService::denied).getClassState(classroom);
        if (state.status() != ClassStatus.ACTIVE || state.actualOpenAt() == null)
            throw new ContractException(ErrorCode.INVALID_STATE);
        store.lockRoster(classroom);
        var v = view(classroom);
        if (v.team()!=null && v.team().locked()) throw new ContractException(ErrorCode.INVALID_STATE);
        if (!v.open()) throw new ContractException(ErrorCode.DEADLINE_VIOLATION);
        long actor = v.actor();
        var now = time.now();
        if (action.equals("create")) {
            require(v.team() == null);
            String label = name == null ? "" : name.strip();
            if (label.isBlank() || label.codePointCount(0, label.length()) > 100
                    || label.chars().anyMatch(Character::isISOControl))
                return "Nhập tên nhóm từ 1 đến 100 ký tự, không chứa ký tự điều khiển.";
            long created = store.create(classroom, actor, label, now);
            if (created == 0) return "Tên nhóm đã được sử dụng trong lớp. Hãy chọn tên khác.";
            writer.record(new AuditEvent("GROUP_CREATE", "student_groups", created, null, "DRAFT", null, null));
            return null;
        }
        if (action.equals("accept") || action.equals("decline")) {
            require(v.team() == null);
            long invitation = id(target);
            var invite = v.invitations().stream().filter(i -> i.id() == invitation && i.studentId() == actor)
                    .findFirst().orElseThrow(GroupService::denied);
            int size = store.members(invite.groupId()).size();
            require(size > 0 && (action.equals("decline") || size < v.max()));
            String status = action.equals("accept") ? "ACCEPTED" : "DECLINED";
            require(store.respond(invitation, status, now) == 1);
            if (action.equals("accept")) {
                store.join(classroom, invite.groupId(), actor, now);
                if (size + 1 == v.max()) store.expire(invite.groupId(), now);
            }
            writer.record(new AuditEvent("INVITATION_RESPONSE", "group_invitations", invitation,
                    "PENDING", status, null, null));
            return null;
        }

        if (v.team() == null || (!v.leader() && !action.equals("leave"))) throw denied();
        long team = v.team().id();
        require(team == id(group));
        long subject = actor;
        switch (action) {
            case "invite" -> {
                subject = id(target);
                if (!v.candidates().containsKey(subject) || !store.enrolled(classroom, subject) || !accounts.orElseThrow().isAccountEnabled(subject))
                    throw denied();
                require(v.members().size() < v.max() && store.team(classroom, subject).isEmpty());
                for (var invite : v.invitations()) require(invite.studentId() != subject);
                long invitation = store.invite(team, actor, subject, now);
                writer.record(new AuditEvent("INVITATION_SEND", "group_invitations", invitation,
                        null, "PENDING", null, null));
                return null;
            }
            case "cancel" -> {
                long invitation = id(target);
                require(v.invitations().stream().anyMatch(i -> i.id() == invitation && i.groupId() == team));
                require(store.respond(invitation, "CANCELLED", now) == 1);
                writer.record(new AuditEvent("INVITATION_CANCEL", "group_invitations", invitation,
                        "PENDING", "CANCELLED", null, null));
                return null;
            }
            case "remove", "transfer" -> {
                subject = id(target);
                require(subject != actor && v.members().contains(subject));
                if (action.equals("transfer")) store.transfer(team, subject, now);
                else store.leave(team, subject, now);
            }
            case "leave" -> {
                if (v.leader()) throw denied();
                store.leave(team, actor, now);
            }
            case "dissolve" -> store.dissolve(team, now);
            default -> throw denied();
        }
        writer.record(new AuditEvent("GROUP_" + action.toUpperCase(java.util.Locale.ROOT),
                "student_groups", team, "DRAFT", action.equals("dissolve") ? "DISSOLVED" : "DRAFT",
                null, "{\"studentId\":" + subject + ",\"previousLeaderId\":" + v.team().leaderId() + "}"));
        return null;
    }
    private static String studentLabel(AccountSummary student, Map<Long, String> codes) {
        String code = codes.get(student.userId());
        return code == null ? student.fullName() : student.fullName() + " · " + code;
    }
}
