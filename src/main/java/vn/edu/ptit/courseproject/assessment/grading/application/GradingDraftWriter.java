package vn.edu.ptit.courseproject.assessment.grading.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.contracts.command.AuditLogWriter;
import vn.edu.ptit.courseproject.academic.contracts.dto.AuditEvent;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassState;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassStatus;
import vn.edu.ptit.courseproject.academic.contracts.dto.Criterion;
import vn.edu.ptit.courseproject.academic.contracts.dto.Rubric;
import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.RubricQuery;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.DraftSaveReceipt;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.GradeEntryInput;
import vn.edu.ptit.courseproject.assessment.grading.domain.GradingPolicy;
import vn.edu.ptit.courseproject.assessment.grading.domain.GradingPolicy.CellKey;
import vn.edu.ptit.courseproject.assessment.grading.infrastructure.persistence.GradingRepository;
import vn.edu.ptit.courseproject.assessment.grading.infrastructure.persistence.GradingRepository.ItemRow;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.registration.contracts.dto.StudentSummary;
import vn.edu.ptit.courseproject.registration.contracts.query.GroupQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

/**
 * Giao dịch lưu nháp điểm từng phần và xác nhận/điều chỉnh rà soát bàn giao (UC-040 · G1 · §3.9, §3.12, §16.9).
 */
public class GradingDraftWriter {

    private final GradingAccess access;
    private final ClassQuery classes;
    private final GroupQuery groups;
    private final RubricQuery rubrics;
    private final GradingRepository repository;
    private final AuditLogWriter audit;
    private final ServerTime clock;

    public GradingDraftWriter(GradingAccess access,
                              ClassQuery classes,
                              GroupQuery groups,
                              RubricQuery rubrics,
                              GradingRepository repository,
                              AuditLogWriter audit,
                              ServerTime clock) {
        this.access = access;
        this.classes = classes;
        this.groups = groups;
        this.rubrics = rubrics;
        this.repository = repository;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public DraftSaveReceipt save(Long classId, Long actorId, Long projectId,
                                 Long assignmentId, Integer expectedSheetVersion,
                                 List<GradeEntryInput> entries) {
        ClassState classState = classes.getClassState(classId);
        var ctx = access.requireActiveSupervisor(projectId);
        if (!classId.equals(ctx.project().classId()) || !actorId.equals(ctx.actor().userId())) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        if (classState.status() != ClassStatus.ACTIVE || ctx.project().status() != ProjectStatus.GRADING) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        if (!ctx.assignment().assignmentId().equals(assignmentId)) {
            throw new ContractException(ErrorCode.VERSION_CONFLICT);
        }

        var sheet = repository.lockSheetByProjectId(projectId)
                .orElseThrow(() -> new ContractException(ErrorCode.INVALID_STATE));
        if (sheet.status() != GradeSheetStatus.DRAFT) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        if (!sheet.gradingAssignmentId().equals(assignmentId)
                || !sheet.version().equals(expectedSheetVersion)) {
            throw new ContractException(ErrorCode.VERSION_CONFLICT);
        }

        List<StudentSummary> lockedMembers = groups.getLockedMembers(projectId);
        Rubric lockedRubric = GradingPolicy.validateLockedRubric(rubrics.getLockedRubric(classId));
        Set<Long> memberIds = lockedMembers.stream()
                .map(StudentSummary::studentId)
                .collect(Collectors.toSet());
        Set<Long> criterionIds = lockedRubric.criteria().stream()
                .map(Criterion::criterionId)
                .collect(Collectors.toSet());

        // Kiểm tra trùng ô và cặp hợp lệ trước khi ghi.
        Set<CellKey> seenKeys = new HashSet<>();
        for (GradeEntryInput entry : entries) {
            Long sid = GradingPolicy.validatePositiveId(entry.studentId());
            Long cid = GradingPolicy.validatePositiveId(entry.criterionId());
            if (!memberIds.contains(sid) || !criterionIds.contains(cid)) {
                throw new ContractException(ErrorCode.VALIDATION_FAILED);
            }
            if (!seenKeys.add(new CellKey(sid, cid))) {
                throw new ContractException(ErrorCode.VALIDATION_FAILED);
            }
        }

        Map<CellKey, ItemRow> existingByKey = new HashMap<>();
        for (ItemRow row : repository.findItemsBySheetId(sheet.id())) {
            existingByKey.put(new CellKey(row.studentId(), row.criterionId()), row);
        }

        Instant now = clock.now().truncatedTo(ChronoUnit.MICROS);
        int savedCount = 0;
        int deletedCount = 0;
        int confirmedReviewCount = 0;
        boolean reviewRequired = sheet.reviewRequired();

        for (GradeEntryInput entry : entries) {
            CellKey key = new CellKey(entry.studentId(), entry.criterionId());
            ItemRow existing = existingByKey.get(key);
            String rawScore = entry.scoreText() == null ? "" : entry.scoreText().trim();
            String comment = GradingPolicy.normalizeComment(entry.comment());

            if (rawScore.isEmpty()) {
                if (existing == null) {
                    continue;
                }
                if (reviewRequired) {
                    // G1: Khi tiếp nhận giữa giai đoạn chấm, cấm xóa trắng điểm cũ đã nhập (§3.9).
                    throw new ContractException(ErrorCode.VALIDATION_FAILED);
                }
                repository.deleteItem(sheet.id(), key.studentId(), key.criterionId());
                deletedCount++;
                continue;
            }

            BigDecimal newScore = GradingPolicy.parseScore(rawScore);
            if (existing == null) {
                Long reviewedBy = reviewRequired ? assignmentId : null;
                repository.insertItem(sheet.id(), key.studentId(), key.criterionId(),
                        newScore, comment, actorId, reviewedBy, now);
                savedCount++;
                if (reviewRequired) {
                    confirmedReviewCount++;
                }
            } else if (newScore.compareTo(existing.score()) != 0) {
                // Điểm được điều chỉnh -> cập nhật người nhập mới; nếu đang rà soát thì đánh dấu đã rà soát.
                Long reviewedBy = reviewRequired ? assignmentId : existing.reviewedAssignmentId();
                repository.updateItemWithNewScore(sheet.id(), key.studentId(), key.criterionId(),
                        newScore, comment, actorId, reviewedBy, now);
                savedCount++;
                if (reviewRequired) {
                    confirmedReviewCount++;
                }
            } else {
                // Giữ nguyên giá trị điểm cũ -> giữ nguyên entered_by gốc.
                // H5: Khi bảng còn DRAFT và review_required, cho phép xác nhận hoặc bỏ xác nhận rà soát.
                Long reviewedBy = existing.reviewedAssignmentId();
                if (reviewRequired) {
                    if (entry.confirmedReview()) {
                        reviewedBy = assignmentId;
                        confirmedReviewCount++;
                    } else if (assignmentId.equals(existing.reviewedAssignmentId())) {
                        reviewedBy = null;
                    }
                }
                repository.updateItemKeepAuthor(sheet.id(), key.studentId(), key.criterionId(),
                        comment, reviewedBy, now);
                savedCount++;
            }
        }

        repository.bumpSheetVersion(sheet.id(), now);
        int newVersion = sheet.version() + 1;

        audit.record(new AuditEvent(
                "SAVE_GRADE_DRAFT",
                "GRADE_SHEET",
                sheet.id(),
                GradeSheetStatus.DRAFT.name(),
                GradeSheetStatus.DRAFT.name(),
                null,
                "{\"projectId\":%d,\"assignmentId\":%d,\"version\":%d,\"saved\":%d,\"deleted\":%d,\"confirmedReview\":%d}"
                        .formatted(projectId, assignmentId, newVersion, savedCount, deletedCount, confirmedReviewCount)));

        return new DraftSaveReceipt(sheet.id(), projectId, newVersion,
                savedCount, deletedCount, confirmedReviewCount, now);
    }
}
