package vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.ptit.courseproject.assessment.milestone.domain.MilestoneExtensionEntity;

public interface JpaMilestoneExtensionRepository extends JpaRepository<MilestoneExtensionEntity, Long> {

    List<MilestoneExtensionEntity> findByMilestoneIdInOrderByChangedAtAscIdAsc(Collection<Long> milestoneIds);

    List<MilestoneExtensionEntity> findByMilestoneIdOrderByChangedAtDescIdDesc(Long milestoneId);

    boolean existsByMilestoneId(Long milestoneId);
}
