package vn.edu.ptit.courseproject.academic.courseclass.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public interface CourseClassRepository {
    List<CourseClassSummary> findPage(@Nullable Long semesterId, int limit, int offset);

    List<CourseClassSummary> findAllSummaries();

    List<CourseClassSummary> findSummariesByIds(List<Long> ids);

    List<CourseClassSummary> findAllActiveOrPreparing();

    List<CourseClassSummary> findByLecturerId(Long lecturerId);

    List<CourseClassSummary> findByLecturerIdIncludingHistorical(Long lecturerId);

    List<CourseClassSummary> findByCoordinatorId(Long coordinatorId);

    List<Long> findActiveUnopenedClassesDueForOpening(Instant now);

    long count(@Nullable Long semesterId);

    Optional<CourseClassSummary> findById(Long id);

    Optional<CourseClassSummary> findByIdForUpdate(Long id);

    Optional<CourseClassDetail> findDetailById(Long id);

    Optional<CourseClassDetail> findDetailByIdForUpdate(Long id);

    boolean existsByCode(String code, @Nullable Long excludeId);

    Long insert(String code, Long courseId, Long semesterId, Instant planStart, Instant planEnd, Instant now);

    void update(Long id, String code, Long courseId, Long semesterId, Instant now);

    void updatePolicy(
            Long id,
            int minMembers,
            int maxMembers,
            @Nullable Instant registrationOpensAt,
            @Nullable Instant registrationDueAt,
            @Nullable Instant resubmissionDueAt,
            @Nullable Instant reviewDueAt,
            @Nullable Instant planStartsAt,
            @Nullable Instant planEndsAt,
            Duration resendDuration,
            Instant now);

    void markActive(Long id, Instant activeAt, Instant now);

    void markRegistrationOpened(Long id, Instant actualOpenAt, Instant now);

    void markClosed(Long id, Instant closedAt, Instant now);
}
