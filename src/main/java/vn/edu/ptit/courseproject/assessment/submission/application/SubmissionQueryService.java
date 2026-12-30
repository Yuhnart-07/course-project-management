package vn.edu.ptit.courseproject.assessment.submission.application;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.assessment.contracts.dto.*;
import vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery;
import vn.edu.ptit.courseproject.assessment.contracts.query.SubmissionQuery;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.persistence.SubmissionReadDao;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.persistence.SubmissionReadDao.Version;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.shared.exception.*;
import vn.edu.ptit.courseproject.shared.pagination.ReportFilter;

@Transactional(readOnly = true)
public class SubmissionQueryService implements SubmissionQuery {
    private final SubmissionScheduleReader reader;
    private final SubmissionAccess access;
    private final ClassQuery classes;
    private final MilestoneQuery schedules;
    private final SubmissionReadDao dao;
    private final SubmissionProjectScope scope;

    public SubmissionQueryService(SubmissionAccess access, ClassQuery classes, MilestoneQuery schedules,
            SubmissionReadDao dao, SubmissionProjectScope scope, SubmissionScheduleReader reader) {
        this.reader = reader;
        this.access = access;
        this.classes = classes;
        this.schedules = schedules;
        this.dao = dao;
        this.scope = scope;
    }

    @Override
    public SubmissionSummary getSubmissionSummary(Long projectId) {
        var project = access.requireSummaryReader(projectId);
        var milestones = reader.schedules(project.classId(), projectId);
        Map<Long, Integer> versions = new LinkedHashMap<>();
        Map<Long, Boolean> classifications = new LinkedHashMap<>();
        for (Version row : dao.latest(List.of(projectId), milestones.stream().map(EffectiveSchedule::milestoneId).toList())) {
            versions.put(row.receipt().milestoneId(), row.receipt().version());
            classifications.put(row.receipt().milestoneId(), row.receipt().late());
        }
        return new SubmissionSummary(projectId, milestones, versions, classifications);
    }

    @Override
    public ClassSubmissionSummary getClassSubmissionSummary(Long classId, ReportFilter filter) {
        var actor = access.requireAccount();
        if (actor.userType() == UserType.STUDENT) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        classes.getClassInfo(classId);
        var allowed = scope.visibleProjects(classId, actor);
        if (!access.monitorsClass(actor, classId) && allowed.isEmpty()) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }

        var milestones = schedules.getClassMilestones(classId).stream().map(Milestone::milestoneId).toList();
        ProjectStatus status = parseStatus(filter.status());
        Long assignment = filter.assignmentId();
        Long milestone = filter.milestoneId();
        if (milestone != null && !milestones.contains(milestone)) {
            throw new ContractException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        if (assignment != null && allowed.stream().noneMatch(row -> Objects.equals(row.assignmentId(), assignment))) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }

        var projects = allowed.stream()
                .filter(SubmissionProjectScope.Entry::enteredExecution)
                .filter(row -> status == null || row.status() == status)
                .filter(row -> assignment == null || assignment.equals(row.assignmentId()))
                .map(SubmissionProjectScope.Entry::projectId).distinct().toList();
        var selected = milestone == null ? milestones : List.of(milestone);
        Map<Long, long[]> counts = new LinkedHashMap<>();
        selected.forEach(id -> counts.put(id, new long[2]));
        for (Version row : dao.latest(projects, selected)) {
            var count = counts.get(row.receipt().milestoneId());
            count[0]++;
            if (row.receipt().late()) {
                count[1]++;
            }
        }
        Map<Long, MilestoneCounts> result = new LinkedHashMap<>();
        counts.forEach((id, count) -> result.put(id,
                new MilestoneCounts(count[0], projects.size() - count[0], count[1])));
        return new ClassSubmissionSummary(result,
                result.values().stream().mapToLong(MilestoneCounts::missingCount).sum(),
                result.values().stream().mapToLong(MilestoneCounts::lateCount).sum());
    }

    @Override
    public FinalEvidence getFinalSubmissionEvidence(Long projectId) {
        var project = access.requireCoordinator(projectId);
        var finalMilestones = schedules.getClassMilestones(project.classId()).stream()
                .filter(row -> row.type() == MilestoneType.FINAL).toList();
        if (finalMilestones.size() != 1) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        Long milestone = finalMilestones.get(0).milestoneId();
        var schedule = schedules.getEffectiveSchedule(projectId, milestone);
        var latest = dao.latest(List.of(projectId), List.of(milestone)).stream().findFirst();
        var evidence = access.assignment(project)
                .filter(row -> row.endedAt() == null && row.assignmentId().equals(project.currentAssignmentId()))
                .map(row -> schedules.getSubmissionOpportunity(projectId, row.assignmentId()))
                .map(opportunity -> {
                    var details = new java.util.ArrayList<>(opportunity.evidence());
                    if (opportunity.unresolved()) {
                        details.add("Còn căn cứ cơ hội nộp cần xác minh.");
                    }
                    details.add("Đối chiếu lịch sử phân công nếu hồ sơ từng thay giảng viên hướng dẫn.");
                    return List.copyOf(details);
                })
                .orElseGet(() -> List.of("Chưa có căn cứ phân công hiện hành để xác minh cơ hội nộp."));
        return new FinalEvidence(latest.map(row -> row.receipt().submissionId()).orElse(null),
                schedule.closesAt(), schedule.gradingLocked(), evidence);
    }

    private static ProjectStatus parseStatus(String status) {
        try {
            return status == null ? null : ProjectStatus.valueOf(status);
        } catch (IllegalArgumentException failure) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
    }
}
