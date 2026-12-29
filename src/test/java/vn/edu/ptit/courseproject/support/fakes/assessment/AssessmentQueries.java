package vn.edu.ptit.courseproject.support.fakes.assessment;

import java.util.List;
import vn.edu.ptit.courseproject.assessment.contracts.dto.*;
import vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.support.fixtures.ConsumerFixtures;

import static vn.edu.ptit.courseproject.support.fixtures.ConsumerFixtures.*;

public final class AssessmentQueries {
    private AssessmentQueries() {}

    public static void install(ConsumerFixtures data) {
        data.install(MilestoneQuery.class,(method,id,call)->switch(method) {
            case "getClassMilestones" -> {
                String code=data.identify(id,"L01","L02");
                data.permit("admin01",code.equals("L01")?"gv01":"gv02");
                yield List.of(new Milestone(key(code+"/progress"),MilestoneType.PROGRESS,days(19),days(26),days(28)),
                        new Milestone(key(code+"/final"),MilestoneType.FINAL,days(32),days(40),days(42)));
            }
            case "getSubmissionOpportunity" -> {
                String code=data.identify(id,"L04/Nhóm 6","L04/sau đóng","L04/nhận trễ","L04/gia hạn");
                data.permit("gv04","admin01");
                if (!key(code+"/assignment").equals(call.getArgument(1))) throw error(ErrorCode.VERSION_CONFLICT);
                yield switch(code) {
                    case "L04/Nhóm 6" -> opportunity(id,-52,32,40,42,false);
                    case "L04/sau đóng" -> opportunity(id,0,-10,-3,-2,true);
                    case "L04/nhận trễ" -> opportunity(id,0,-10,-3,2,true);
                    case "L04/gia hạn" -> opportunity(id,0,-10,7,9,false);
                    default -> throw unsupported(method);
                };
            }
            default -> throw unsupported(method);
        });
    }

    private static Opportunity opportunity(Long id,int access,int opens,int due,int closes,boolean unresolved) {
        return new Opportunity(days(access),List.of(new EffectiveSchedule(id,key("L04/final"),MilestoneType.FINAL,
                days(opens),days(due),days(closes),false)),List.of("Căn cứ lịch nộp"),unresolved);
    }
}
