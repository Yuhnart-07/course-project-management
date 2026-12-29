package vn.edu.ptit.courseproject.support.stubs.registration;

import java.util.List;
import vn.edu.ptit.courseproject.registration.contracts.dto.*;
import vn.edu.ptit.courseproject.registration.contracts.query.GroupQuery;
import vn.edu.ptit.courseproject.support.stubs.DevScenarioData;

public final class GroupQueryStub implements GroupQuery {
    private final DevScenarioData data;

    public GroupQueryStub(DevScenarioData data) { this.data=data; }

    @Override
    public GroupSummary getGroup(Long groupId) {
        throw DevScenarioData.unsupported("GroupQuery.getGroup");
    }

    @Override
    public List<StudentSummary> getLockedMembers(Long projectId) {
        return data.members(projectId);
    }

    @Override
    public boolean isOfficialMember(Long projectId, Long studentId) {
        throw DevScenarioData.unsupported("GroupQuery.isOfficialMember");
    }
}
