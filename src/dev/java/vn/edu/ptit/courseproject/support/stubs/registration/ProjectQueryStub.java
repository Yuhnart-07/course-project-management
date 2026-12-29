package vn.edu.ptit.courseproject.support.stubs.registration;

import vn.edu.ptit.courseproject.registration.contracts.dto.*;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import vn.edu.ptit.courseproject.support.stubs.DevScenarioData;
import vn.edu.ptit.courseproject.shared.pagination.PageRequest;
import vn.edu.ptit.courseproject.shared.pagination.PageResult;
import vn.edu.ptit.courseproject.shared.pagination.ReportFilter;

public final class ProjectQueryStub implements ProjectQuery {
    private final DevScenarioData data;

    public ProjectQueryStub(DevScenarioData data) { this.data=data; }

    @Override
    public ProjectContext getProject(Long projectId) {
        return data.project(projectId);
    }

    @Override
    public PageResult<HistoryItem> getProjectHistory(Long projectId, PageRequest page) {
        throw DevScenarioData.unsupported("ProjectQuery.getProjectHistory");
    }

    @Override
    public ProjectSummary getClassProjectSummary(Long classId, ReportFilter filter) {
        throw DevScenarioData.unsupported("ProjectQuery.getClassProjectSummary");
    }

    @Override
    public ClosureReadiness getClosureReadiness(Long classId) {
        throw DevScenarioData.unsupported("ProjectQuery.getClosureReadiness");
    }
}
