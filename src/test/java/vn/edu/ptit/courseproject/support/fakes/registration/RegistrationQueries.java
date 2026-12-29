package vn.edu.ptit.courseproject.support.fakes.registration;

import java.util.*;
import vn.edu.ptit.courseproject.registration.contracts.dto.*;
import vn.edu.ptit.courseproject.registration.contracts.query.*;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.support.fixtures.ConsumerFixtures;

import static vn.edu.ptit.courseproject.support.fixtures.ConsumerFixtures.*;

public final class RegistrationQueries {
    private RegistrationQueries() {}

    public static void install(ConsumerFixtures data) {
        data.install(EnrollmentQuery.class,(method,id,call)->{
            if (!method.equals("getEnrollmentSummary")) throw unsupported(method);
            long count=beforeOpening(data,id)?32:10;
            return new EnrollmentSummary(count,0,count,true,List.of());
        });
        data.install(BusinessExceptionQuery.class,(method,id,call)->{
            if (!method.equals("getOpenExceptions")) throw unsupported(method);
            if (!beforeOpening(data,id)) return List.of();
            return List.of(new ExceptionSummary(key("L02/chưa mở"),new Scope(id,null,null),
                    ExceptionType.REGISTRATION_NOT_OPENED,"Thiếu định mức hướng dẫn",days(-60)));
        });
        data.install(AssignmentQuery.class,(method,id,call)->{
            if (method.equals("getCapacitySummary")) return beforeOpening(data,id)
                    ?key("L02/đủ định mức").equals(id)?new CapacitySummary(11,16,20,0,List.of())
                            :new CapacitySummary(11,16,10,0,List.of("Thiếu định mức hướng dẫn"))
                    :new CapacitySummary(4,5,20,0,List.of());
            if (!method.equals("getCurrentAssignment")) throw unsupported(method);
            return assignment(project(data,id));
        });
        data.install(ProjectQuery.class,(method,id,call)->{
            if (!method.equals("getProject")) throw unsupported(method);
            String project=project(data,id);
            var advisor=assignment(project).orElse(null);
            var status=project.endsWith("chưa khóa")?ProjectStatus.DRAFT:project.endsWith("chưa phân công")
                    ?ProjectStatus.APPROVED:project.endsWith("Nhóm 1")?ProjectStatus.IN_PROGRESS:ProjectStatus.GRADING;
            return new ProjectContext(id,key("L05"),key(project+"/group"),
                    status==ProjectStatus.DRAFT?null:key(project+"/topic"),status,status==ProjectStatus.DRAFT?0:1,
                    advisor==null?null:advisor.assignmentId(),advisor==null?null:advisor.lecturerId());
        });
        data.install(GroupQuery.class,(method,id,call)->{
            if (!method.equals("getLockedMembers")) throw unsupported(method);
            String project=project(data,id);
            return switch(project) {
                case "L05/Nhóm 4" -> List.of(student(77),student(78));
                case "L05/Nhóm 5" -> List.of(student(79),student(80),student(81));
                case "L05/chưa khóa" -> throw error(ErrorCode.INVALID_STATE);
                default -> throw unsupported(method);
            };
        });
    }

    private static boolean beforeOpening(ConsumerFixtures data,Long id) {
        var label=data.identify(id,"L01","L02","L02/đủ định mức").split("/")[0];
        data.permit("admin01",label.equals("L02")?"gv02":"gv01");
        return label.equals("L02");
    }

    private static String project(ConsumerFixtures data,Long id) {
        var code=data.identify(id,"L05/Nhóm 1","L05/Nhóm 4","L05/Nhóm 5","L05/chưa khóa","L05/chưa phân công","L05/đổi GVHD");
        switch(code) {
            case "L05/Nhóm 1","L05/đổi GVHD" -> data.permit("admin01","gv07","gv08");
            case "L05/Nhóm 4" -> data.permit("admin01","gv07","sv77","sv78");
            default -> data.permit("admin01","gv07");
        }
        return code;
    }

    private static Optional<Assignment> assignment(String project) {
        return switch(project) {
            case "L05/Nhóm 1","L05/đổi GVHD" -> Optional.of(new Assignment(key(project+"/assignment"),key("gv08"),days(-32),null));
            case "L05/Nhóm 4","L05/Nhóm 5" -> Optional.of(new Assignment(key(project+"/assignment"),key("gv07"),days(-52),null));
            default -> Optional.empty();
        };
    }

    private static StudentSummary student(int number) {
        return new StudentSummary(key("sv%02d".formatted(number)),"SV%02d".formatted(number),"Sinh viên %02d".formatted(number),true);
    }
}
