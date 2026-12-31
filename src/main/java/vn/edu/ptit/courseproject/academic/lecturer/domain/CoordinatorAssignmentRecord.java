package vn.edu.ptit.courseproject.academic.lecturer.domain;

import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record CoordinatorAssignmentRecord(
        Long id,
        Long classId,
        Long lecturerId,
        String lecturerName,
        Long assignedBy,
        String assignedByName,
        Instant startedAt,
        @Nullable Instant endedAt) {

    public CoordinatorAssignmentRecord {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(classId, "classId");
        Objects.requireNonNull(lecturerId, "lecturerId");
        Objects.requireNonNull(lecturerName, "lecturerName");
        Objects.requireNonNull(assignedBy, "assignedBy");
        Objects.requireNonNull(assignedByName, "assignedByName");
        Objects.requireNonNull(startedAt, "startedAt");
    }
}
