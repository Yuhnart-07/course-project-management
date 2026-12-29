package vn.edu.ptit.courseproject.support.fakes.academic;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import vn.edu.ptit.courseproject.academic.contracts.dto.*;
import vn.edu.ptit.courseproject.academic.contracts.query.*;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.support.fixtures.ConsumerFixtures;

import static vn.edu.ptit.courseproject.support.fixtures.ConsumerFixtures.*;

public final class AcademicQueries {
    private AcademicQueries() {}

    public static void install(ConsumerFixtures data) {
        data.install(ClassQuery.class,(method,id,call)->{
            String code=data.identify(id,"L01","L02","L02/đủ định mức","L03","L04","L05","L06").split("/")[0];
            if (code.equals("L03")) data.permit("admin01","gv03","sv43");
            else if (code.equals("L04")) data.permit("admin01","gv04","gv07");
            else data.permit("admin01");
            return switch(method) {
                case "getClassInfo" -> new ClassInfo(id,code,key("course"),key("semester"),
                        code.equals("L01")?ClassStatus.PREPARING:code.equals("L06")?ClassStatus.CLOSED:ClassStatus.ACTIVE);
                case "getRegistrationPolicy" -> new RegistrationPolicy(id,2,3,days(-60),
                        days(code.equals("L02")?-1:4),days(10),days(14),
                        List.of("L01","L02").contains(code)?null:days(-60),Duration.ofHours(48));
                default -> throw unsupported(method);
            };
        });
        data.install(LecturerQuery.class,(method,id,call)->{
            if (!method.equals("getLecturerEligibility")) throw unsupported(method);
            data.identify(id,"L04");
            data.permit("gv04","admin01");
            Long candidate=call.getArgument(1);
            return new Eligibility(candidate.equals(key("gv07")) || candidate.equals(key("gv04")),true,10);
        });
        data.install(RubricQuery.class,(method,id,call)->{
            if (!method.equals("getLockedRubric")) throw unsupported(method);
            var code=data.identify(id,"L02","L03","L05");
            if (code.equals("L03")) data.permit("gv03","admin01");
            else if(code.equals("L02")) {
                data.permit("admin01");
                throw error(ErrorCode.INVALID_STATE);
            } else data.permit("gv07","gv08","admin01","sv77");
            return new Rubric(id,List.of(criterion(CriterionCode.PROGRESS,"Tiến độ",30),
                    criterion(CriterionCode.PRODUCT,"Sản phẩm",40),criterion(CriterionCode.REPORT,"Báo cáo",30)),days(-60));
        });
    }

    private static Criterion criterion(CriterionCode code,String name,int weight) {
        return new Criterion(key("L05/"+code),code,name,BigDecimal.valueOf(weight));
    }
}
