package vn.edu.ptit.courseproject.support.stubs.assessment;

import java.util.List;
import vn.edu.ptit.courseproject.assessment.contracts.dto.*;
import vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery;
import vn.edu.ptit.courseproject.support.stubs.DevScenarioData;

public final class MilestoneQueryStub implements MilestoneQuery {
    private final DevScenarioData data;

    public MilestoneQueryStub(DevScenarioData data) { this.data=data; }

    @Override
    public List<Milestone> getClassMilestones(Long classId) {
        return data.milestones(classId);
    }

    @Override
    public EffectiveSchedule getEffectiveSchedule(Long projectId, Long milestoneId) {
        throw DevScenarioData.unsupported("MilestoneQuery.getEffectiveSchedule");
    }

    @Override
    public ScheduleCheck checkScheduleConsistency(Long classId, ProposedPlan proposedPlan) {
        throw DevScenarioData.unsupported("MilestoneQuery.checkScheduleConsistency");
    }

    @Override
    public Opportunity getSubmissionOpportunity(Long projectId, Long assignmentId) {
        return data.opportunity(projectId,assignmentId);
    }
}
