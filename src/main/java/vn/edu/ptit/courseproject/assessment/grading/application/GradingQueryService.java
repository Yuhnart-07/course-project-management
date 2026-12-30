package vn.edu.ptit.courseproject.assessment.grading.application;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradingContext;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradingStatus;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradingSummary;
import vn.edu.ptit.courseproject.assessment.contracts.query.GradingQuery;
import vn.edu.ptit.courseproject.assessment.grading.infrastructure.persistence.GradingRepository;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.pagination.ReportFilter;

/**
 * Triển khai {@link GradingQuery} (tuyệt đối không trả điểm nháp chi tiết · §3.3, §3.14–3.16).
 */
@Transactional(readOnly = true)
public class GradingQueryService implements GradingQuery {

    private final GradingAccess access;
    private final ClassQuery classes;
    private final GradingRepository repository;
    private final @Nullable GradingProjectScope scope;

    public GradingQueryService(GradingAccess access,
                               ClassQuery classes,
                               GradingRepository repository,
                               @Nullable GradingProjectScope scope) {
        this.access = access;
        this.classes = classes;
        this.repository = repository;
        this.scope = scope;
    }

    @Override
    public GradingStatus getGradingStatus(Long projectId) {
        access.requireStatusReader(projectId);
        return repository.findSheetByProjectId(projectId)
                .map(sheet -> new GradingStatus(
                        projectId,
                        sheet.status(),
                        sheet.gradingStartedAt(),
                        sheet.publishedAt()))
                .orElseGet(() -> new GradingStatus(projectId, null, null, null));
    }

    @Override
    public GradingSummary getClassGradingSummary(Long classId, ReportFilter filter) {
        var actor = access.requireAccount();
        if (actor.userType() == UserType.STUDENT) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        classes.getClassInfo(classId);
        if (scope == null) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        List<GradingProjectScope.Entry> allowed = scope.visibleProjects(classId, actor);
        if (!access.monitorsClass(actor, classId) && allowed.isEmpty()) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }

        GradeSheetStatus sheetStatusFilter = parseSheetStatus(filter == null ? null : filter.status());
        Long assignmentFilter = filter == null ? null : filter.assignmentId();
        if (assignmentFilter != null
                && allowed.stream().noneMatch(row -> Objects.equals(row.assignmentId(), assignmentFilter))) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }

        List<GradingProjectScope.Entry> filteredProjects = allowed.stream()
                .filter(row -> assignmentFilter == null || assignmentFilter.equals(row.assignmentId()))
                .toList();
        List<Long> projectIds = filteredProjects.stream()
                .map(GradingProjectScope.Entry::projectId)
                .distinct()
                .toList();

        Map<GradeSheetStatus, Long> rawCounts = repository.countSheetsByStatus(projectIds);
        Map<GradeSheetStatus, Long> counts = new EnumMap<>(GradeSheetStatus.class);
        for (GradeSheetStatus s : GradeSheetStatus.values()) {
            counts.put(s, sheetStatusFilter == null || sheetStatusFilter == s ? rawCounts.getOrDefault(s, 0L) : 0L);
        }

        List<Long> finalSubmittedIds = filteredProjects.stream()
                .filter(row -> row.status() == ProjectStatus.FINAL_SUBMITTED)
                .map(GradingProjectScope.Entry::projectId)
                .distinct()
                .toList();
        long waitingForGrading = sheetStatusFilter == null
                ? finalSubmittedIds.size() - repository.countProjectsWithSheet(finalSubmittedIds)
                : 0L;
        long waitingForPublication = counts.getOrDefault(GradeSheetStatus.FINALIZED, 0L);

        return new GradingSummary(counts, Math.max(0L, waitingForGrading), waitingForPublication);
    }

    @Override
    public GradingContext getGradingAssignmentContext(Long projectId) {
        access.requireAssignmentContextReader(projectId);
        var sheet = repository.findSheetByProjectId(projectId)
                .orElseThrow(() -> new ContractException(ErrorCode.INVALID_STATE));
        return new GradingContext(
                sheet.id(),
                sheet.version(),
                sheet.gradingAssignmentId(),
                sheet.finalSubmissionId(),
                sheet.status(),
                sheet.reviewRequired());
    }

    private static @Nullable GradeSheetStatus parseSheetStatus(@Nullable String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return GradeSheetStatus.valueOf(value.trim());
        } catch (IllegalArgumentException ex) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
    }
}
