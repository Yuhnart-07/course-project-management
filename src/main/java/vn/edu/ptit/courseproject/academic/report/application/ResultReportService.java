package vn.edu.ptit.courseproject.academic.report.application;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.jspecify.annotations.NullMarked;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.audit.application.DatabaseAuditLogWriter;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.authentication.domain.AuthAccountRepository;
import vn.edu.ptit.courseproject.academic.contracts.dto.AuditEvent;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassRepository;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassSummary;
import vn.edu.ptit.courseproject.academic.lecturer.domain.LecturerAllocationRepository;
import vn.edu.ptit.courseproject.academic.report.domain.PublishedResultCsvExporter;
import vn.edu.ptit.courseproject.assessment.contracts.dto.PersonalResult;
import vn.edu.ptit.courseproject.assessment.contracts.dto.PublishedRow;
import vn.edu.ptit.courseproject.assessment.contracts.query.PublishedResultQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.GroupQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.pagination.PageRequest;
import vn.edu.ptit.courseproject.shared.pagination.PageResult;
import vn.edu.ptit.courseproject.shared.pagination.ReportFilter;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;

@NullMarked
@Service
@Conditional(AcademicDatabaseCondition.class)
public class ResultReportService {
    private static final int EXPORT_PAGE_SIZE = 200;

    private final CourseClassRepository classRepository;
    private final LecturerAllocationRepository lecturerRepository;
    private final AuthAccountRepository authAccountRepository;
    private final CurrentUser currentUser;
    private final DatabaseAuditLogWriter auditLogWriter;
    private final ObjectProvider<PublishedResultQuery> publishedResultQueryProvider;
    private final ObjectProvider<GroupQuery> groupQueryProvider;

    public ResultReportService(
            CourseClassRepository classRepository,
            LecturerAllocationRepository lecturerRepository,
            AuthAccountRepository authAccountRepository,
            CurrentUser currentUser,
            DatabaseAuditLogWriter auditLogWriter,
            ObjectProvider<PublishedResultQuery> publishedResultQueryProvider,
            ObjectProvider<GroupQuery> groupQueryProvider) {
        this.classRepository = Objects.requireNonNull(classRepository, "classRepository");
        this.lecturerRepository = Objects.requireNonNull(lecturerRepository, "lecturerRepository");
        this.authAccountRepository = Objects.requireNonNull(authAccountRepository, "authAccountRepository");
        this.currentUser = Objects.requireNonNull(currentUser, "currentUser");
        this.auditLogWriter = Objects.requireNonNull(auditLogWriter, "auditLogWriter");
        this.publishedResultQueryProvider = Objects.requireNonNull(publishedResultQueryProvider, "publishedResultQueryProvider");
        this.groupQueryProvider = Objects.requireNonNull(groupQueryProvider, "groupQueryProvider");
    }

    @Transactional(readOnly = true)
    public AccountRecord requireActiveAccount() {
        Long userId = currentUser.requireUserId();
        AccountRecord account = authAccountRepository.findByUserId(userId)
                .orElseThrow(() -> new ContractException(ErrorCode.ACCESS_DENIED));
        if (!account.enabled() || account.mustChangePassword()) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        return account;
    }

    @Transactional(readOnly = true)
    public List<CourseClassSummary> listReportClasses(AccountRecord actor) {
        if (actor.userType() == UserType.ADMIN) {
            return classRepository.findPage(null, 200, 0);
        }
        if (actor.userType() == UserType.LECTURER) {
            return classRepository.findByLecturerId(actor.userId());
        }
        return List.of();
    }

    /** UC-042 & AT13.2: Sinh viên chỉ xem kết quả cá nhân đã công bố của chính mình. */
    @Transactional(readOnly = true)
    public Optional<PersonalResult> getPersonalResult(Long projectId) {
        AccountRecord actor = requireActiveAccount();
        if (actor.userType() != UserType.STUDENT) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        GroupQuery groupQuery = groupQueryProvider.getIfAvailable();
        if (groupQuery != null && !groupQuery.isOfficialMember(projectId, actor.userId())) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        PublishedResultQuery query = publishedResultQueryProvider.getIfAvailable();
        if (query == null) {
            return Optional.empty();
        }
        return query.getPersonalResult(projectId);
    }

    /** UC-053 (GV phụ trách), UC-054 (GVHD), UC-068 (Phòng Giáo vụ): Tra cứu kết quả đã công bố theo phạm vi. */
    @Transactional(readOnly = true)
    public PageResult<PublishedRow> searchPublishedResults(Long classId, ReportFilter filter, PageRequest page) {
        AccountRecord actor = requireActiveAccount();
        if (actor.userType() == UserType.STUDENT) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        if (classRepository.findById(classId).isEmpty()) {
            throw new ContractException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        if (actor.userType() == UserType.LECTURER && !hasLecturerScope(actor.userId(), classId)) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        PublishedResultQuery query = publishedResultQueryProvider.getIfAvailable();
        if (query == null) {
            return new PageResult<>(List.of(), 0L);
        }
        return query.searchPublishedResults(classId, filter, page);
    }

    /** UC-044 (GV phụ trách) & UC-046 (GVHD): Xuất CSV kết quả đã công bố (AT15, AT21.1). */
    @Transactional
    public byte[] exportPublishedResultsCsv(Long classId, ReportFilter filter) {
        AccountRecord actor = requireActiveAccount();
        // Theo ASSESSMENT_CONTRACTS.md §PublishedResultQuery: chỉ Giảng viên phụ trách và GVHD có quyền xuất CSV
        if (actor.userType() != UserType.LECTURER || !hasLecturerScope(actor.userId(), classId)) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        if (classRepository.findById(classId).isEmpty()) {
            throw new ContractException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        PublishedResultQuery query = publishedResultQueryProvider.getIfAvailable();
        List<PublishedRow> allRows = new ArrayList<>();
        if (query != null) {
            int pageIdx = 0;
            while (true) {
                PageResult<PublishedRow> page = query.getPublishedResultsForExport(
                        classId, filter, new PageRequest(pageIdx, EXPORT_PAGE_SIZE, null, true));
                allRows.addAll(page.items());
                if (page.items().size() < EXPORT_PAGE_SIZE || allRows.size() >= page.total()) {
                    break;
                }
                pageIdx++;
            }
        }
        byte[] csv = PublishedResultCsvExporter.exportUtf8WithBom(allRows);
        auditLogWriter.record(new AuditEvent(
                "EXPORT_PUBLISHED_RESULTS_CSV",
                "COURSE_CLASS",
                classId,
                null,
                null,
                null,
                "{\"exportedRows\":" + allRows.size() + "}"));
        return csv;
    }

    private boolean hasLecturerScope(Long lecturerId, Long classId) {
        return lecturerRepository.isCurrentCoordinator(classId, lecturerId)
                || lecturerRepository.findByClassIdAndLecturerId(classId, lecturerId).isPresent();
    }
}
