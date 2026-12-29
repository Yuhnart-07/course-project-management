package vn.edu.ptit.courseproject.support.stubs.academic;

import vn.edu.ptit.courseproject.academic.contracts.dto.*;
import vn.edu.ptit.courseproject.academic.contracts.query.RubricQuery;
import vn.edu.ptit.courseproject.support.stubs.DevScenarioData;

public final class RubricQueryStub implements RubricQuery {
    private final DevScenarioData data;

    public RubricQueryStub(DevScenarioData data) { this.data=data; }

    @Override
    public Rubric getRubric(Long classId) {
        throw DevScenarioData.unsupported("RubricQuery.getRubric");
    }

    @Override
    public Rubric getLockedRubric(Long classId) {
        return data.lockedRubric(classId);
    }
}
