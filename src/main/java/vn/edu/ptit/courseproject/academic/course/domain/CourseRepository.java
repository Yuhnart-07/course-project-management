package vn.edu.ptit.courseproject.academic.course.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public interface CourseRepository {
    List<Course> findPage(int limit, int offset);

    List<Course> findAllActive();

    List<Course> findAll();

    long count();

    Optional<Course> findById(Long id);

    Optional<Course> findByIdForUpdate(Long id);

    boolean existsByCode(String code, @Nullable Long excludeId);

    Long insert(String code, String name, Instant now);

    void update(Long id, String code, String name, Instant now);

    void updateActive(Long id, boolean active, Instant now);
}
