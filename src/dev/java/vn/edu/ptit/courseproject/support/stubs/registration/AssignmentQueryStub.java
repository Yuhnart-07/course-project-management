package vn.edu.ptit.courseproject.support.stubs.registration;

import java.util.Optional;
import vn.edu.ptit.courseproject.registration.contracts.dto.*;
import vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery;
import vn.edu.ptit.courseproject.support.stubs.DevScenarioData;

public final class AssignmentQueryStub implements AssignmentQuery {
    private final DevScenarioData data;

    public AssignmentQueryStub(DevScenarioData data) { this.data=data; }

    @Override
    public Optional<Assignment> getCurrentAssignment(Long projectId) {
        return data.assignment(projectId);
    }

    @Override
    public Optional<Assignment> getFinalAssignment(Long projectId) {
        throw DevScenarioData.unsupported("AssignmentQuery.getFinalAssignment");
    }

    @Override
    public CapacitySummary getCapacitySummary(Long classId) {
        return data.capacity(classId);
    }
}
