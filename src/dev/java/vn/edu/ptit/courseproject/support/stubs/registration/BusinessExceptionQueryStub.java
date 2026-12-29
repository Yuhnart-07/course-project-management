package vn.edu.ptit.courseproject.support.stubs.registration;

import java.util.List;
import vn.edu.ptit.courseproject.registration.contracts.dto.*;
import vn.edu.ptit.courseproject.registration.contracts.query.BusinessExceptionQuery;
import vn.edu.ptit.courseproject.support.stubs.DevScenarioData;

public final class BusinessExceptionQueryStub implements BusinessExceptionQuery {
    private final DevScenarioData data;

    public BusinessExceptionQueryStub(DevScenarioData data) { this.data=data; }

    @Override
    public List<ExceptionSummary> getOpenExceptions(Long classId) {
        return data.exceptions(classId);
    }

    @Override
    public List<ExceptionSummary> getRelevantExceptions(Scope scope) {
        throw DevScenarioData.unsupported("BusinessExceptionQuery.getRelevantExceptions");
    }
}
