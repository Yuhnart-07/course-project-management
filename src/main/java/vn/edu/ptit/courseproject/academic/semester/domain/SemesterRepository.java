package vn.edu.ptit.courseproject.academic.semester.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public interface SemesterRepository {
    List<Semester> findPage(int limit, int offset);

    List<Semester> findAll();

    long count();

    Optional<Semester> findById(Long id);

    Optional<Semester> findByIdForUpdate(Long id);

    boolean existsByCode(String code, @Nullable Long excludeId);

    Long insert(String code, String name, LocalDate startsOn, LocalDate endsOn, Instant now);

    void update(Long id, String code, String name, LocalDate startsOn, LocalDate endsOn, Instant now);
}
