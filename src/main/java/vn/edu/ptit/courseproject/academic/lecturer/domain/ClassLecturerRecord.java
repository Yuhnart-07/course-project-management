package vn.edu.ptit.courseproject.academic.lecturer.domain;

import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import vn.edu.ptit.courseproject.academic.contracts.dto.Eligibility;
import vn.edu.ptit.courseproject.academic.contracts.dto.LecturerSummary;

@NullMarked
public record ClassLecturerRecord(
        Long classId,
        Long lecturerId,
        String username,
        String fullName,
        String email,
        boolean accountEnabled,
        boolean isActive,
        int maxSupervisedGroups,
        boolean currentCoordinator) {

    public ClassLecturerRecord {
        Objects.requireNonNull(classId, "classId");
        Objects.requireNonNull(lecturerId, "lecturerId");
        Objects.requireNonNull(username, "username");
        Objects.requireNonNull(fullName, "fullName");
        Objects.requireNonNull(email, "email");
    }

    public LecturerSummary toSummary() {
        return new LecturerSummary(lecturerId, fullName, isActive, maxSupervisedGroups);
    }

    public Eligibility toEligibility() {
        return new Eligibility(isActive, accountEnabled, maxSupervisedGroups);
    }
}
