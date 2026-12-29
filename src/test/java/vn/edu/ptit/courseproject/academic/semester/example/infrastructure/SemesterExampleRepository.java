package vn.edu.ptit.courseproject.academic.semester.example.infrastructure;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import vn.edu.ptit.courseproject.academic.semester.example.domain.SemesterExampleEntity;

public interface SemesterExampleRepository extends JpaRepository<SemesterExampleEntity,Long> {
    List<SemesterExampleEntity> findAllByOrderByCode();
    Optional<SemesterExampleEntity> findByCode(String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from SemesterExampleEntity s where s.id = :id")
    Optional<SemesterExampleEntity> lock(@Param("id") Long id);
}
