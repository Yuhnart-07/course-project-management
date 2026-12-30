package vn.edu.ptit.courseproject.assessment.submission.application;

import java.io.InputStream;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.contracts.dto.AccountSummary;
import vn.edu.ptit.courseproject.academic.contracts.query.AccountQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.assessment.contracts.dto.EffectiveSchedule;
import vn.edu.ptit.courseproject.assessment.milestone.domain.MilestoneSchedulePolicy;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.AssessmentMilestoneReadDao;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.JpaMilestoneExtensionRepository;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.JpaMilestoneRepository;
import vn.edu.ptit.courseproject.assessment.submission.application.dto.SubmissionReceipt;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.persistence.SubmissionReadDao;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.storage.LocalSubmissionStorage;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectContext;
import vn.edu.ptit.courseproject.registration.contracts.query.GroupQuery;
import vn.edu.ptit.courseproject.shared.exception.*;

@Transactional(readOnly = true)
public class SubmissionHistoryService {
    private final SubmissionAccess access;
    private final AccountQuery accounts;
    private final ClassQuery classes;
    private final GroupQuery groups;
    private final JpaMilestoneRepository milestones;
    private final JpaMilestoneExtensionRepository extensions;
    private final AssessmentMilestoneReadDao milestoneReads;
    private final SubmissionReadDao dao;
    private final ObjectProvider<LocalSubmissionStorage> storage;

    public SubmissionHistoryService(SubmissionAccess access, AccountQuery accounts, ClassQuery classes,
            GroupQuery groups, JpaMilestoneRepository milestones,
            JpaMilestoneExtensionRepository extensions, AssessmentMilestoneReadDao milestoneReads,
            SubmissionReadDao dao, ObjectProvider<LocalSubmissionStorage> storage) {
        this.access = access;
        this.accounts = accounts;
        this.classes = classes;
        this.groups = groups;
        this.milestones = milestones;
        this.extensions = extensions;
        this.milestoneReads = milestoneReads;
        this.dao = dao;
        this.storage = storage;
    }

    public record MilestoneHistory(String name, EffectiveSchedule schedule, int currentVersion, List<SubmittedVersion> versions) {}
    public record SubmittedVersion(SubmissionReceipt receipt, String author, String description, String repositoryUrl,
            String filename, Instant opensAt, Instant dueAt, Instant closesAt) {}
    public record Extension(Long milestoneId, String milestoneName, boolean classWide, String author,
            Instant changedAt, Instant dueBefore, Instant dueAfter, Instant closesBefore, Instant closesAfter,
            String reason) {}
    public record History(ProjectContext project, String groupName, String classCode, String advisor, Long assignmentId,
            List<MilestoneHistory> milestones, List<Extension> extensions) {}
    public record Download(String filename, String mediaType, long size, InputStream input) {}

    public History history(Long projectId) {
        var project = access.requireReader(projectId);
        var group = groups.getGroup(project.groupId());
        if (!group.classId().equals(project.classId())) {
            throw new ContractException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        var classInfo = classes.getClassInfo(project.classId());
        var shownAssignment = access.assignment(project);
        var advisor = shownAssignment.map(row -> row.lecturerId()).orElse(null);
        var milestoneRows = milestones.findByClassIdOrdered(project.classId());
        Map<Long, String> names = milestoneRows.stream().collect(Collectors.toMap(row -> row.getId(), row -> row.getName()));
        var gradingLock = milestoneReads.findGradingLock(projectId);
        var cutoff = gradingLock.map(lock -> lock.gradingStartedAt()).orElse(null);
        var extensionRows = names.isEmpty() ? List.<vn.edu.ptit.courseproject.assessment.milestone.domain.MilestoneExtensionEntity>of()
                : extensions.findByMilestoneIdInOrderByChangedAtAscIdAsc(names.keySet()).stream()
                        .filter(row -> row.getProjectId() == null || projectId.equals(row.getProjectId()))
                        .filter(row -> cutoff == null || !row.getChangedAt().isAfter(cutoff)).toList();
        var versions = dao.history(project.classId(), projectId).stream()
                .collect(Collectors.groupingBy(row -> row.receipt().milestoneId()));
        var userIds = new java.util.HashSet<Long>();
        if (advisor != null) {
            userIds.add(advisor);
        }
        versions.values().forEach(rows -> rows.forEach(row -> userIds.add(row.authorId())));
        extensionRows.forEach(row -> userIds.add(row.getChangedBy()));
        Map<Long, String> displayNames = userIds.isEmpty() ? Map.of() : accounts.getAccounts(userIds).stream()
                .collect(Collectors.toMap(AccountSummary::userId, AccountSummary::fullName, (first, next) -> first));
        var byMilestone = extensionRows.stream().collect(Collectors.groupingBy(row -> row.getMilestoneId()));
        var data = milestoneRows.stream().map(row -> {
            List<SubmittedVersion> entries = versions.getOrDefault(row.getId(), List.of()).stream()
                    .map(version -> new SubmittedVersion(version.receipt(), name(displayNames, version.authorId()),
                            version.description(), version.repositoryUrl(), version.filename(),
                            version.opensAt(), version.dueAt(), version.closesAt())).toList();
            return new MilestoneHistory(row.getName(), MilestoneSchedulePolicy.computeEffectiveSchedule(
                    projectId, row, byMilestone.getOrDefault(row.getId(), List.of()), gradingLock),
                    entries.isEmpty() ? 0 : entries.get(0).receipt().version(), entries);
        }).toList();
        var history = extensionRows.stream().map(row -> new Extension(row.getMilestoneId(),
                names.get(row.getMilestoneId()), row.getProjectId() == null, name(displayNames, row.getChangedBy()),
                row.getChangedAt(), row.getDueBefore(), row.getDueAfter(), row.getClosesBefore(), row.getClosesAfter(),
                row.getReason())).toList();
        return new History(project, group.name(), classInfo.code(), advisor == null ? null : name(displayNames, advisor),
                shownAssignment.map(row -> row.assignmentId()).orElse(null), data, history);
    }

    public Download download(Long projectId, Long submissionId) {
        var project = access.requireReader(projectId);
        var row = dao.version(project.classId(), projectId, submissionId)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
        return new Download(row.filename(), row.mediaType(), row.size(),
                storage.getObject().openVerified(row.key(), row.size(), row.checksum()));
    }

    private static String name(Map<Long, String> displayNames, Long id) {
        return displayNames.getOrDefault(id, "Không xác định");
    }
}
