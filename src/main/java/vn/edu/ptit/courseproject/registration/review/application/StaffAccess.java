package vn.edu.ptit.courseproject.registration.review.application;

import java.util.Optional;
import org.springframework.stereotype.Component;
import vn.edu.ptit.courseproject.academic.contracts.command.AuditLogWriter;
import vn.edu.ptit.courseproject.academic.contracts.dto.*;
import vn.edu.ptit.courseproject.academic.contracts.query.*;
import vn.edu.ptit.courseproject.shared.exception.*;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;

@Component
public record StaffAccess(CurrentUser current, Optional<AccountQuery> accounts, Optional<ClassQuery> classes,
        Optional<LecturerQuery> lecturers, Optional<AuditLogWriter> audit) {

    private static ContractException denied() { return new ContractException(ErrorCode.ACCESS_DENIED); }

    public record Staff(long id, String name, ClassInfo course) {}

    public void requireRole(boolean office) {
        long actor = current.requireUserId();
        var user = accounts.orElseThrow(StaffAccess::denied).getAccount(actor);
        if (!user.enabled() || user.userId() != actor || user.userType() != (office ? UserType.ADMIN : UserType.LECTURER))
            throw denied();
    }

    public Staff check(long classroom, boolean office, boolean write) {
        long actor = current.requireUserId();
        var user = accounts.orElseThrow(StaffAccess::denied).getAccount(actor);
        if (!user.enabled() || user.userId()!=actor || user.userType()!=(office ? UserType.ADMIN : UserType.LECTURER))
            throw denied();
        var academic = classes.orElseThrow(StaffAccess::denied);
        if (!office && !lecturers.orElseThrow(StaffAccess::denied).isCurrentCoordinator(classroom,actor))
            throw denied();
        if (write) {
            if (audit.isEmpty()) throw denied();
            if (academic.getClassState(classroom).status()==ClassStatus.CLOSED)
                throw new ContractException(ErrorCode.INVALID_STATE);
            if (!office && !lecturers.orElseThrow().isCurrentCoordinator(classroom,actor)) throw denied();
        }
        var info = academic.getClassInfo(classroom);
        if (info.classId()!=classroom) throw denied();
        return new Staff(actor,user.fullName(),info);
    }

    public void record(String action,String table,long id,String before,String after,String reason) {
        audit.orElseThrow(StaffAccess::denied).record(new AuditEvent(action,table,id,before,after,reason,null));
    }

    public static long id(String value) {
        try {
            long n = Long.parseLong(value);
            if (n>0) return n;
        } catch (NumberFormatException ignored) {
            // Invalid form identifiers produce the same response.
        }
        throw new ContractException(ErrorCode.VALIDATION_FAILED);
    }

    public static void checkVersion(boolean valid) {
        if (!valid) throw new ContractException(ErrorCode.VERSION_CONFLICT);
    }
}
