package vn.edu.ptit.courseproject.academic.report.application;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.audit.application.DatabaseAuditLogWriter;
import vn.edu.ptit.courseproject.academic.authentication.application.AcademicActorGuard;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.contracts.dto.AuditEvent;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassRepository;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassSummary;
import vn.edu.ptit.courseproject.academic.lecturer.domain.LecturerAllocationRepository;
import vn.edu.ptit.courseproject.academic.report.domain.PublishedResultCsvExporter;
import vn.edu.ptit.courseproject.assessment.contracts.dto.PersonalResult;
import vn.edu.ptit.courseproject.assessment.contracts.dto.PublishedRow;
import vn.edu.ptit.courseproject.assessment.contracts.query.PublishedResultQuery;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.registration.contracts.dto.StudentProject;
import vn.edu.ptit.courseproject.registration.contracts.query.EnrollmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.GroupQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.pagination.PageRequest;
import vn.edu.ptit.courseproject.shared.pagination.PageResult;
import vn.edu.ptit.courseproject.shared.pagination.ReportFilter;

@NullMarked
@Service
@Conditional(AcademicDatabaseCondition.class)
public class ResultReportService {
    private static final int EXPORT_PAGE_SIZE = 200;

    private final CourseClassRepository classRepository;
    private final LecturerAllocationRepository lecturerRepository;
    private final AcademicActorGuard actorGuard;
    private final DatabaseAuditLogWriter auditLogWriter;
    private final ObjectProvider<PublishedResultQuery> publishedResultQueryProvider;
    private final ObjectProvider<GroupQuery> groupQueryProvider;
    private final ObjectProvider<ProjectQuery> projects;
    private final ObjectProvider<EnrollmentQuery> enrollmentQueryProvider;

    public ResultReportService(
            CourseClassRepository classRepository,
            LecturerAllocationRepository lecturerRepository,
            AcademicActorGuard actorGuard,
            DatabaseAuditLogWriter auditLogWriter,
            ObjectProvider<PublishedResultQuery> publishedResultQueryProvider,
            ObjectProvider<GroupQuery> groupQueryProvider,
            ObjectProvider<EnrollmentQuery> enrollmentQueryProvider,
            ObjectProvider<ProjectQuery> projects) {
        this.projects = projects;
        this.classRepository = Objects.requireNonNull(classRepository, "classRepository");
        this.lecturerRepository = Objects.requireNonNull(lecturerRepository, "lecturerRepository");
        this.actorGuard = Objects.requireNonNull(actorGuard, "actorGuard");
        this.auditLogWriter = Objects.requireNonNull(auditLogWriter, "auditLogWriter");
        this.publishedResultQueryProvider = Objects.requireNonNull(publishedResultQueryProvider, "publishedResultQueryProvider");
        this.groupQueryProvider = Objects.requireNonNull(groupQueryProvider, "groupQueryProvider");
        this.enrollmentQueryProvider = Objects.requireNonNull(enrollmentQueryProvider, "enrollmentQueryProvider");
    }

    public record StudentPersonalReportView(
            List<CourseClassSummary> classes,
            @Nullable Long selectedClassId,
            @Nullable Long projectId,
            @Nullable PersonalResult personalResult) {
    }

    /** UC-042: Tự động nạp lớp và kết quả cá nhân đã công bố khi Sinh viên mở /reports/results không kèm projectId. */
    @Transactional(readOnly = true)
    public StudentPersonalReportView loadStudentPersonalReport(
            @Nullable Long requestedClassId,
            @Nullable Long requestedProjectId) {
        AccountRecord actor = requireActiveAccount();
        if (actor.userType() != UserType.STUDENT) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        EnrollmentQuery enrollmentQuery = enrollmentQueryProvider.getIfAvailable();
        List<Long> classIds = enrollmentQuery == null ? List.of() : enrollmentQuery.getMyClassIds();
        List<CourseClassSummary> classes = classIds.isEmpty()
                ? List.of()
                : classRepository.findSummariesByIds(classIds);

        if (requestedClassId != null && !classIds.contains(requestedClassId)) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        if (requestedProjectId != null) {
            var project = projects.getObject().getProject(requestedProjectId);
            if (!classIds.contains(project.classId())
                    || !groupQueryProvider.getObject().isOfficialMember(requestedProjectId, actor.userId())) {
                throw new ContractException(ErrorCode.ACCESS_DENIED);
            }
            if (requestedClassId != null && !requestedClassId.equals(project.classId())) {
                throw new ContractException(ErrorCode.VALIDATION_FAILED);
            }
            return new StudentPersonalReportView(classes, project.classId(), requestedProjectId,
                    project.status() == ProjectStatus.COMPLETED ? publishedPersonalResult(requestedProjectId).orElse(null) : null);
        }

        if (enrollmentQuery == null || classes.isEmpty()) {
            return new StudentPersonalReportView(classes, null, null, null);
        }

        if (requestedClassId != null) {
            Optional<StudentProject> myProject = enrollmentQuery.getMyProject(requestedClassId);
            Long pid = myProject.map(StudentProject::projectId).orElse(null);
            PersonalResult personal = myProject.filter(p -> p.status() == ProjectStatus.COMPLETED)
                    .flatMap(p -> getPersonalResult(p.projectId())).orElse(null);
            return new StudentPersonalReportView(classes, requestedClassId, pid, personal);
        }

        Long fallbackClassId = classes.get(0).id();
        Long fallbackProjectId = null;
        for (CourseClassSummary cls : classes) {
            Optional<StudentProject> myProject = enrollmentQuery.getMyProject(cls.id());
            if (myProject.isEmpty()) {
                continue;
            }
            StudentProject project = myProject.get();
            if (project.status() == ProjectStatus.COMPLETED) {
                PersonalResult personal = getPersonalResult(project.projectId()).orElse(null);
                return new StudentPersonalReportView(classes, cls.id(), project.projectId(), personal);
            }
            if (fallbackProjectId == null) {
                fallbackClassId = cls.id();
                fallbackProjectId = project.projectId();
            }
        }
        return new StudentPersonalReportView(classes, fallbackClassId, fallbackProjectId, null);
    }

    @Transactional(readOnly = true)
    public AccountRecord requireActiveAccount() {
        return actorGuard.requireActiveActor();
    }

    @Transactional(readOnly = true)
    public List<CourseClassSummary> listReportClasses(AccountRecord actor) {
        if (actor.userType() == UserType.ADMIN) {
            return classRepository.findAllSummaries();
        }
        if (actor.userType() == UserType.LECTURER) {
            // H-07 & BR24 / AT21.1: Giữ quyền xem/xuất kết quả đã công bố cho GVHD từng tham gia lớp (kể cả đã ngừng phân bổ)
            return classRepository.findByLecturerIdIncludingHistorical(actor.userId());
        }
        return List.of();
    }

    /** UC-042 & AT13.2: Sinh viên chỉ xem kết quả cá nhân đã công bố của chính mình (fail-closed nếu thiếu GroupQuery). */
    @Transactional(readOnly = true)
    public Optional<PersonalResult> getPersonalResult(Long projectId) {
        AccountRecord actor = requireActiveAccount();
        if (actor.userType() != UserType.STUDENT) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        GroupQuery groupQuery = groupQueryProvider.getIfAvailable();
        if (groupQuery == null || !groupQuery.isOfficialMember(projectId, actor.userId())) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        return publishedPersonalResult(projectId);
    }

    private Optional<PersonalResult> publishedPersonalResult(Long projectId) {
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
        if (actor.userType() == UserType.LECTURER && !hasLecturerScope(actor.userId(), classId)) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
        if (classRepository.findById(classId).isEmpty()) {
            throw new ContractException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        PublishedResultQuery query = publishedResultQueryProvider.getIfAvailable();
        if (query == null) {
            return new PageResult<>(List.of(), 0L);
        }
        ReportFilter safeFilter = new ReportFilter(null, filter.milestoneId(), filter.assignmentId());
        return query.searchPublishedResults(classId, safeFilter, page);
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
        ReportFilter safeFilter = new ReportFilter(null, filter.milestoneId(), filter.assignmentId());
        List<PublishedRow> allRows = new ArrayList<>();
        if (query == null) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        long total = -1;
        for (int index = 0; total < 0 || allRows.size() < total; index++) {
            PageResult<PublishedRow> page = query.getPublishedResultsForExport(
                    classId, safeFilter, new PageRequest(index, EXPORT_PAGE_SIZE, null, true));
            if (total < 0) {
                total = page.total();
            }
            if (page.total() != total || page.items().size() != Math.min(EXPORT_PAGE_SIZE, total - allRows.size())) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
            allRows.addAll(page.items());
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

    public boolean canExport(AccountRecord actor, Long classId, long total) {
        return actor.userType() == UserType.LECTURER
                && (lecturerRepository.isCurrentCoordinator(classId, actor.userId()) || total > 0);
    }

    private boolean hasLecturerScope(Long lecturerId, Long classId) {
        return lecturerRepository.isCurrentCoordinator(classId, lecturerId)
                || lecturerRepository.findByClassIdAndLecturerId(classId, lecturerId).isPresent();
    }
}
