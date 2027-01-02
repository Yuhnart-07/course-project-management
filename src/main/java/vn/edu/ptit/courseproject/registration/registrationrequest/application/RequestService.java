package vn.edu.ptit.courseproject.registration.registrationrequest.application;

import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.contracts.command.AuditLogWriter;
import vn.edu.ptit.courseproject.academic.contracts.dto.*;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.registration.group.application.GroupService;
import vn.edu.ptit.courseproject.registration.group.domain.GroupSizePolicy;
import vn.edu.ptit.courseproject.registration.group.infrastructure.GroupStore;
import vn.edu.ptit.courseproject.registration.registrationrequest.infrastructure.RequestStore;
import vn.edu.ptit.courseproject.registration.registrationrequest.infrastructure.RequestStore.*;
import vn.edu.ptit.courseproject.shared.exception.*;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

@Service
public class RequestService {
    private final RequestStore store;
    private final GroupStore groups;
    private final GroupService students;
    private final Optional<ClassQuery> classes;
    private final Optional<AuditLogWriter> audit;
    private final ServerTime time;

    public RequestService(RequestStore store, GroupStore groups, GroupService students,
            Optional<ClassQuery> classes, Optional<AuditLogWriter> audit, ServerTime time) {
        this.store = store;
        this.groups = groups;
        this.students = students;
        this.classes = classes;
        this.audit = audit;
        this.time = time;
    }

    public record Page(GroupService.View student, Request request, List<Topic> topics, boolean editable,boolean shortage) {}
    public record Result(String error, boolean warning) {
        static Result error(String text) { return new Result(text,false); }
    }

    public void requireStudent() {
        students.requireStudent();
    }

    @Transactional(readOnly = true)
    public Page page(long classroom) {
        return load(classroom,false);
    }

    private Page load(long classroom, boolean writing) {
        return load(classroom, students.view(classroom), writing);
    }

    @Transactional(readOnly = true)
    public String registrationAction(long classroom, GroupService.View student) {
        var page = load(classroom, student, false);
        var request = page.request();
        if (!page.editable()) return "SUBMITTED".equals(request.status()) ? "Xem hồ sơ đã gửi" : "Xem hồ sơ";
        if (!"DRAFT".equals(request.status())) return "Sửa và gửi lại";
        return request.topicId() != null || (request.title() != null && !request.title().isBlank())
                ? "Tiếp tục chỉnh sửa" : "Đăng ký đề tài";
    }

    private Page load(long classroom, GroupService.View student, boolean writing) {
        if (!student.leader()) throw new ContractException(ErrorCode.ACCESS_DENIED);
        var r = store.request(student.team().id(),writing);
        var topics = store.topics(classroom,writing);
        boolean editable = switch (r.status()) {
            case "DRAFT" -> student.open();
            case "REVISION_REQUIRED","REJECTED" -> r.deadline()!=null
                    && !time.now().isAfter(r.deadline().toInstant())
                    && classes.orElseThrow().getClassInfo(classroom).status()==ClassStatus.ACTIVE;
            default -> false;
        };
        long available=topics.stream().filter(t -> !t.taken()).count();
        int unassigned=store.remaining(classroom);
        long minimum=store.waiting(classroom)+(unassigned+(long)student.max()-1)/student.max();
        return new Page(student,r,topics,editable,available<minimum);
    }

    private static String text(Map<String,String> fields, String key) {
        return fields.getOrDefault(key,"").strip();
    }

    @Transactional
    public Result save(long classroom, boolean submit, Map<String,String> fields) {
        if (!students.view(classroom).leader() || audit.isEmpty()) throw new ContractException(ErrorCode.ACCESS_DENIED);
        var state = classes.orElseThrow().getClassState(classroom);
        if (state.status()!=ClassStatus.ACTIVE || state.actualOpenAt()==null)
            throw new ContractException(ErrorCode.INVALID_STATE);
        groups.lockRoster(classroom);
        var page = load(classroom,true);
        var r = page.request();
        var student = page.student();
        long group = student.team().id();
        if (!Long.toString(r.id()).equals(fields.get("project")) || !Integer.toString(r.version()).equals(fields.get("version")))
            throw new ContractException(ErrorCode.VERSION_CONFLICT);
        if (!Set.of("DRAFT","REJECTED","REVISION_REQUIRED").contains(r.status()))
            throw new ContractException(ErrorCode.INVALID_STATE);
        if (!page.editable()) throw new ContractException(ErrorCode.DEADLINE_VIOLATION);
        String selected = text(fields,"topic");
        String title = text(fields,"title");
        String description = text(fields,"description");
        String objectives = text(fields,"objectives");
        String scope = text(fields,"scope");
        Long topic = null;
        if (selected.equals("unavailable")) return Result.error("Hãy chọn lại đề tài trước khi lưu hoặc gửi.");
        if (!selected.isEmpty()) {
            Topic choice = page.topics().stream().filter(t -> Long.toString(t.id()).equals(selected))
                    .findFirst().orElseThrow(() -> new ContractException(ErrorCode.ACCESS_DENIED));
            if (choice.taken()) return Result.error("Đề tài đã hết chỗ. Hãy chọn đề tài khác.");
            topic = choice.id();
            title = choice.title();
            description = choice.description();
        }
        if (submit && (title.isBlank() || description.isBlank() || objectives.isBlank() || scope.isBlank()))
            return Result.error("Cần đủ tên, mô tả, mục tiêu và phạm vi trước khi gửi.");
        if (title.codePointCount(0,title.length())>200 || List.of(description,objectives,scope).stream()
                .anyMatch(t -> t.codePointCount(0,t.length())>5000))
            return Result.error("Tên tối đa 200 ký tự. Mỗi nội dung khác tối đa 5.000 ký tự.");
        if (r.status().equals("REJECTED") && Objects.equals(topic,r.lastTopic()))
            return Result.error("Hãy chọn hoặc đề xuất đề tài khác sau khi bị từ chối.");
        var previous = page.topics().stream().filter(t -> Objects.equals(t.id(),r.lastTopic())).findFirst();
        if (r.status().equals("REVISION_REQUIRED") && previous.isPresent() && !previous.get().taken()
                && !Objects.equals(topic,r.lastTopic())) return Result.error("Hãy chỉnh sửa đúng đề tài được yêu cầu.");
        if (r.status().equals("REVISION_REQUIRED") && "PROPOSED".equals(r.lastSource())) {
            if (topic != null) return Result.error("Giữ nguyên đề tài tự đề xuất khi sửa hồ sơ.");
            topic = r.lastTopic();
        }
        if (r.status().equals("REVISION_REQUIRED") && "CATALOG".equals(r.lastSource())
                && (previous.isEmpty() || previous.get().taken()))
            return Result.error("Đề tài không còn khả dụng. Cần quyết định mới của giảng viên trước khi đổi đề tài.");
        boolean warning = false;
        if (submit && r.status().equals("DRAFT")) {
            var check = new GroupSizePolicy(student.min(),student.max())
                    .checkFirstSubmission(store.remaining(classroom),student.members().size());
            if (check == GroupSizePolicy.SizeCheck.OUTSIDE_LIMITS)
                return Result.error("Sĩ số nhóm chưa phù hợp với cấu hình của lớp.");
            warning = check == GroupSizePolicy.SizeCheck.WITHIN_LIMITS_WITH_REMAINDER_WARNING;
        }
        var now = time.now();
        var currentPolicy=classes.orElseThrow().getRegistrationPolicy(classroom);
        var due=r.status().equals("DRAFT") ? currentPolicy.registrationDueAt() : r.deadline().toInstant();
        if (due==null || now.isAfter(due)) throw new ContractException(ErrorCode.DEADLINE_VIOLATION);
        if (submit && topic == null) topic = store.propose(classroom,group,title,description,now);
        store.save(r,topic,title,description,objectives,scope,submit,group,student.actor(),now);
        if (submit && r.status().equals("DRAFT")) groups.expire(group,now);
        audit.orElseThrow().record(new AuditEvent(submit ? "REGISTRATION_SUBMIT" : "REGISTRATION_DRAFT",
                "projects",r.id(),r.status(),submit ? "SUBMITTED" : r.status(),null,null));
        return new Result(null,warning);
    }
}
