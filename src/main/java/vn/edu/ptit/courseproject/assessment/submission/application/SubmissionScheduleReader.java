package vn.edu.ptit.courseproject.assessment.submission.application;

import java.util.List;
import java.util.stream.Collectors;
import vn.edu.ptit.courseproject.assessment.contracts.dto.EffectiveSchedule;
import vn.edu.ptit.courseproject.assessment.milestone.domain.MilestoneExtensionEntity;
import vn.edu.ptit.courseproject.assessment.milestone.domain.MilestoneSchedulePolicy;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.*;

public record SubmissionScheduleReader(JpaMilestoneRepository milestones,
        JpaMilestoneExtensionRepository extensions, AssessmentMilestoneReadDao locks) {
    public List<EffectiveSchedule> schedules(Long classId, Long projectId) {
        var rows = milestones.findByClassIdOrdered(classId);
        if (rows.isEmpty()) return List.of();
        var ids = rows.stream().map(row -> row.getId()).collect(Collectors.toSet());
        var byId = extensions.findByMilestoneIdInOrderByChangedAtAscIdAsc(ids).stream()
                .filter(row -> row.getProjectId() == null || projectId.equals(row.getProjectId()))
                .collect(Collectors.groupingBy(MilestoneExtensionEntity::getMilestoneId));
        var lock = locks.findGradingLock(projectId);
        return rows.stream().map(row -> MilestoneSchedulePolicy.computeEffectiveSchedule(projectId, row,
                byId.getOrDefault(row.getId(), List.of()), lock)).toList();
    }
}
