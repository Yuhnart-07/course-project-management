package vn.edu.ptit.courseproject.assessment.publication.application;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.contracts.dto.AccountSummary;
import vn.edu.ptit.courseproject.academic.contracts.dto.Criterion;
import vn.edu.ptit.courseproject.academic.contracts.dto.CriterionCode;
import vn.edu.ptit.courseproject.academic.contracts.dto.Rubric;
import vn.edu.ptit.courseproject.academic.contracts.query.RubricQuery;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus;
import vn.edu.ptit.courseproject.assessment.contracts.dto.PersonalResult;
import vn.edu.ptit.courseproject.assessment.contracts.dto.PublishedRow;
import vn.edu.ptit.courseproject.assessment.contracts.dto.PublishedSummary;
import vn.edu.ptit.courseproject.assessment.contracts.query.PublishedResultQuery;
import vn.edu.ptit.courseproject.assessment.grading.domain.GradingPolicy;
import vn.edu.ptit.courseproject.assessment.publication.application.PublicationAccess.ClassQueryContext;
import vn.edu.ptit.courseproject.assessment.publication.application.PublicationProjectScope.ProjectEntry;
import vn.edu.ptit.courseproject.assessment.publication.domain.PublicationPolicy;
import vn.edu.ptit.courseproject.assessment.publication.infrastructure.persistence.PublicationRepository;
import vn.edu.ptit.courseproject.assessment.publication.infrastructure.persistence.PublicationRepository.FinalizationItemRow;
import vn.edu.ptit.courseproject.assessment.publication.infrastructure.persistence.PublicationRepository.SheetRow;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectContext;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.registration.contracts.dto.StudentSummary;
import vn.edu.ptit.courseproject.registration.contracts.query.GroupQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.pagination.PageRequest;
import vn.edu.ptit.courseproject.shared.pagination.PageResult;
import vn.edu.ptit.courseproject.shared.pagination.ReportFilter;

/**
 * Triển khai {@link PublishedResultQuery} (UC-042, UC-044, UC-046, UC-053, UC-054, UC-068 · §3.3, §3.14, §3.16).
 * Chỉ đọc duy nhất {@code grade_finalization_items} của {@code published_finalization_id}, không bao giờ chạm điểm nháp.
 */
@Transactional(readOnly = true)
public class PublishedResultQueryService implements PublishedResultQuery {

    private final PublicationAccess access;
    private final ProjectQuery projects;
    private final GroupQuery groups;
    private final RubricQuery rubrics;
    private final PublicationRepository repository;
    private final @Nullable PublicationProjectScope scope;

    public PublishedResultQueryService(PublicationAccess access,
                                       ProjectQuery projects,
                                       GroupQuery groups,
                                       RubricQuery rubrics,
                                       PublicationRepository repository,
                                       @Nullable PublicationProjectScope scope) {
        this.access = access;
        this.projects = projects;
        this.groups = groups;
        this.rubrics = rubrics;
        this.repository = repository;
        this.scope = scope;
    }

    @Override
    public Optional<PersonalResult> getPersonalResult(Long projectId) {
        AccountSummary actor = access.requireStudentPersonalReader(projectId);
        ProjectContext project = projects.getProject(projectId);
        if (project.status() != ProjectStatus.COMPLETED) {
            return Optional.empty();
        }
        Optional<SheetRow> sheetOpt = repository.findSheetByProjectId(projectId);
        if (sheetOpt.isEmpty()) {
            return Optional.empty();
        }
        SheetRow sheet = sheetOpt.get();
        if (sheet.status() != GradeSheetStatus.PUBLISHED
                || sheet.publishedFinalizationId() == null
                || sheet.publishedAt() == null) {
            return Optional.empty();
        }

        Rubric rubric = GradingPolicy.validateLockedRubric(rubrics.getLockedRubric(project.classId()));
        Map<Long, CriterionCode> codeByCriterionId = rubric.criteria().stream()
                .collect(Collectors.toMap(Criterion::criterionId, Criterion::code));

        List<FinalizationItemRow> items = repository.findFinalizationItemsForStudent(
                sheet.publishedFinalizationId(), actor.userId());
        if (items.isEmpty()) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }

        Map<CriterionCode, BigDecimal> scores = new EnumMap<>(CriterionCode.class);
        Map<CriterionCode, BigDecimal> weights = new EnumMap<>(CriterionCode.class);
        for (FinalizationItemRow item : items) {
            CriterionCode code = codeByCriterionId.get(item.criterionId());
            if (code == null) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
            scores.put(code, item.score());
            weights.put(code, item.weightPercent());
        }
        BigDecimal total = PublicationPolicy.calculateTotalFromSnapshot(scores, weights);
        return Optional.of(new PersonalResult(
                projectId,
                sheet.publishedFinalizationId(),
                scores,
                weights,
                total,
                sheet.publishedAt()));
    }

    @Override
    public PageResult<PublishedRow> searchPublishedResults(Long classId, ReportFilter filter, PageRequest page) {
        ClassQueryContext ctx = access.requireClassPublishedReader(classId, scope);
        return queryPage(classId, ctx, filter, page);
    }

    @Override
    public PageResult<PublishedRow> getPublishedResultsForExport(Long classId, ReportFilter filter, PageRequest page) {
        ClassQueryContext ctx = access.requireClassExportReader(classId, scope);
        return queryPage(classId, ctx, filter, page);
    }

    @Override
    public PublishedSummary getPublishedResultSummary(Long classId, ReportFilter filter) {
        ClassQueryContext ctx = access.requireClassPublishedReader(classId, scope);
        List<PublishedRow> rows = loadFilteredPublishedRows(classId, ctx, filter);
        return PublicationPolicy.computePublishedSummary(rows);
    }

    private PageResult<PublishedRow> queryPage(Long classId,
                                               ClassQueryContext ctx,
                                               @Nullable ReportFilter filter,
                                               PageRequest page) {
        if (page == null) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        page.validateSort(PublicationPolicy.ALLOWED_PUBLISHED_SORTS);

        List<PublishedRow> allRows = loadFilteredPublishedRows(classId, ctx, filter);
        allRows.sort(buildComparator(page.sortBy(), page.descending()));

        long offsetLong = (long) page.page() * (long) page.size();
        if (offsetLong >= allRows.size()) {
            return new PageResult<>(List.of(), allRows.size());
        }
        int fromIndex = (int) offsetLong;
        int toIndex = (int) Math.min(allRows.size(), offsetLong + page.size());
        return new PageResult<>(allRows.subList(fromIndex, toIndex), allRows.size());
    }

    private List<PublishedRow> loadFilteredPublishedRows(Long classId,
                                                         ClassQueryContext ctx,
                                                         @Nullable ReportFilter filter) {
        PublicationPolicy.validatePublishedFilterStatus(filter == null ? null : filter.status());
        Long assignmentFilter = filter == null ? null : filter.assignmentId();
        List<ProjectEntry> visible = ctx.visibleProjects();

        if (assignmentFilter != null
                && visible.stream().noneMatch(entry -> Objects.equals(entry.assignmentId(), assignmentFilter))) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }

        Long milestone = filter == null ? null : filter.milestoneId();
        if (milestone != null) {
            String type = repository.milestoneType(classId, milestone)
                    .orElseThrow(() -> new ContractException(ErrorCode.ACCESS_DENIED));
            if (!"FINAL".equals(type)) throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        List<Long> completedProjectIds = visible.stream()
                .filter(entry -> entry.status() == ProjectStatus.COMPLETED)
                .filter(entry -> assignmentFilter == null || assignmentFilter.equals(entry.assignmentId()))
                .map(ProjectEntry::projectId)
                .distinct()
                .toList();
        if (completedProjectIds.isEmpty()) {
            return new ArrayList<>();
        }

        List<SheetRow> publishedSheets = repository.findPublishedSheetsByProjectIds(completedProjectIds, milestone);
        if (publishedSheets.isEmpty()) {
            return new ArrayList<>();
        }

        List<Long> finalizationIds = publishedSheets.stream()
                .map(SheetRow::publishedFinalizationId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        List<Long> publishedProjectIds = publishedSheets.stream()
                .map(SheetRow::projectId)
                .distinct()
                .toList();

        List<FinalizationItemRow> allItems = repository.findFinalizationItemsByFinalizationIds(finalizationIds);
        Map<Long, Map<Long, List<FinalizationItemRow>>> itemsByFinAndStudent = new HashMap<>();
        for (FinalizationItemRow item : allItems) {
            itemsByFinAndStudent
                    .computeIfAbsent(item.finalizationId(), k -> new LinkedHashMap<>())
                    .computeIfAbsent(item.studentId(), k -> new ArrayList<>())
                    .add(item);
        }

        // The class rubric is immutable. Historical supervisors can read codes only.
        Map<Long, CriterionCode> codeByCriterionId = ctx.monitorsClass()
                ? GradingPolicy.validateLockedRubric(rubrics.getLockedRubric(classId)).criteria().stream()
                        .collect(Collectors.toMap(Criterion::criterionId, Criterion::code))
                : rubrics.getPublishedCriterionCodes(classId, publishedProjectIds.get(0));

        Map<Long, StudentSummary> studentById = new HashMap<>();
        if (scope != null) {
            studentById.putAll(scope.resolveStudents(classId, publishedProjectIds, ctx.actor()));
        }

        List<PublishedRow> rows = new ArrayList<>();
        for (SheetRow sheet : publishedSheets) {
            Long finId = sheet.publishedFinalizationId();
            if (finId == null || sheet.publishedAt() == null) {
                continue;
            }
            Map<Long, List<FinalizationItemRow>> byStudent = itemsByFinAndStudent.getOrDefault(finId, Map.of());
            boolean missingAnyStudent = byStudent.keySet().stream().anyMatch(sid -> !studentById.containsKey(sid));
            if (missingAnyStudent) {
                for (StudentSummary member : groups.getLockedMembers(sheet.projectId())) {
                    studentById.putIfAbsent(member.studentId(), member);
                }
            }
            for (var entry : byStudent.entrySet()) {
                Long studentId = entry.getKey();
                StudentSummary student = studentById.get(studentId);
                if (student == null) {
                    throw new ContractException(ErrorCode.INVALID_STATE);
                }
                Map<CriterionCode, BigDecimal> scores = new EnumMap<>(CriterionCode.class);
                Map<CriterionCode, BigDecimal> weights = new EnumMap<>(CriterionCode.class);
                for (FinalizationItemRow item : entry.getValue()) {
                    CriterionCode code = codeByCriterionId.get(item.criterionId());
                    if (code == null) {
                        throw new ContractException(ErrorCode.INVALID_STATE);
                    }
                    scores.put(code, item.score());
                    weights.put(code, item.weightPercent());
                }
                BigDecimal total = PublicationPolicy.calculateTotalFromSnapshot(scores, weights);
                rows.add(new PublishedRow(
                        sheet.projectId(),
                        classId,
                        student.studentId(),
                        student.studentCode(),
                        student.fullName(),
                        scores,
                        weights,
                        total,
                        finId,
                        sheet.publishedAt()));
            }
        }
        return rows;
    }

    private static Comparator<PublishedRow> buildComparator(@Nullable String sortBy, boolean descending) {
        Comparator<PublishedRow> tieBreaker = Comparator
                .comparing(PublishedRow::studentCode)
                .thenComparing(PublishedRow::projectId)
                .thenComparing(PublishedRow::studentId);
        if (sortBy == null) {
            return tieBreaker;
        }
        Comparator<PublishedRow> primary = switch (sortBy) {
            case "studentCode" -> Comparator.comparing(PublishedRow::studentCode);
            case "fullName" -> Comparator.comparing(PublishedRow::fullName);
            case "total" -> Comparator.comparing(PublishedRow::total);
            case "publishedAt" -> Comparator.comparing(PublishedRow::publishedAt);
            case "projectId" -> Comparator.comparing(PublishedRow::projectId);
            default -> throw new ContractException(ErrorCode.VALIDATION_FAILED);
        };
        if (descending) {
            primary = primary.reversed();
        }
        return primary.thenComparing(tieBreaker);
    }
}
