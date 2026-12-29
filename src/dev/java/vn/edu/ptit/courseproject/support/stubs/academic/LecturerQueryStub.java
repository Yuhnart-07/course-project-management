package vn.edu.ptit.courseproject.support.stubs.academic;

import java.util.List;
import java.util.Optional;
import vn.edu.ptit.courseproject.academic.contracts.dto.*;
import vn.edu.ptit.courseproject.academic.contracts.query.LecturerQuery;
import vn.edu.ptit.courseproject.support.stubs.DevScenarioData;

public final class LecturerQueryStub implements LecturerQuery {
    private final DevScenarioData data;

    public LecturerQueryStub(DevScenarioData data) { this.data=data; }

    @Override
    public Optional<LecturerSummary> getCoordinator(Long classId) {
        throw DevScenarioData.unsupported("LecturerQuery.getCoordinator");
    }

    @Override
    public List<LecturerSummary> getClassLecturers(Long classId) {
        throw DevScenarioData.unsupported("LecturerQuery.getClassLecturers");
    }

    @Override
    public Eligibility getLecturerEligibility(Long classId, Long lecturerId) {
        return data.eligibility(classId,lecturerId);
    }

    @Override
    public boolean isCurrentCoordinator(Long classId, Long lecturerId) {
        throw DevScenarioData.unsupported("LecturerQuery.isCurrentCoordinator");
    }
}
