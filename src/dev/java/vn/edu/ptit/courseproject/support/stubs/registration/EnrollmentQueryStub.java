package vn.edu.ptit.courseproject.support.stubs.registration;

import vn.edu.ptit.courseproject.registration.contracts.dto.*;
import vn.edu.ptit.courseproject.registration.contracts.query.EnrollmentQuery;
import vn.edu.ptit.courseproject.support.stubs.DevScenarioData;
import vn.edu.ptit.courseproject.shared.pagination.PageRequest;
import vn.edu.ptit.courseproject.shared.pagination.PageResult;
import vn.edu.ptit.courseproject.shared.pagination.ReportFilter;

public final class EnrollmentQueryStub implements EnrollmentQuery {
    private final DevScenarioData data;

    public EnrollmentQueryStub(DevScenarioData data) { this.data=data; }

    @Override
    public PageResult<StudentSummary> getClassStudents(Long classId, ReportFilter filter, PageRequest page) {
        throw DevScenarioData.unsupported("EnrollmentQuery.getClassStudents");
    }

    @Override
    public EnrollmentSummary getEnrollmentSummary(Long classId) {
        return data.enrollment(classId);
    }

    @Override
    public boolean isInScope(Long classId, Long studentId) {
        throw DevScenarioData.unsupported("EnrollmentQuery.isInScope");
    }
}
