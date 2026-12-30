package vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.edu.ptit.courseproject.assessment.milestone.domain.MilestoneEntity;

public interface JpaMilestoneRepository extends JpaRepository<MilestoneEntity, Long> {

    @Query("""
            select m from MilestoneEntity m
            where m.classId = :classId
            order by case when m.type = vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType.PROGRESS then 0 else 1 end,
                     m.dueAt asc, m.id asc
            """)
    List<MilestoneEntity> findByClassIdOrdered(@Param("classId") Long classId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from MilestoneEntity m where m.classId = :classId order by m.id asc")
    List<MilestoneEntity> lockByClassIdOrderById(@Param("classId") Long classId);

    Optional<MilestoneEntity> findByIdAndClassId(Long id, Long classId);
}
