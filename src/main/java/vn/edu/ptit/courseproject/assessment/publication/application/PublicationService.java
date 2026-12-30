package vn.edu.ptit.courseproject.assessment.publication.application;

import java.util.Optional;
import vn.edu.ptit.courseproject.assessment.publication.application.PublicationReturnWriter.ConcurrentPublicationRequest;
import vn.edu.ptit.courseproject.assessment.publication.application.dto.PublicationReceipt;
import vn.edu.ptit.courseproject.assessment.publication.application.dto.ReturnReceipt;
import vn.edu.ptit.courseproject.assessment.publication.domain.PublicationPolicy;
import vn.edu.ptit.courseproject.assessment.publication.infrastructure.persistence.PublicationRepository;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;

/**
 * Điều phối hai nghiệp vụ ghi trả lại ({@code UC-056}) và công bố ({@code UC-038}) ngoài giao dịch
 * để xử lý đối chiếu gửi lặp sau rollback sạch sẽ.
 */
public class PublicationService {

    private final PublicationAccess access;
    private final ProjectQuery projects;
    private final PublicationRepository repository;
    private final PublicationReturnWriter returnWriter;
    private final PublicationPublishWriter publishWriter;

    public PublicationService(PublicationAccess access,
                              ProjectQuery projects,
                              PublicationRepository repository,
                              PublicationReturnWriter returnWriter,
                              PublicationPublishWriter publishWriter) {
        this.access = access;
        this.projects = projects;
        this.repository = repository;
        this.returnWriter = returnWriter;
        this.publishWriter = publishWriter;
    }

    public ReturnReceipt returnGradeSheet(Long projectId,
                                          Long finalizationId,
                                          Integer expectedProjectVersion,
                                          Integer expectedSheetVersion,
                                          String reason,
                                          String requestKey) {
        var actor = access.requireAdmin();
        Long validProjectId = PublicationPolicy.validatePositiveId(projectId);
        Long validFinalizationId = PublicationPolicy.validatePositiveId(finalizationId);
        Integer validProjectVersion = PublicationPolicy.validateNonNegativeVersion(expectedProjectVersion);
        Integer validSheetVersion = PublicationPolicy.validateNonNegativeVersion(expectedSheetVersion);
        String normalizedReason = PublicationPolicy.validateReason(reason);
        String validKey = PublicationPolicy.validateRequestKey(requestKey);
        String hash = PublicationFingerprint.forReturn(validProjectId, validFinalizationId, normalizedReason);

        Optional<ReturnReceipt> replayed = replayReturn(actor.userId(), validProjectId, validKey, hash);
        if (replayed.isPresent()) {
            return replayed.get();
        }

        try {
            return returnWriter.execute(actor.userId(), validProjectId, validFinalizationId,
                    validProjectVersion, validSheetVersion, normalizedReason, validKey, hash);
        } catch (ConcurrentPublicationRequest race) {
            var refreshed = access.requireAdmin();
            return replayReturn(refreshed.userId(), validProjectId, validKey, hash)
                    .orElseThrow(() -> new ContractException(ErrorCode.DUPLICATE_REQUEST_CONFLICT));
        }
    }

    public PublicationReceipt publishGradeSheet(Long projectId,
                                                Long finalizationId,
                                                Long expectedAssignmentId,
                                                Integer expectedProjectVersion,
                                                Integer expectedSheetVersion,
                                                String requestKey) {
        var actor = access.requireAdmin();
        Long validProjectId = PublicationPolicy.validatePositiveId(projectId);
        Long validFinalizationId = PublicationPolicy.validatePositiveId(finalizationId);
        Long validAssignmentId = PublicationPolicy.validatePositiveId(expectedAssignmentId);
        Integer validProjectVersion = PublicationPolicy.validateNonNegativeVersion(expectedProjectVersion);
        Integer validSheetVersion = PublicationPolicy.validateNonNegativeVersion(expectedSheetVersion);
        String validKey = PublicationPolicy.validateRequestKey(requestKey);
        String hash = PublicationFingerprint.forPublish(validProjectId, validFinalizationId, validAssignmentId);

        Optional<PublicationReceipt> replayed = replayPublish(actor.userId(), validProjectId, validKey, hash);
        if (replayed.isPresent()) {
            return replayed.get();
        }

        try {
            return publishWriter.execute(actor.userId(), validProjectId, validFinalizationId,
                    validAssignmentId, validProjectVersion, validSheetVersion, validKey, hash);
        } catch (ConcurrentPublicationRequest race) {
            var refreshed = access.requireAdmin();
            return replayPublish(refreshed.userId(), validProjectId, validKey, hash)
                    .orElseThrow(() -> new ContractException(ErrorCode.DUPLICATE_REQUEST_CONFLICT));
        }
    }

    private Optional<ReturnReceipt> replayReturn(long actorId, Long projectId,
                                                 String requestKey, String requestHash) {
        var existing = repository.findRecordedRequest(actorId, PublicationRepository.OP_RETURN_GRADE, requestKey);
        if (existing.isEmpty()) {
            return Optional.empty();
        }
        var recorded = existing.get();
        if (!requestHash.equals(recorded.requestHash()) || recorded.resourceId() == null) {
            throw new ContractException(ErrorCode.DUPLICATE_REQUEST_CONFLICT);
        }
        var fin = repository.findFinalizationById(recorded.resourceId())
                .orElseThrow(() -> new ContractException(ErrorCode.DUPLICATE_REQUEST_CONFLICT));
        var sheet = repository.findSheetByProjectId(projectId)
                .filter(s -> fin.gradeSheetId().equals(s.id()))
                .orElseThrow(() -> new ContractException(ErrorCode.DUPLICATE_REQUEST_CONFLICT));
        var ret = repository.findReturnsByFinalizationIds(java.util.List.of(fin.id())).get(fin.id());
        if (ret == null) {
            throw new ContractException(ErrorCode.DUPLICATE_REQUEST_CONFLICT);
        }
        int currentProjectVersion = projects.getProject(projectId).version();
        return Optional.of(new ReturnReceipt(
                projectId,
                sheet.id(),
                fin.id(),
                fin.sequenceNo(),
                sheet.version(),
                currentProjectVersion,
                ret.reason(),
                ret.returnedAt(),
                true));
    }

    private Optional<PublicationReceipt> replayPublish(long actorId, Long projectId,
                                                       String requestKey, String requestHash) {
        var existing = repository.findRecordedRequest(actorId, PublicationRepository.OP_PUBLISH_GRADE, requestKey);
        if (existing.isEmpty()) {
            return Optional.empty();
        }
        var recorded = existing.get();
        if (!requestHash.equals(recorded.requestHash()) || recorded.resourceId() == null) {
            throw new ContractException(ErrorCode.DUPLICATE_REQUEST_CONFLICT);
        }
        var fin = repository.findFinalizationById(recorded.resourceId())
                .orElseThrow(() -> new ContractException(ErrorCode.DUPLICATE_REQUEST_CONFLICT));
        var sheet = repository.findSheetByProjectId(projectId)
                .filter(s -> fin.gradeSheetId().equals(s.id()))
                .orElseThrow(() -> new ContractException(ErrorCode.DUPLICATE_REQUEST_CONFLICT));
        if (sheet.publishedAt() == null) {
            throw new ContractException(ErrorCode.DUPLICATE_REQUEST_CONFLICT);
        }
        int studentCount = (int) repository.findFinalizationItemsByFinalizationIds(java.util.List.of(fin.id()))
                .stream()
                .map(PublicationRepository.FinalizationItemRow::studentId)
                .distinct()
                .count();
        int currentProjectVersion = projects.getProject(projectId).version();
        return Optional.of(new PublicationReceipt(
                projectId,
                sheet.id(),
                fin.id(),
                fin.sequenceNo(),
                sheet.version(),
                currentProjectVersion,
                fin.assignmentId(),
                studentCount,
                sheet.publishedAt(),
                true));
    }
}
