package vn.edu.ptit.courseproject.academic.courseclass.domain;

import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;

@NullMarked
public record CourseClassSummary(
        Long id,
        String code,
        Long courseId,
        String courseCode,
        String courseName,
        Long semesterId,
        String semesterCode,
        String semesterName,
        ClassStatus status,
        int minMembers,
        int maxMembers,
        @Nullable Long coordinatorId,
        @Nullable String coordinatorName,
        Instant createdAt,
        Instant updatedAt) {

    public CourseClassSummary {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(courseId, "courseId");
        Objects.requireNonNull(courseCode, "courseCode");
        Objects.requireNonNull(courseName, "courseName");
        Objects.requireNonNull(semesterId, "semesterId");
        Objects.requireNonNull(semesterCode, "semesterCode");
        Objects.requireNonNull(semesterName, "semesterName");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public static @Nullable Long preferredId(java.util.List<CourseClassSummary> classes,
            @Nullable Long remembered) {
        if (remembered != null && classes.stream().anyMatch(c -> c.id().equals(remembered))) {
            return remembered;
        }
        for (var status : java.util.List.of(ClassStatus.ACTIVE, ClassStatus.PREPARING, ClassStatus.CLOSED)) {
            for (var item : classes) {
                if (item.status() == status) return item.id();
            }
        }
        return null;
    }

    public String statusLabel() {
        return switch (status) {
            case PREPARING -> "Chuẩn bị";
            case ACTIVE -> "Đang hoạt động";
            case CLOSED -> "Đã kết thúc";
        };
    }

    public String statusTone() {
        return switch (status) {
            case PREPARING -> "neutral";
            case ACTIVE -> "processing";
            case CLOSED -> "success";
        };
    }
}
