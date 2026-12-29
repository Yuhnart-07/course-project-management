package vn.edu.ptit.courseproject.support.stubs.academic;

import vn.edu.ptit.courseproject.academic.contracts.dto.*;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.support.stubs.DevScenarioData;

public final class ClassQueryStub implements ClassQuery {
    private final DevScenarioData data;

    public ClassQueryStub(DevScenarioData data) { this.data=data; }

    @Override
    public ClassInfo getClassInfo(Long classId) {
        return data.classInfo(classId);
    }

    @Override
    public RegistrationPolicy getRegistrationPolicy(Long classId) {
        return data.policy(classId);
    }

    @Override
    public ClassPlan getClassPlan(Long classId) {
        throw DevScenarioData.unsupported("ClassQuery.getClassPlan");
    }

    @Override
    public ClassState getClassState(Long classId) {
        throw DevScenarioData.unsupported("ClassQuery.getClassState");
    }
}
