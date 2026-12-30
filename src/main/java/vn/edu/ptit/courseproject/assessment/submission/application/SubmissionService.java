package vn.edu.ptit.courseproject.assessment.submission.application;

import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery;
import vn.edu.ptit.courseproject.assessment.submission.application.dto.SubmissionInput;
import vn.edu.ptit.courseproject.assessment.submission.application.dto.SubmissionReceipt;
import vn.edu.ptit.courseproject.assessment.submission.domain.SubmissionPolicy;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.persistence.SubmissionRepository;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.persistence.SubmissionRepository.RecordedRequest;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.storage.LocalSubmissionStorage;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.storage.LocalSubmissionStorage.StagedFile;
import vn.edu.ptit.courseproject.assessment.submission.infrastructure.storage.SubmissionPublication.Request;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;

public class SubmissionService {
    private static final String OPERATION = "SUBMIT";
    private final SubmissionAccess access;
    private final MilestoneQuery schedules;
    private final SubmissionRepository repository;
    private final ObjectProvider<LocalSubmissionStorage> stores;
    private final SubmissionWriter writer;

    public SubmissionService(SubmissionAccess access, MilestoneQuery schedules, SubmissionRepository repository,
            ObjectProvider<LocalSubmissionStorage> stores, SubmissionWriter writer) {
        this.access = access;
        this.schedules = schedules;
        this.repository = repository;
        this.stores = stores;
        this.writer = writer;
    }

    public boolean isAvailable() {
        return writer.isAvailable();
    }

    @Transactional(propagation = Propagation.NEVER)
    public SubmissionReceipt submit(SubmissionInput input, InputStream source) {
        StagedFile staged = null;
        try {
            vn.edu.ptit.courseproject.registration.contracts.dto.ProjectContext project;
            Request request;
            try (source) {
                project = access.requireMember(input.projectId());
                if (!isAvailable()) {
                    throw new ContractException(ErrorCode.INVALID_STATE);
                }
                SubmissionPolicy.validate(input);
                schedules.getEffectiveSchedule(input.projectId(), input.milestoneId());
                long actor = access.requireAccount().userId();
                var recorded = repository.request(actor, OPERATION, input.requestKey());
                if (recorded.isPresent()) {
                    request = new Request(actor, OPERATION, input.requestKey(),
                            SubmissionFingerprint.of(input, SubmissionFingerprint.checksum(source)));
                    return replay(input, request, recorded.get());
                }
                if (!input.requestKey().startsWith("v2.")) {
                    throw new ContractException(ErrorCode.VERSION_CONFLICT);
                }
                staged = stores.getObject().stage(source, input.originalFilename(), input.declaredType());
                request = new Request(actor, OPERATION, input.requestKey(),
                        SubmissionFingerprint.of(input, staged.metadata().checksumSha256()));
            }
            try {
                return writer.write(input, project.classId(), request, staged);
            } catch (SubmissionWriter.ConcurrentRequest conflict) {
                return resolve(input, request, ErrorCode.VERSION_CONFLICT);
            } catch (TransactionException uncertain) {
                return resolve(input, request, ErrorCode.FILE_STORAGE_FAILED);
            }
        } catch (IOException failure) {
            throw new ContractException(ErrorCode.FILE_STORAGE_FAILED);
        } finally {
            if (staged != null) {
                staged.close();
            }
        }
    }

    private SubmissionReceipt resolve(SubmissionInput input, Request request, ErrorCode whenMissing) {
        access.requireMember(input.projectId());
        return repository.request(request.actor(), request.operation(), request.idempotencyKey())
                .map(row -> replay(input, request, row))
                .orElseThrow(() -> new ContractException(whenMissing));
    }

    private SubmissionReceipt replay(SubmissionInput input, Request request, RecordedRequest row) {
        access.requireMember(input.projectId());
        if (!row.hash().equals(request.requestHash())) {
            throw new ContractException(ErrorCode.DUPLICATE_REQUEST_CONFLICT);
        }
        var receipt = row.receipt();
        if (receipt == null || receipt.version() != (long) input.milestoneVersion() + 1
                || !Objects.equals(row.filename(), input.originalFilename())
                || !Objects.equals(row.description(), input.description())
                || !Objects.equals(row.url(), input.repositoryUrl())
                || !SubmissionFingerprint.of(input, row.checksum()).equals(row.hash()) || !Objects.equals(row.author(), request.actor())
                || !receipt.projectId().equals(input.projectId()) || !receipt.milestoneId().equals(input.milestoneId())) {
            throw new ContractException(ErrorCode.FILE_STORAGE_FAILED);
        }
        stores.getObject().verify(row.storageKey(), row.size(), row.checksum());
        return receipt;
    }
}
