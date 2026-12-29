package vn.edu.ptit.courseproject.academic.semester.example.application;

import java.time.LocalDate;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import vn.edu.ptit.courseproject.academic.semester.example.domain.SemesterExampleEntity;
import vn.edu.ptit.courseproject.academic.semester.example.infrastructure.SemesterExampleRepository;
import vn.edu.ptit.courseproject.academic.contracts.command.AuditLogWriter;
import vn.edu.ptit.courseproject.academic.contracts.dto.AuditEvent;
import vn.edu.ptit.courseproject.shared.exception.*;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

public class SemesterExampleService {
    private static final JsonMapper JSON=JsonMapper.builder().build();
    private final SemesterExampleRepository semesters;
    private final JdbcTemplate db;
    private final CurrentUser user;
    private final ServerTime time;
    private final AuditLogWriter audit;

    public SemesterExampleService(SemesterExampleRepository semesters, JdbcTemplate db, CurrentUser user,
                                  ServerTime time, AuditLogWriter audit) {
        this.semesters=semesters;
        this.db=db;
        this.user=user;
        this.time=time;
        this.audit=audit;
    }

    public record SemesterView(Long id, String code, String name, LocalDate startsOn, LocalDate endsOn) {}

    public static final class InvalidFields extends RuntimeException {
        private final Map<String,String> errors;

        public InvalidFields(Map<String,String> errors) {
            this.errors=Collections.unmodifiableMap(new LinkedHashMap<>(errors));
        }

        public Map<String,String> errors() { return errors; }
    }

    public String requireOffice() { return requireOffice(false); }

    private String requireOffice(boolean lock) {
        var name=db.queryForList("""
                select u.full_name from users u join accounts a on a.user_id=u.id
                where u.id=? and u.user_type='ADMIN' and a.enabled and not a.must_change_password
                """+(lock ? " for share of u,a" : ""),String.class,user.requireUserId());
        if (name.isEmpty()) throw new ContractException(ErrorCode.ACCESS_DENIED);
        return name.get(0);
    }

    @Transactional(readOnly=true)
    public List<SemesterView> list() {
        requireOffice();
        return semesters.findAllByOrderByCode().stream().map(SemesterExampleService::view).toList();
    }

    @Transactional(readOnly=true)
    public SemesterView get(Long id) {
        requireOffice();
        return view(semesters.findById(id).orElseThrow(SemesterExampleService::missing));
    }

    @Transactional
    public SemesterView create(SemesterInput input) {
        requireOffice(true);
        validate(input,null);
        var semester=semesters.saveAndFlush(new SemesterExampleEntity(input,time.now()));
        var created=view(semester);
        record("CREATE",null,created);
        return created;
    }

    @Transactional
    public SemesterView update(Long id,SemesterInput input) {
        requireOffice(true);
        var semester=semesters.lock(id).orElseThrow(SemesterExampleService::missing);
        validate(input,id);
        var before=view(semester);
        semester.revise(input,time.now());
        semesters.flush();
        var after=view(semester);
        record("UPDATE",before,after);
        return after;
    }

    private void record(String action,SemesterView before,SemesterView after) {
        var details=JSON.createObjectNode();
        if (before!=null) details.set("before",JSON.valueToTree(before));
        details.set("after",JSON.valueToTree(after));
        audit.record(new AuditEvent(action,"SEMESTER",after.id(),null,null,null,details.toString()));
    }

    private void validate(SemesterInput input,Long existingId) {
        Map<String,String> errors=new LinkedHashMap<>();
        checkText(errors,"code",input.code(),30);
        checkText(errors,"name",input.name(),100);
        if (input.startsOn()==null) errors.put("startsOn","Nhập ngày bắt đầu.");
        if (input.endsOn()==null) errors.put("endsOn","Nhập ngày kết thúc.");
        if (input.startsOn()!=null && input.endsOn()!=null && !input.startsOn().isBefore(input.endsOn()))
            errors.put("endsOn","Ngày kết thúc phải sau ngày bắt đầu.");
        if (!errors.containsKey("code") && semesters.findByCode(input.code()).filter(s->!s.id().equals(existingId)).isPresent())
            errors.put("code","Mã học kỳ đã tồn tại.");
        if (!errors.isEmpty()) throw new InvalidFields(errors);
    }

    private static void checkText(Map<String,String> errors,String field,String value,int limit) {
        if (value==null || value.isBlank()) errors.put(field,"Trường này bắt buộc.");
        else if (value.codePointCount(0,value.length())>limit)
            errors.put(field,"Không vượt quá "+limit+" ký tự.");
    }

    private static SemesterView view(SemesterExampleEntity semester) {
        return new SemesterView(semester.id(),semester.code(),semester.name(),semester.startsOn(),semester.endsOn());
    }

    private static ContractException missing() {
        return new ContractException(ErrorCode.RESOURCE_NOT_FOUND);
    }
}
