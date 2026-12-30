package vn.edu.ptit.courseproject.assessment.grading.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.contracts.dto.AccountSummary;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.academic.contracts.dto.Criterion;
import vn.edu.ptit.courseproject.academic.contracts.dto.CriterionCode;
import vn.edu.ptit.courseproject.academic.contracts.dto.Rubric;
import vn.edu.ptit.courseproject.academic.contracts.query.AccountQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.RubricQuery;
import vn.edu.ptit.courseproject.assessment.contracts.dto.EffectiveSchedule;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.FinalizationHistoryView;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.FinalizationHistoryView.ReturnInfo;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.FinalizationHistoryView.StudentFinalizedRow;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.GradingSheetView;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.GradingSheetView.CellView;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.GradingSheetView.SheetMeta;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.GradingSheetView.StudentRow;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.GradingSheetView.SubmissionInfo;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.ScoreDiffItem;
import vn.edu.ptit.courseproject.assessment.grading.domain.GradingPolicy;
import vn.edu.ptit.courseproject.assessment.grading.domain.GradingPolicy.CellKey;
import vn.edu.ptit.courseproject.assessment.grading.infrastructure.persistence.GradingRepository;
import vn.edu.ptit.courseproject.assessment.grading.infrastructure.persistence.GradingRepository.FinalizationItemRow;
import vn.edu.ptit.courseproject.assessment.grading.infrastructure.persistence.GradingRepository.FinalizationRow;
import vn.edu.ptit.courseproject.assessment.grading.infrastructure.persistence.GradingRepository.ItemRow;
import vn.edu.ptit.courseproject.assessment.grading.infrastructure.persistence.GradingRepository.ReturnRow;
import vn.edu.ptit.courseproject.assessment.grading.infrastructure.persistence.GradingRepository.SheetRow;
import vn.edu.ptit.courseproject.assessment.milestone.domain.MilestoneEntity;
import vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence.JpaMilestoneRepository;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.persistence.SubmissionReadDao;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.registration.contracts.dto.StudentSummary;
import vn.edu.ptit.courseproject.registration.contracts.query.GroupQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

/**
 * Tổng hợp dữ liệu màn hình UI09 (/projects/{projectId}/grading):
 * bài khóa (hoặc bài dự kiến khóa), ma trận điểm, dấu rà soát, lý do trả lại và diff giữa các lần chốt.
 */
@Transactional(readOnly = true)
public class GradingViewService {

    private static final Map<CriterionCode, Integer> CRITERION_ORDER = Map.of(
            CriterionCode.PROGRESS, 1,
            CriterionCode.PRODUCT, 2,
            CriterionCode.REPORT, 3);

    private final GradingAccess access;
    private final AccountQuery accounts;
    private final ClassQuery classes;
    private final GroupQuery groups;
    private final RubricQuery rubrics;
    private final MilestoneQuery schedules;
    private final JpaMilestoneRepository milestoneRepo;
    private final SubmissionReadDao submissionReadDao;
    private final GradingRepository repository;
    private final ServerTime clock;

    public GradingViewService(GradingAccess access,
                              AccountQuery accounts,
                              ClassQuery classes,
                              GroupQuery groups,
                              RubricQuery rubrics,
                              MilestoneQuery schedules,
                              JpaMilestoneRepository milestoneRepo,
                              SubmissionReadDao submissionReadDao,
                              GradingRepository repository,
                              ServerTime clock) {
        this.access = access;
        this.accounts = accounts;
        this.classes = classes;
        this.groups = groups;
        this.rubrics = rubrics;
        this.schedules = schedules;
        this.milestoneRepo = milestoneRepo;
        this.submissionReadDao = submissionReadDao;
        this.repository = repository;
        this.clock = clock;
    }

    public GradingSheetView view(Long projectId) {
        var ctx = access.requireUi09Reader(projectId);
        var project = ctx.project();
        var classInfo = classes.getClassInfo(project.classId());
        var group = groups.getGroup(project.groupId());
        List<StudentSummary> lockedMembers = loadLockedMembers(projectId, group.lockedAt());

        List<Criterion> criteria = List.of();
        boolean rubricReady = false;
        try {
            Rubric lockedRubric = GradingPolicy.validateLockedRubric(rubrics.getLockedRubric(project.classId()));
            criteria = lockedRubric.criteria().stream()
                    .sorted(Comparator.comparingInt(c -> CRITERION_ORDER.getOrDefault(c.code(), 99)))
                    .toList();
            rubricReady = true;
        } catch (ContractException ignored) {
            rubricReady = false;
        }

        Optional<SheetRow> sheetOpt = repository.findSheetByProjectId(projectId);
        List<ItemRow> draftItems = sheetOpt.map(s -> repository.findItemsBySheetId(s.id())).orElse(List.of());
        List<FinalizationRow> finalizations = sheetOpt.map(s -> repository.findFinalizationsBySheetId(s.id())).orElse(List.of());
        List<Long> finIds = finalizations.stream().map(FinalizationRow::id).toList();
        List<FinalizationItemRow> finItems = repository.findFinalizationItemsByFinalizationIds(finIds);
        Map<Long, ReturnRow> returnsByFinId = repository.findReturnsByFinalizationIds(finIds);

        Set<Long> userIds = new HashSet<>();
        userIds.add(ctx.assignment().lecturerId());
        draftItems.forEach(item -> userIds.add(item.enteredBy()));
        finalizations.forEach(fin -> userIds.add(fin.finalizedBy()));
        finItems.forEach(item -> userIds.add(item.enteredBy()));
        returnsByFinId.values().forEach(ret -> userIds.add(ret.returnedBy()));

        // H1: Lấy EffectiveSchedule hiện hành của mốc FINAL để dùng cho cả kiểm tra chặn bắt đầu chấm lẫn hiển thị giờ đóng trước khóa.
        Optional<EffectiveSchedule> currentFinalSchedule = milestoneRepo.findByClassIdOrdered(project.classId()).stream()
                .filter(m -> m.getType() == MilestoneType.FINAL)
                .findFirst()
                .map(m -> schedules.getEffectiveSchedule(projectId, m.getId()));

        Optional<SubmissionReadDao.Version> submissionOpt = resolveSubmission(project.classId(), projectId, sheetOpt, currentFinalSchedule);
        submissionOpt.ifPresent(sub -> userIds.add(sub.authorId()));

        Map<Long, String> names = accounts.getAccounts(userIds).stream()
                .collect(Collectors.toMap(AccountSummary::userId, AccountSummary::fullName, (a, b) -> a));

        SubmissionInfo submissionInfo = buildSubmissionInfo(sheetOpt, submissionOpt, currentFinalSchedule, names);
        SheetMeta sheetMeta = sheetOpt.map(s -> new SheetMeta(
                s.id(), s.status(), s.version(), s.gradingAssignmentId(),
                s.gradingStartedAt(), s.finalEffectiveClosesAt(),
                s.finalizedAt(), s.publishedAt(),
                s.currentFinalizationId(), s.publishedFinalizationId(),
                s.reviewRequired())).orElse(null);

        Map<Long, List<FinalizationItemRow>> finItemsByFinId = finItems.stream()
                .collect(Collectors.groupingBy(FinalizationItemRow::finalizationId));
        Map<Long, Criterion> criteriaById = criteria.stream()
                .collect(Collectors.toMap(Criterion::criterionId, c -> c));
        Map<Long, StudentSummary> membersById = lockedMembers.stream()
                .collect(Collectors.toMap(StudentSummary::studentId, s -> s));

        List<FinalizationHistoryView> history = buildFinalizationHistory(
                sheetOpt.orElse(null), finalizations, finItemsByFinId, returnsByFinId,
                lockedMembers, criteria, criteriaById, membersById, names);
        FinalizationHistoryView latestFinalization = history.isEmpty() ? null : history.get(history.size() - 1);
        ReturnInfo latestReturn = findLatestReturn(history);

        Map<CellKey, FinalizationItemRow> latestFinItemMap = new HashMap<>();
        Integer latestFinSeq = null;
        if (!finalizations.isEmpty()) {
            FinalizationRow lastFin = finalizations.get(finalizations.size() - 1);
            latestFinSeq = lastFin.sequenceNo();
            for (FinalizationItemRow item : finItemsByFinId.getOrDefault(lastFin.id(), List.of())) {
                latestFinItemMap.put(new CellKey(item.studentId(), item.criterionId()), item);
            }
        }

        Map<CellKey, ItemRow> draftItemMap = new HashMap<>();
        for (ItemRow item : draftItems) {
            draftItemMap.put(new CellKey(item.studentId(), item.criterionId()), item);
        }

        boolean reviewRequired = sheetOpt.map(SheetRow::reviewRequired).orElse(false);
        Long currentAssignmentId = ctx.assignment().assignmentId();
        int enteredCellCount = 0;
        int reviewedCellCount = 0;
        int totalCellCount = lockedMembers.size() * criteria.size();

        List<StudentRow> studentRows = new ArrayList<>();
        List<ScoreDiffItem> draftDiffs = new ArrayList<>();
        for (StudentSummary member : lockedMembers) {
            Map<Long, CellView> cells = new LinkedHashMap<>();
            Map<Long, BigDecimal> scoresForTotal = new HashMap<>();
            boolean allPresent = !criteria.isEmpty();

            for (Criterion criterion : criteria) {
                CellKey key = new CellKey(member.studentId(), criterion.criterionId());
                ItemRow draft = draftItemMap.get(key);
                FinalizationItemRow prevFin = latestFinItemMap.get(key);

                BigDecimal displayScore;
                String comment = null;
                Long enteredById = null;
                String enteredByName = null;
                Long reviewedAssignmentId = null;
                boolean reviewedByCurrent = false;

                if (sheetOpt.isPresent() && sheetOpt.get().status() != GradeSheetStatus.DRAFT && prevFin != null) {
                    displayScore = prevFin.score();
                    enteredById = prevFin.enteredBy();
                    enteredByName = names.getOrDefault(prevFin.enteredBy(), "Không xác định");
                    reviewedByCurrent = true;
                } else if (draft != null) {
                    displayScore = draft.score();
                    comment = draft.comment();
                    enteredById = draft.enteredBy();
                    enteredByName = names.getOrDefault(draft.enteredBy(), "Không xác định");
                    reviewedAssignmentId = draft.reviewedAssignmentId();
                    reviewedByCurrent = !reviewRequired || currentAssignmentId.equals(reviewedAssignmentId);
                    enteredCellCount++;
                    if (reviewedByCurrent) {
                        reviewedCellCount++;
                    }
                } else {
                    displayScore = null;
                }

                if (displayScore == null) {
                    allPresent = false;
                } else {
                    scoresForTotal.put(criterion.criterionId(), displayScore);
                }

                if (sheetOpt.isPresent() && sheetOpt.get().status() == GradeSheetStatus.DRAFT && prevFin != null) {
                    BigDecimal currentDraftScore = draft == null ? null : draft.score();
                    if (currentDraftScore == null || currentDraftScore.compareTo(prevFin.score()) != 0) {
                        draftDiffs.add(new ScoreDiffItem(
                                member.studentId(),
                                member.studentCode(),
                                member.fullName(),
                                criterion.criterionId(),
                                criterion.code(),
                                criterion.name(),
                                prevFin.score(),
                                currentDraftScore,
                                names.getOrDefault(prevFin.enteredBy(), "Không xác định"),
                                draft == null ? null : names.getOrDefault(draft.enteredBy(), "Không xác định")));
                    }
                }

                cells.put(criterion.criterionId(), new CellView(
                        member.studentId(),
                        criterion.criterionId(),
                        displayScore,
                        comment,
                        enteredById,
                        enteredByName,
                        reviewedAssignmentId,
                        reviewedByCurrent,
                        prevFin == null ? null : prevFin.score(),
                        latestFinSeq));
            }

            BigDecimal total = allPresent ? GradingPolicy.calculateWeightedTotal(scoresForTotal, criteria) : null;
            studentRows.add(new StudentRow(
                    member.studentId(),
                    member.studentCode(),
                    member.fullName(),
                    member.studentId().equals(group.leaderId()),
                    member.inScope(),
                    cells,
                    total));
        }

        // Xác định quyền hiển thị các thao tác ghi.
        boolean activeWriter = !ctx.historicalReadOnly()
                && classInfo.status() == ClassStatus.ACTIVE
                && ctx.assignment().endedAt() == null
                && ctx.assignment().assignmentId().equals(project.currentAssignmentId());

        String startBlocker = null;
        boolean canStartGrading = false;
        if (sheetOpt.isEmpty() && project.status() != ProjectStatus.NOT_COMPLETED) {
            startBlocker = evaluateStartBlocker(classInfo.status(), project.status(), project.classId(),
                    projectId, rubricReady, submissionOpt.isPresent());
            canStartGrading = activeWriter && startBlocker == null;
        }

        boolean canEditDraft = activeWriter
                && project.status() == ProjectStatus.GRADING
                && sheetOpt.isPresent()
                && sheetOpt.get().status() == GradeSheetStatus.DRAFT
                && sheetOpt.get().gradingAssignmentId().equals(currentAssignmentId)
                && rubricReady;

        boolean canFinalize = canEditDraft
                && totalCellCount > 0
                && enteredCellCount == totalCellCount
                && (!reviewRequired || reviewedCellCount == totalCellCount);

        return new GradingSheetView(
                project,
                classInfo.code(),
                classInfo.status(),
                group,
                ctx.assignment(),
                names.getOrDefault(ctx.assignment().lecturerId(), "Không xác định"),
                ctx.historicalReadOnly(),
                submissionInfo,
                sheetMeta,
                criteria,
                rubricReady,
                startBlocker,
                canStartGrading,
                canEditDraft,
                canFinalize,
                studentRows,
                enteredCellCount,
                reviewedCellCount,
                totalCellCount,
                latestReturn,
                latestFinalization,
                history,
                draftDiffs);
    }

    private @Nullable String evaluateStartBlocker(ClassStatus classStatus, ProjectStatus projectStatus,
                                                  Long classId, Long projectId,
                                                  boolean rubricReady, boolean hasSubmission) {
        if (classStatus != ClassStatus.ACTIVE) {
            return "Lớp học phần không ở trạng thái Đang hoạt động.";
        }
        if (projectStatus != ProjectStatus.FINAL_SUBMITTED) {
            return "Hồ sơ chưa ở trạng thái Đã nộp cuối kỳ.";
        }
        if (!rubricReady) {
            return "Bộ tiêu chí đánh giá của lớp chưa được khóa hợp lệ.";
        }
        Optional<MilestoneEntity> finalMs = milestoneRepo.findByClassIdOrdered(classId).stream()
                .filter(m -> m.getType() == MilestoneType.FINAL)
                .findFirst();
        if (finalMs.isEmpty()) {
            return "Lớp học phần chưa có mốc nộp cuối kỳ.";
        }
        EffectiveSchedule schedule = schedules.getEffectiveSchedule(projectId, finalMs.get().getId());
        Instant now = clock.now().truncatedTo(ChronoUnit.MICROS);
        if (!now.isAfter(schedule.closesAt())) {
            return "Chưa qua thời điểm đóng nhận bài cuối kỳ hiệu lực của nhóm.";
        }
        if (!hasSubmission) {
            return "Nhóm chưa có phiên bản bài cuối kỳ hợp lệ để khóa chấm.";
        }
        return null;
    }

    private Optional<SubmissionReadDao.Version> resolveSubmission(Long classId, Long projectId,
                                                                  Optional<SheetRow> sheetOpt,
                                                                  Optional<EffectiveSchedule> currentFinalSchedule) {
        if (sheetOpt.isPresent()) {
            return submissionReadDao.version(classId, projectId, sheetOpt.get().finalSubmissionId());
        }
        if (currentFinalSchedule.isEmpty()) {
            return Optional.empty();
        }
        EffectiveSchedule schedule = currentFinalSchedule.get();
        return submissionReadDao.history(classId, projectId).stream()
                .filter(v -> v.receipt().milestoneId().equals(schedule.milestoneId()))
                .filter(v -> !v.receipt().submittedAt().isAfter(schedule.closesAt()))
                .max(Comparator.comparingInt(v -> v.receipt().version()));
    }

    private @Nullable SubmissionInfo buildSubmissionInfo(Optional<SheetRow> sheetOpt,
                                                         Optional<SubmissionReadDao.Version> submissionOpt,
                                                         Optional<EffectiveSchedule> currentFinalSchedule,
                                                         Map<Long, String> names) {
        if (submissionOpt.isEmpty()) {
            return null;
        }
        var sub = submissionOpt.get();
        Instant effectiveClose = sheetOpt.map(SheetRow::finalEffectiveClosesAt)
                .orElseGet(() -> currentFinalSchedule.map(EffectiveSchedule::closesAt).orElse(sub.closesAt()));
        return new SubmissionInfo(
                sub.receipt().submissionId(),
                sub.receipt().version(),
                sub.filename(),
                names.getOrDefault(sub.authorId(), "Không xác định"),
                sub.receipt().submittedAt(),
                sub.receipt().late(),
                effectiveClose,
                sheetOpt.isPresent());
    }

    private List<FinalizationHistoryView> buildFinalizationHistory(@Nullable SheetRow sheet,
                                                                   List<FinalizationRow> finalizations,
                                                                   Map<Long, List<FinalizationItemRow>> finItemsByFinId,
                                                                   Map<Long, ReturnRow> returnsByFinId,
                                                                   List<StudentSummary> lockedMembers,
                                                                   List<Criterion> criteria,
                                                                   Map<Long, Criterion> criteriaById,
                                                                   Map<Long, StudentSummary> membersById,
                                                                   Map<Long, String> names) {
        List<FinalizationHistoryView> result = new ArrayList<>();
        Map<CellKey, FinalizationItemRow> previousMap = Map.of();

        for (FinalizationRow fin : finalizations) {
            List<FinalizationItemRow> rows = finItemsByFinId.getOrDefault(fin.id(), List.of());
            Map<CellKey, FinalizationItemRow> currentMap = new HashMap<>();
            Map<Long, Map<Long, BigDecimal>> scoresByStudent = new HashMap<>();
            Map<Long, Map<Long, String>> authorsByStudent = new HashMap<>();
            Map<Long, BigDecimal> snapshotWeights = new HashMap<>();

            for (FinalizationItemRow item : rows) {
                CellKey key = new CellKey(item.studentId(), item.criterionId());
                currentMap.put(key, item);
                scoresByStudent.computeIfAbsent(item.studentId(), k -> new HashMap<>())
                        .put(item.criterionId(), item.score());
                authorsByStudent.computeIfAbsent(item.studentId(), k -> new HashMap<>())
                        .put(item.criterionId(), names.getOrDefault(item.enteredBy(), "Không xác định"));
                snapshotWeights.putIfAbsent(item.criterionId(), item.weightPercent());
            }

            List<Criterion> snapshotCriteria = criteria.stream()
                    .map(c -> new Criterion(c.criterionId(), c.code(), c.name(),
                            snapshotWeights.getOrDefault(c.criterionId(), c.weightPercent())))
                    .toList();

            List<StudentFinalizedRow> studentRows = new ArrayList<>();
            for (StudentSummary member : lockedMembers) {
                Map<Long, BigDecimal> sc = scoresByStudent.getOrDefault(member.studentId(), Map.of());
                Map<Long, String> au = authorsByStudent.getOrDefault(member.studentId(), Map.of());
                BigDecimal total = (!snapshotCriteria.isEmpty() && sc.size() == snapshotCriteria.size())
                        ? GradingPolicy.calculateWeightedTotal(sc, snapshotCriteria)
                        : BigDecimal.ZERO.setScale(2);
                studentRows.add(new StudentFinalizedRow(
                        member.studentId(), member.studentCode(), member.fullName(), sc, au, total));
            }

            List<ScoreDiffItem> diffs = new ArrayList<>();
            if (!previousMap.isEmpty()) {
                for (StudentSummary member : lockedMembers) {
                    for (Criterion criterion : criteria) {
                        CellKey key = new CellKey(member.studentId(), criterion.criterionId());
                        FinalizationItemRow prev = previousMap.get(key);
                        FinalizationItemRow curr = currentMap.get(key);
                        if (prev != null && curr != null && prev.score().compareTo(curr.score()) != 0) {
                            diffs.add(new ScoreDiffItem(
                                    member.studentId(), member.studentCode(), member.fullName(),
                                    criterion.criterionId(), criterion.code(), criterion.name(),
                                    prev.score(), curr.score(),
                                    names.getOrDefault(prev.enteredBy(), "Không xác định"),
                                    names.getOrDefault(curr.enteredBy(), "Không xác định")));
                        }
                    }
                }
            }

            ReturnRow ret = returnsByFinId.get(fin.id());
            ReturnInfo returnInfo = ret == null ? null : new ReturnInfo(
                    ret.returnedBy(),
                    names.getOrDefault(ret.returnedBy(), "Không xác định"),
                    ret.returnedAt(),
                    ret.reason());

            boolean isCurrent = sheet != null && fin.id().equals(sheet.currentFinalizationId());
            boolean isPublished = sheet != null && fin.id().equals(sheet.publishedFinalizationId());
            result.add(new FinalizationHistoryView(
                    fin.id(), fin.sequenceNo(), fin.finalizedBy(),
                    names.getOrDefault(fin.finalizedBy(), "Không xác định"),
                    fin.assignmentId(), fin.finalizedAt(), isCurrent, isPublished,
                    returnInfo, studentRows, diffs));
            previousMap = currentMap;
        }
        return result;
    }

    private static @Nullable ReturnInfo findLatestReturn(List<FinalizationHistoryView> history) {
        ReturnInfo latest = null;
        for (FinalizationHistoryView view : history) {
            if (view.returnInfo() != null) {
                latest = view.returnInfo();
            }
        }
        return latest;
    }

    private List<StudentSummary> loadLockedMembers(Long projectId, @Nullable Instant lockedAt) {
        if (lockedAt == null) {
            return List.of();
        }
        try {
            return groups.getLockedMembers(projectId);
        } catch (ContractException ex) {
            if (ex.code() == ErrorCode.INVALID_STATE) {
                return List.of();
            }
            throw ex;
        }
    }
}
