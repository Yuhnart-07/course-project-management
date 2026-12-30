package vn.edu.ptit.courseproject.assessment.grading.application;

import java.util.List;
import java.util.Optional;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.DraftSaveReceipt;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.FinalizationReceipt;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.GradeEntryInput;
import vn.edu.ptit.courseproject.assessment.grading.application.dto.GradingStartReceipt;
import vn.edu.ptit.courseproject.assessment.grading.domain.GradingPolicy;
import vn.edu.ptit.courseproject.assessment.grading.infrastructure.persistence.GradingRepository;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;

/**
 * Điều phối 3 nghiệp vụ ghi chấm điểm (UC-039..041) ngoài giao dịch để xử lý đối chiếu gửi lặp sau rollback.
 */
public class GradingService {

    private final GradingAccess access;
    private final GradingRepository repository;
    private final GradingStartWriter startWriter;
    private final GradingDraftWriter draftWriter;
    private final GradingFinalizeWriter finalizeWriter;

    public GradingService(GradingAccess access,
                          GradingRepository repository,
                          GradingStartWriter startWriter,
                          GradingDraftWriter draftWriter,
                          GradingFinalizeWriter finalizeWriter) {
        this.access = access;
        this.repository = repository;
        this.startWriter = startWriter;
        this.draftWriter = draftWriter;
        this.finalizeWriter = finalizeWriter;
    }

    public GradingStartReceipt beginGrading(Long projectId, Long assignmentId,
                                            Integer expectedProjectVersion, String requestKey) {
        var ctx = access.requireActiveSupervisor(projectId);
        Long validAssignmentId = GradingPolicy.validatePositiveId(assignmentId);
        Integer validVersion = GradingPolicy.validateNonNegativeVersion(expectedProjectVersion);
        String validKey = GradingPolicy.validateRequestKey(requestKey);
        String hash = GradingFingerprint.hashStart(projectId, validAssignmentId, validVersion);

        Optional<GradingStartReceipt> replayed = replayStart(
                ctx.actor().userId(), projectId, validKey, hash);
        if (replayed.isPresent()) {
            return replayed.get();
        }
        if (!ctx.assignment().assignmentId().equals(validAssignmentId)) {
            throw new ContractException(ErrorCode.VERSION_CONFLICT);
        }

        try {
            return startWriter.start(ctx.project().classId(), ctx.actor().userId(), projectId,
                    validAssignmentId, validVersion, validKey, hash);
        } catch (GradingStartWriter.ConcurrentGradingRequest race) {
            var refreshed = access.requireActiveSupervisor(projectId);
            return replayStart(refreshed.actor().userId(), projectId, validKey, hash)
                    .orElseThrow(() -> new ContractException(ErrorCode.DUPLICATE_REQUEST_CONFLICT));
        }
    }

    public DraftSaveReceipt saveDraft(Long projectId, Long assignmentId,
                                      Integer expectedSheetVersion, List<GradeEntryInput> entries) {
        var ctx = access.requireActiveSupervisor(projectId);
        Long validAssignmentId = GradingPolicy.validatePositiveId(assignmentId);
        Integer validVersion = GradingPolicy.validateNonNegativeVersion(expectedSheetVersion);
        if (!ctx.assignment().assignmentId().equals(validAssignmentId)) {
            throw new ContractException(ErrorCode.VERSION_CONFLICT);
        }
        return draftWriter.save(ctx.project().classId(), ctx.actor().userId(), projectId,
                validAssignmentId, validVersion, entries == null ? List.of() : entries);
    }

    public FinalizationReceipt finalizeGradeSheet(Long projectId, Long assignmentId,
                                                  Integer expectedProjectVersion,
                                                  Integer expectedSheetVersion,
                                                  String requestKey) {
        var ctx = access.requireActiveSupervisor(projectId);
        Long validAssignmentId = GradingPolicy.validatePositiveId(assignmentId);
        Integer validProjectVersion = GradingPolicy.validateNonNegativeVersion(expectedProjectVersion);
        Integer validSheetVersion = GradingPolicy.validateNonNegativeVersion(expectedSheetVersion);
        String validKey = GradingPolicy.validateRequestKey(requestKey);
        String hash = GradingFingerprint.hashFinalize(
                projectId, validAssignmentId, validProjectVersion, validSheetVersion);

        Optional<FinalizationReceipt> replayed = replayFinalize(
                ctx.actor().userId(), projectId, validKey, hash);
        if (replayed.isPresent()) {
            return replayed.get();
        }
        if (!ctx.assignment().assignmentId().equals(validAssignmentId)) {
            throw new ContractException(ErrorCode.VERSION_CONFLICT);
        }

        try {
            return finalizeWriter.finalizeSheet(ctx.project().classId(), ctx.actor().userId(), projectId,
                    validAssignmentId, validProjectVersion, validSheetVersion, validKey, hash);
        } catch (GradingStartWriter.ConcurrentGradingRequest race) {
            var refreshed = access.requireActiveSupervisor(projectId);
            return replayFinalize(refreshed.actor().userId(), projectId, validKey, hash)
                    .orElseThrow(() -> new ContractException(ErrorCode.DUPLICATE_REQUEST_CONFLICT));
        }
    }

    private Optional<GradingStartReceipt> replayStart(long actorId, Long projectId,
                                                      String requestKey, String requestHash) {
        var existing = repository.findRecordedRequest(
                actorId, GradingRepository.OP_BEGIN_GRADING, requestKey);
        if (existing.isEmpty()) {
            return Optional.empty();
        }
        var recorded = existing.get();
        if (!requestHash.equals(recorded.requestHash()) || recorded.resourceId() == null) {
            throw new ContractException(ErrorCode.DUPLICATE_REQUEST_CONFLICT);
        }
        var sheet = repository.findSheetById(recorded.resourceId())
                .filter(s -> projectId.equals(s.projectId()))
                .orElseThrow(() -> new ContractException(ErrorCode.DUPLICATE_REQUEST_CONFLICT));
        return Optional.of(new GradingStartReceipt(
                sheet.id(),
                sheet.projectId(),
                sheet.finalSubmissionId(),
                sheet.gradingAssignmentId(),
                sheet.version(),
                null,
                sheet.gradingStartedAt(),
                sheet.finalEffectiveClosesAt(),
                false,
                true));
    }

    private Optional<FinalizationReceipt> replayFinalize(long actorId, Long projectId,
                                                         String requestKey, String requestHash) {
        var existing = repository.findRecordedRequest(
                actorId, GradingRepository.OP_FINALIZE_GRADE, requestKey);
        if (existing.isEmpty()) {
            return Optional.empty();
        }
        var recorded = existing.get();
        if (!requestHash.equals(recorded.requestHash()) || recorded.resourceId() == null) {
            throw new ContractException(ErrorCode.DUPLICATE_REQUEST_CONFLICT);
        }
        var fin = repository.findFinalizationById(recorded.resourceId())
                .orElseThrow(() -> new ContractException(ErrorCode.DUPLICATE_REQUEST_CONFLICT));
        var sheet = repository.findSheetById(fin.gradeSheetId())
                .filter(s -> projectId.equals(s.projectId()))
                .orElseThrow(() -> new ContractException(ErrorCode.DUPLICATE_REQUEST_CONFLICT));
        return Optional.of(new FinalizationReceipt(
                fin.id(),
                sheet.id(),
                sheet.projectId(),
                fin.sequenceNo(),
                sheet.version(),
                null,
                fin.finalizedAt(),
                true));
    }
}
