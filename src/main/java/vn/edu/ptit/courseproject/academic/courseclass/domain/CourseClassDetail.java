package vn.edu.ptit.courseproject.academic.courseclass.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassInfo;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassPlan;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassState;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.academic.contracts.dto.RegistrationPolicy;

@NullMarked
public record CourseClassDetail(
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
        @Nullable Instant registrationOpensAt,
        @Nullable Instant registrationDueAt,
        @Nullable Instant resubmissionDueAt,
        @Nullable Instant reviewDueAt,
        @Nullable Instant activeAt,
        @Nullable Instant registrationActualOpenAt,
        @Nullable Instant rubricLockedAt,
        @Nullable Instant closedAt,
        @Nullable Instant planStartsAt,
        @Nullable Instant planEndsAt,
        Duration resendDuration,
        @Nullable Long coordinatorId,
        @Nullable String coordinatorName,
        boolean courseActive,
        boolean coordinatorEnabled,
        boolean coordinatorClassActive,
        Instant createdAt,
        Instant updatedAt) {

    public CourseClassDetail {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(courseId, "courseId");
        Objects.requireNonNull(courseCode, "courseCode");
        Objects.requireNonNull(courseName, "courseName");
        Objects.requireNonNull(semesterId, "semesterId");
        Objects.requireNonNull(semesterCode, "semesterCode");
        Objects.requireNonNull(semesterName, "semesterName");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(resendDuration, "resendDuration");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public ClassInfo toClassInfo() {
        return new ClassInfo(id, code, courseId, semesterId, status);
    }

    public RegistrationPolicy toRegistrationPolicy() {
        return new RegistrationPolicy(
                id,
                minMembers,
                maxMembers,
                registrationOpensAt,
                registrationDueAt,
                resubmissionDueAt,
                reviewDueAt,
                registrationActualOpenAt,
                resendDuration);
    }

    public ClassPlan toClassPlan() {
        return new ClassPlan(id, planStartsAt, planEndsAt, reviewDueAt);
    }

    public ClassState toClassState() {
        return new ClassState(status, activeAt, registrationActualOpenAt, rubricLockedAt, closedAt);
    }

    public boolean isPolicyLocked() {
        return registrationActualOpenAt != null || rubricLockedAt != null || status == ClassStatus.CLOSED;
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
