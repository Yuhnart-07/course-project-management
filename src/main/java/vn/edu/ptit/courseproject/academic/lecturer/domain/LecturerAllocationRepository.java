package vn.edu.ptit.courseproject.academic.lecturer.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.NullMarked;

@NullMarked
public interface LecturerAllocationRepository {
    List<ClassLecturerRecord> findByClassId(Long classId);

    Optional<ClassLecturerRecord> findByClassIdAndLecturerId(Long classId, Long lecturerId);

    Optional<ClassLecturerRecord> findCurrentCoordinator(Long classId);

    Optional<CoordinatorAssignmentRecord> findCurrentCoordinatorAssignment(Long classId);

    List<CoordinatorAssignmentRecord> findCoordinatorHistory(Long classId);

    List<LecturerOption> findEnabledLecturersNotActiveInClass(Long classId);

    boolean coordinatesAnyClass(Long lecturerId);

    boolean isCurrentCoordinator(Long classId, Long lecturerId);

    void upsertClassLecturer(Long classId, Long lecturerId, boolean active, Instant now);

    void setClassLecturerActive(Long classId, Long lecturerId, boolean active, Instant now);

    void endCoordinatorAssignment(Long assignmentId, Instant endedAt);

    Long insertCoordinatorAssignment(Long classId, Long lecturerId, Long assignedBy, Instant startedAt);
}
