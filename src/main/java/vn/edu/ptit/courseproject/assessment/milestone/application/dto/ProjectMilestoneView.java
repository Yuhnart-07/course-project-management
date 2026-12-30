package vn.edu.ptit.courseproject.assessment.milestone.application.dto;

import java.time.Instant;
import java.util.List;
import vn.edu.ptit.courseproject.assessment.contracts.dto.EffectiveSchedule;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;

public record ProjectMilestoneView(Long projectId, Long classId, String classCode,
                                   List<ProjectMilestoneRow> milestones,
                                   List<MilestoneExtensionView> applicableExtensions) {

    public record ProjectMilestoneRow(Long milestoneId, String name, MilestoneType type,
                                      EffectiveSchedule effectiveSchedule,
                                      boolean extended,
                                      Integer latestVersionNo, Instant latestSubmittedAt,
                                      Boolean latestIsLate,
                                      String windowLabel, String windowTone) {
    }
}
