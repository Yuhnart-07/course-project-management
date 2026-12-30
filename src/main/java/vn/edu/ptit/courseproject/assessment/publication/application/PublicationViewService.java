package vn.edu.ptit.courseproject.assessment.publication.application;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.contracts.dto.AccountSummary;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassInfo;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.academic.contracts.dto.Criterion;
import vn.edu.ptit.courseproject.academic.contracts.dto.CriterionCode;
import vn.edu.ptit.courseproject.academic.contracts.dto.Rubric;
import vn.edu.ptit.courseproject.academic.contracts.query.AccountQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.RubricQuery;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus;
import vn.edu.ptit.courseproject.assessment.milestone.domain.MilestoneEntity;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.JpaMilestoneRepository;
import vn.edu.ptit.courseproject.assessment.publication.application.dto.PublicationDetailView;
import vn.edu.ptit.courseproject.assessment.publication.application.dto.PublicationDetailView.FinalizationHistoryEntry;
import vn.edu.ptit.courseproject.assessment.publication.application.dto.PublicationDetailView.LockedSubmissionInfo;
import vn.edu.ptit.courseproject.assessment.publication.application.dto.PublicationDetailView.MatrixRow;
import vn.edu.ptit.courseproject.assessment.publication.application.dto.PublicationDetailView.ReturnInfo;
import vn.edu.ptit.courseproject.assessment.publication.application.dto.PublicationDetailView.ScoreDiff;
import vn.edu.ptit.courseproject.assessment.publication.application.dto.PublicationQueueItem;
import vn.edu.ptit.courseproject.assessment.publication.application.dto.PublicationQueueView;
import vn.edu.ptit.courseproject.assessment.publication.domain.PublicationPolicy;
import vn.edu.ptit.courseproject.assessment.publication.domain.PublicationPolicy.AnomalyFlag;
import vn.edu.ptit.courseproject.assessment.publication.domain.PublicationPolicy.CellKey;
import vn.edu.ptit.courseproject.assessment.publication.domain.PublicationPolicy.IntegrityReport;
import vn.edu.ptit.courseproject.assessment.publication.domain.PublicationPolicy.LockedSubmissionSnapshot;
import vn.edu.ptit.courseproject.assessment.publication.domain.PublicationPolicy.SnapshotItem;
import vn.edu.ptit.courseproject.assessment.publication.domain.PublicationPolicy.StudentTotal;
import vn.edu.ptit.courseproject.assessment.publication.infrastructure.persistence.PublicationRepository;
import vn.edu.ptit.courseproject.assessment.publication.infrastructure.persistence.PublicationRepository.FinalizationItemRow;
import vn.edu.ptit.courseproject.assessment.publication.infrastructure.persistence.PublicationRepository.FinalizationRow;
import vn.edu.ptit.courseproject.assessment.publication.infrastructure.persistence.PublicationRepository.QueueCounts;
import vn.edu.ptit.courseproject.assessment.publication.infrastructure.persistence.PublicationRepository.QueueTab;
import vn.edu.ptit.courseproject.assessment.publication.infrastructure.persistence.PublicationRepository.ReturnRow;
import vn.edu.ptit.courseproject.assessment.publication.infrastructure.persistence.PublicationRepository.SheetRow;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.persistence.SubmissionReadDao;
import vn.edu.ptit.courseproject.registration.contracts.dto.Assignment;
import vn.edu.ptit.courseproject.registration.contracts.dto.GroupSummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectContext;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.registration.contracts.dto.StudentSummary;
import vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.GroupQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;

/**
 * Dựng dữ liệu hiển thị cho {@code UI10} của Phòng Giáo vụ: hàng chờ/lịch sử toàn hệ thống ({@code /publications})
 * và màn hình kiểm tra, trả lại, công bố ({@code /projects/{projectId}/publication}).
 * Tuyệt đối không truy vấn bảng {@code grade_items} (AT12.2).
 */
@Transactional(readOnly = true)
public class PublicationViewService {

    private final PublicationAccess access;
    private final AccountQuery accounts;
    private final ClassQuery classes;
    private final ProjectQuery projects;
    private final GroupQuery groups;
    private final AssignmentQuery assignments;
    private final RubricQuery rubrics;
    private final JpaMilestoneRepository milestoneRepo;
    private final SubmissionReadDao submissionReadDao;
    private final PublicationRepository repository;
    private final @Nullable PublicationProjectScope scope;

    public PublicationViewService(PublicationAccess access,
                                  AccountQuery accounts,
                                  ClassQuery classes,
                                  ProjectQuery projects,
                                  GroupQuery groups,
                                  AssignmentQuery assignments,
                                  RubricQuery rubrics,
                                  JpaMilestoneRepository milestoneRepo,
                                  SubmissionReadDao submissionReadDao,
                                  PublicationRepository repository,
                                  @Nullable PublicationProjectScope scope) {
        this.access = access;
        this.accounts = accounts;
        this.classes = classes;
        this.projects = projects;
        this.groups = groups;
        this.assignments = assignments;
        this.rubrics = rubrics;
        this.milestoneRepo = milestoneRepo;
        this.submissionReadDao = submissionReadDao;
        this.repository = repository;
        this.scope = scope;
    }

    public PublicationQueueView queue(@Nullable String rawTab,
                                      @Nullable Long classId,
                                      int page,
                                      int size) {
        AccountSummary actor = access.requireAdmin();
        QueueTab tab = QueueTab.parse(rawTab);
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));

        List<ClassInfo> availableClasses = new ArrayList<>();
        if (scope != null) {
            for (Long cid : scope.listAdminClassIds()) {
                availableClasses.add(classes.getClassInfo(cid));
            }
            availableClasses.sort(Comparator.comparing(ClassInfo::code));
        }

        Collection<Long> filterProjectIds = null;
        if (classId != null) {
            classes.getClassInfo(classId);
            if (scope == null) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
            filterProjectIds = scope.visibleProjectsInClass(classId, actor).stream()
                    .map(PublicationProjectScope.ProjectEntry::projectId)
                    .distinct()
                    .toList();
        }

        QueueCounts counts = repository.countQueueCategories(filterProjectIds);
        var pageResult = repository.findQueuePage(tab, filterProjectIds, safePage * safeSize, safeSize);

        Set<Long> userIds = new HashSet<>();
        for (var row : pageResult.items()) {
            if (row.latestFinalizedBy() != null) {
                userIds.add(row.latestFinalizedBy());
            }
            if (row.latestReturnedBy() != null) {
                userIds.add(row.latestReturnedBy());
            }
            if (row.publishedBy() != null) {
                userIds.add(row.publishedBy());
            }
        }
        Map<Long, String> userNames = loadUserNames(userIds);
        Map<Long, ClassInfo> classCache = new HashMap<>();
        for (ClassInfo info : availableClasses) {
            classCache.put(info.classId(), info);
        }

        List<PublicationQueueItem> items = new ArrayList<>(pageResult.items().size());
        for (var row : pageResult.items()) {
            ProjectContext project = projects.getProject(row.projectId());
            ClassInfo classInfo = classCache.computeIfAbsent(project.classId(), classes::getClassInfo);
            GroupSummary group = groups.getGroup(project.groupId());
            items.add(new PublicationQueueItem(
                    project.projectId(),
                    classInfo.classId(),
                    classInfo.code(),
                    group.name(),
                    project.status(),
                    row.sheetId(),
                    row.status(),
                    row.latestFinalizationId(),
                    row.latestSequenceNo(),
                    row.latestFinalizedAt() != null ? row.latestFinalizedAt() : row.finalizedAt(),
                    nameOf(userNames, row.latestFinalizedBy()),
                    row.latestReturnedAt(),
                    nameOf(userNames, row.latestReturnedBy()),
                    row.publishedAt(),
                    nameOf(userNames, row.publishedBy()),
                    row.hasReturnHistory(),
                    row.status() == GradeSheetStatus.FINALIZED));
        }

        return new PublicationQueueView(
                tab.slug(),
                classId,
                List.copyOf(availableClasses),
                counts.pendingCount(),
                counts.publishedCount(),
                counts.returnedCount(),
                List.copyOf(items),
                pageResult.total(),
                safePage,
                safeSize);
    }

    public PublicationDetailView detail(Long projectId) {
        access.requireAdmin();
        ProjectContext project = projects.getProject(projectId);
        ClassInfo classInfo = classes.getClassInfo(project.classId());
        GroupSummary group = groups.getGroup(project.groupId());
        SheetRow sheet = repository.findSheetByProjectId(projectId)
                .orElseThrow(() -> new ContractException(ErrorCode.INVALID_STATE));

        List<FinalizationRow> finalizations = repository.findFinalizationsBySheetId(sheet.id());
        // AT12.2: từ chối tuyệt đối bảng DRAFT chưa từng có lần chốt nào.
        if (sheet.status() == GradeSheetStatus.DRAFT && finalizations.isEmpty()) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }

        List<StudentSummary> lockedMembers = groups.getLockedMembers(projectId);
        Map<Long, StudentSummary> memberById = lockedMembers.stream()
                .collect(Collectors.toMap(StudentSummary::studentId, s -> s));

        Rubric rubric = rubrics.getLockedRubric(project.classId());
        List<Criterion> criteria = rubric.criteria().stream()
                .sorted(Comparator.comparingInt(c -> c.code().ordinal()))
                .toList();
        Map<Long, Criterion> criterionById = criteria.stream()
                .collect(Collectors.toMap(Criterion::criterionId, c -> c));

        List<Long> finalizationIds = finalizations.stream().map(FinalizationRow::id).toList();
        List<FinalizationItemRow> allItems = repository.findFinalizationItemsByFinalizationIds(finalizationIds);
        Map<Long, List<FinalizationItemRow>> itemsByFinId = allItems.stream()
                .collect(Collectors.groupingBy(FinalizationItemRow::finalizationId));
        Map<Long, ReturnRow> returnsByFinId = repository.findReturnsByFinalizationIds(finalizationIds);

        Assignment assignment = (project.status() == ProjectStatus.COMPLETED || project.status() == ProjectStatus.NOT_COMPLETED)
                ? assignments.getFinalAssignment(projectId).filter(a -> a.endedAt() != null).orElse(null)
                : assignments.getCurrentAssignment(projectId).filter(a -> a.endedAt() == null).orElse(null);

        Set<Long> userIds = new HashSet<>();
        if (assignment != null) {
            userIds.add(assignment.lecturerId());
        }
        if (sheet.publishedBy() != null) {
            userIds.add(sheet.publishedBy());
        }
        for (FinalizationRow fin : finalizations) {
            userIds.add(fin.finalizedBy());
        }
        for (FinalizationItemRow item : allItems) {
            userIds.add(item.enteredBy());
        }
        for (ReturnRow ret : returnsByFinId.values()) {
            userIds.add(ret.returnedBy());
        }

        var lockedSubOpt = submissionReadDao.version(project.classId(), projectId, sheet.finalSubmissionId());
        lockedSubOpt.ifPresent(sub -> userIds.add(sub.authorId()));
        Map<Long, String> userNames = loadUserNames(userIds);

        LockedSubmissionInfo lockedSubInfo = null;
        LockedSubmissionSnapshot lockedSubSnapshot = null;
        if (lockedSubOpt.isPresent()) {
            var sub = lockedSubOpt.get();
            var milestoneOpt = milestoneRepo.findByIdAndClassId(sub.receipt().milestoneId(), project.classId());
            if (milestoneOpt.isPresent()) {
                lockedSubSnapshot = new LockedSubmissionSnapshot(
                        sub.receipt().submissionId(),
                        sub.receipt().projectId(),
                        sub.receipt().milestoneId(),
                        milestoneOpt.get().getType(),
                        sub.receipt().submittedAt(),
                        sub.receipt().late());
            }
            String shortHash = sub.checksum() != null && sub.checksum().length() > 16
                    ? sub.checksum().substring(0, 16)
                    : sub.checksum();
            lockedSubInfo = new LockedSubmissionInfo(
                    sub.receipt().submissionId(),
                    sub.receipt().version(),
                    sub.receipt().submittedAt(),
                    sub.closesAt(),
                    sub.receipt().late(),
                    nameOfOrFallback(userNames, sub.authorId()),
                    sub.filename(),
                    sub.mediaType(),
                    sub.size(),
                    shortHash,
                    sub.description(),
                    sub.repositoryUrl());
        }

        // Xây dựng lịch sử các lần chốt & bảng đối chiếu điểm (diff) giữa lần chốt liên tiếp.
        List<FinalizationHistoryEntry> history = new ArrayList<>(finalizations.size());
        List<FinalizationItemRow> prevItems = null;
        for (FinalizationRow fin : finalizations) {
            List<FinalizationItemRow> finItems = itemsByFinId.getOrDefault(fin.id(), List.of());
            List<MatrixRow> rows = buildMatrixRows(lockedMembers, criteria, finItems, userNames);
            List<ScoreDiff> diffs = prevItems == null
                    ? List.of()
                    : buildDiffs(prevItems, finItems, memberById, criterionById, userNames);
            ReturnRow ret = returnsByFinId.get(fin.id());
            ReturnInfo retInfo = ret == null ? null : new ReturnInfo(
                    ret.returnedBy(),
                    nameOfOrFallback(userNames, ret.returnedBy()),
                    ret.returnedAt(),
                    ret.reason());
            history.add(new FinalizationHistoryEntry(
                    fin.id(),
                    fin.sequenceNo(),
                    fin.finalizedBy(),
                    nameOfOrFallback(userNames, fin.finalizedBy()),
                    fin.assignmentId(),
                    fin.finalizedAt(),
                    Objects.equals(fin.id(), sheet.currentFinalizationId()),
                    Objects.equals(fin.id(), sheet.publishedFinalizationId()),
                    retInfo,
                    rows,
                    diffs));
            prevItems = finItems;
        }

        boolean returnedDraftOnly = sheet.status() == GradeSheetStatus.DRAFT;
        boolean publishedReadOnly = sheet.status() == GradeSheetStatus.PUBLISHED;

        Long activeFinId = publishedReadOnly ? sheet.publishedFinalizationId() : sheet.currentFinalizationId();
        FinalizationRow activeFin = activeFinId == null ? null : finalizations.stream()
                .filter(f -> f.id().equals(activeFinId))
                .findFirst()
                .orElse(null);

        List<MatrixRow> activeRows = List.of();
        IntegrityReport integrityReport = null;
        List<AnomalyFlag> anomalies = List.of();
        boolean canDecide = false;
        String actionBlocker = null;

        if (returnedDraftOnly) {
            actionBlocker = "Bảng điểm đang ở trạng thái Nháp sau khi trả lại — chờ Giảng viên hướng dẫn điều chỉnh và chốt lại. Phòng Giáo vụ chỉ xem lịch sử các lần chốt trước.";
        } else if (activeFin != null) {
            List<FinalizationItemRow> activeItems = itemsByFinId.getOrDefault(activeFin.id(), List.of());
            activeRows = buildMatrixRows(lockedMembers, criteria, activeItems, userNames);

            List<SnapshotItem> activeSnapshots = activeItems.stream()
                    .map(i -> new SnapshotItem(i.studentId(), i.criterionId(), i.score(), i.weightPercent(), i.enteredBy()))
                    .toList();

            FinalizationRow prevReturnedFin = finalizations.stream()
                    .filter(f -> f.sequenceNo() < activeFin.sequenceNo() && returnsByFinId.containsKey(f.id()))
                    .max(Comparator.comparingInt(FinalizationRow::sequenceNo))
                    .orElse(null);
            List<SnapshotItem> prevReturnedSnapshots = prevReturnedFin == null ? null
                    : itemsByFinId.getOrDefault(prevReturnedFin.id(), List.of()).stream()
                    .map(i -> new SnapshotItem(i.studentId(), i.criterionId(), i.score(), i.weightPercent(), i.enteredBy()))
                    .toList();

            List<StudentTotal> totals = activeRows.stream()
                    .filter(r -> r.weightedTotal() != null && memberById.containsKey(r.studentId()))
                    .map(r -> new StudentTotal(memberById.get(r.studentId()), r.weightedTotal()))
                    .toList();
            anomalies = PublicationPolicy.detectAnomalies(
                    totals,
                    activeSnapshots,
                    lockedMembers,
                    lockedSubSnapshot != null && lockedSubSnapshot.late(),
                    activeFin.finalizedBy(),
                    prevReturnedSnapshots,
                    !returnsByFinId.isEmpty());

            if (sheet.status() == GradeSheetStatus.FINALIZED) {
                boolean hasReturn = returnsByFinId.containsKey(activeFin.id());
                integrityReport = PublicationPolicy.verifyFinalizationIntegrity(
                        classInfo.status(),
                        project.status(),
                        sheet.status(),
                        assignment == null ? null : assignment.assignmentId(),
                        sheet.gradingAssignmentId(),
                        activeFin.assignmentId(),
                        sheet.currentFinalizationId(),
                        activeFin.id(),
                        activeFin.gradeSheetId(),
                        sheet.id(),
                        hasReturn,
                        lockedMembers,
                        rubric,
                        activeSnapshots,
                        lockedSubSnapshot,
                        projectId,
                        sheet.finalEffectiveClosesAt(),
                        sheet.gradingStartedAt());
                if (classInfo.status() != ClassStatus.ACTIVE) {
                    actionBlocker = "Lớp học phần không còn ở trạng thái Đang hoạt động.";
                } else if (project.status() != ProjectStatus.GRADED) {
                    actionBlocker = "Hồ sơ đồ án không còn ở trạng thái Đã chốt điểm.";
                } else if (!integrityReport.passed()) {
                    actionBlocker = "Bảng điểm chưa đạt đủ kiểm tra toàn vẹn bắt buộc để công bố (vẫn có thể trả lại kèm lý do).";
                }
                canDecide = classInfo.status() == ClassStatus.ACTIVE
                        && project.status() == ProjectStatus.GRADED
                        && sheet.status() == GradeSheetStatus.FINALIZED;
            } else if (publishedReadOnly) {
                actionBlocker = "Bảng điểm đã được công bố và lưu bất biến — không thể trả lại hoặc chỉnh sửa.";
            }
        }

        // Hiển thị lịch sử mới nhất lên đầu để dễ theo dõi trên UI10.
        List<FinalizationHistoryEntry> historyDesc = new ArrayList<>(history);
        java.util.Collections.reverse(historyDesc);

        return new PublicationDetailView(
                classInfo,
                project,
                group,
                lockedMembers,
                assignment,
                assignment == null ? null : nameOfOrFallback(userNames, assignment.lecturerId()),
                sheet.id(),
                sheet.status(),
                sheet.version(),
                sheet.finalEffectiveClosesAt(),
                sheet.gradingStartedAt(),
                activeFin != null ? activeFin.finalizedAt() : sheet.finalizedAt(),
                sheet.publishedAt(),
                nameOf(userNames, sheet.publishedBy()),
                activeFin == null ? null : activeFin.id(),
                activeFin == null ? null : activeFin.sequenceNo(),
                lockedSubInfo,
                criteria,
                activeRows,
                integrityReport,
                anomalies,
                List.copyOf(historyDesc),
                returnedDraftOnly,
                publishedReadOnly,
                canDecide,
                actionBlocker);
    }

    private static List<MatrixRow> buildMatrixRows(List<StudentSummary> lockedMembers,
                                                   List<Criterion> criteria,
                                                   List<FinalizationItemRow> finItems,
                                                   Map<Long, String> userNames) {
        Map<Long, Map<Long, FinalizationItemRow>> byStudent = new HashMap<>();
        for (FinalizationItemRow item : finItems) {
            byStudent.computeIfAbsent(item.studentId(), k -> new HashMap<>())
                    .put(item.criterionId(), item);
        }
        List<StudentSummary> ordered = lockedMembers.stream()
                .sorted(Comparator.comparing(StudentSummary::studentCode))
                .toList();
        List<MatrixRow> rows = new ArrayList<>(ordered.size());
        for (StudentSummary member : ordered) {
            Map<Long, FinalizationItemRow> items = byStudent.getOrDefault(member.studentId(), Map.of());
            Map<Long, BigDecimal> scoresById = new LinkedHashMap<>();
            Map<Long, String> authorNames = new LinkedHashMap<>();
            Map<CriterionCode, BigDecimal> scoresByCode = new EnumMap<>(CriterionCode.class);
            Map<CriterionCode, BigDecimal> weightsByCode = new EnumMap<>(CriterionCode.class);
            for (Criterion criterion : criteria) {
                FinalizationItemRow item = items.get(criterion.criterionId());
                if (item != null) {
                    scoresById.put(criterion.criterionId(), item.score());
                    authorNames.put(criterion.criterionId(), nameOfOrFallback(userNames, item.enteredBy()));
                    scoresByCode.put(criterion.code(), item.score());
                    weightsByCode.put(criterion.code(), item.weightPercent());
                }
            }
            BigDecimal total = null;
            if (scoresByCode.size() == 3) {
                try {
                    total = PublicationPolicy.calculateTotalFromSnapshot(scoresByCode, weightsByCode);
                } catch (ContractException ignored) {
                    // K_P5: snapshot lỗi trọng số/điểm -> để trống tổng, vẫn mở trang UC-055 báo kiểm tra toàn vẹn thất bại.
                    total = null;
                }
            }
            rows.add(new MatrixRow(
                    member.studentId(),
                    member.studentCode(),
                    member.fullName(),
                    member.inScope(),
                    scoresById,
                    authorNames,
                    total));
        }
        return rows;
    }

    private static List<ScoreDiff> buildDiffs(List<FinalizationItemRow> prevItems,
                                              List<FinalizationItemRow> currItems,
                                              Map<Long, StudentSummary> memberById,
                                              Map<Long, Criterion> criterionById,
                                              Map<Long, String> userNames) {
        Map<CellKey, FinalizationItemRow> prevMap = new HashMap<>();
        for (FinalizationItemRow item : prevItems) {
            prevMap.put(new CellKey(item.studentId(), item.criterionId()), item);
        }
        List<ScoreDiff> diffs = new ArrayList<>();
        for (FinalizationItemRow curr : currItems) {
            CellKey key = new CellKey(curr.studentId(), curr.criterionId());
            FinalizationItemRow prev = prevMap.get(key);
            if (prev == null || prev.score().compareTo(curr.score()) != 0
                    || !Objects.equals(prev.enteredBy(), curr.enteredBy())) {
                StudentSummary student = memberById.get(curr.studentId());
                Criterion criterion = criterionById.get(curr.criterionId());
                if (student == null || criterion == null) {
                    continue;
                }
                diffs.add(new ScoreDiff(
                        curr.studentId(),
                        student.studentCode(),
                        student.fullName(),
                        curr.criterionId(),
                        criterion.code(),
                        criterion.name(),
                        prev == null ? null : prev.score(),
                        curr.score(),
                        prev == null ? null : nameOfOrFallback(userNames, prev.enteredBy()),
                        nameOfOrFallback(userNames, curr.enteredBy())));
            }
        }
        diffs.sort(Comparator.comparing(ScoreDiff::studentCode)
                .thenComparingInt(d -> d.criterionCode().ordinal()));
        return diffs;
    }

    private Map<Long, String> loadUserNames(Set<Long> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        return accounts.getAccounts(userIds).stream()
                .collect(Collectors.toMap(AccountSummary::userId, AccountSummary::fullName, (a, b) -> a));
    }

    private static @Nullable String nameOf(Map<Long, String> userNames, @Nullable Long userId) {
        return userId == null ? null : userNames.getOrDefault(userId, "#" + userId);
    }

    private static String nameOfOrFallback(Map<Long, String> userNames, Long userId) {
        return userNames.getOrDefault(userId, "#" + userId);
    }
}
