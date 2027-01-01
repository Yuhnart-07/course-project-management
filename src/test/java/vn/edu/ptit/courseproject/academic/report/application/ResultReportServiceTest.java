package vn.edu.ptit.courseproject.academic.report.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import vn.edu.ptit.courseproject.academic.audit.application.DatabaseAuditLogWriter;
import vn.edu.ptit.courseproject.academic.authentication.application.AcademicActorGuard;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassRepository;
import vn.edu.ptit.courseproject.academic.lecturer.domain.LecturerAllocationRepository;
import vn.edu.ptit.courseproject.assessment.contracts.query.PublishedResultQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.pagination.PageResult;
import vn.edu.ptit.courseproject.shared.pagination.ReportFilter;

class ResultReportServiceTest {
    @Test void unpublishedSelectionsSkipGradeProvider() {
        var guard = mock(AcademicActorGuard.class);
        var student = mock(AccountRecord.class);
        when(guard.requireActiveActor()).thenReturn(student);
        when(student.userType()).thenReturn(UserType.STUDENT);
        CourseClassRepository repo = mock();
        var summary = mock(vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassSummary.class);
        when(summary.id()).thenReturn(1L);
        when(repo.findSummariesByIds(List.of(1L))).thenReturn(List.of(summary));
        ObjectProvider<PublishedResultQuery> grades = mock();
        ObjectProvider<vn.edu.ptit.courseproject.registration.contracts.query.EnrollmentQuery> enrollment = mock();
        var reader = mock(vn.edu.ptit.courseproject.registration.contracts.query.EnrollmentQuery.class);
        when(enrollment.getIfAvailable()).thenReturn(reader);
        when(reader.getMyClassIds()).thenReturn(List.of(1L));
        var service = new ResultReportService(repo, mock(), guard, mock(), grades, mock(), enrollment, mock());
        assertNull(service.loadStudentPersonalReport(1L, null).personalResult());
        for (var state : vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus.values()) {
            if (state == vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus.COMPLETED) continue;
            when(reader.getMyProject(1L)).thenReturn(Optional.of(
                    new vn.edu.ptit.courseproject.registration.contracts.dto.StudentProject(7L, "A", false, state)));
            assertNull(service.loadStudentPersonalReport(1L, null).personalResult());
            assertNull(service.loadStudentPersonalReport(null, null).personalResult());
        }
        verifyNoInteractions(grades);
    }

    @Test void unavailableOrIncompleteExportCannotRecordSuccess() {
        CourseClassRepository repo = mock();
        LecturerAllocationRepository lecturers = mock();
        AcademicActorGuard guard = mock();
        AccountRecord lecturer = mock();
        when(lecturer.userType()).thenReturn(UserType.LECTURER);
        when(lecturer.userId()).thenReturn(2L);
        when(guard.requireActiveActor()).thenReturn(lecturer);
        when(lecturers.isCurrentCoordinator(1L, 2L)).thenReturn(true);
        var summary = mock(vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassSummary.class);
        when(repo.findById(1L)).thenReturn(Optional.of(summary));
        DatabaseAuditLogWriter audit = mock();
        ObjectProvider<PublishedResultQuery> provider = mock();
        var service = new ResultReportService(repo, lecturers, guard, audit, provider, mock(), mock(), mock());
        var filter = new ReportFilter(null, null, 12L);
        assertThrows(ContractException.class, () -> service.exportPublishedResultsCsv(1L, filter));
        PublishedResultQuery query = mock();
        when(provider.getIfAvailable()).thenReturn(query);
        when(query.getPublishedResultsForExport(eq(1L), eq(filter), any())).thenReturn(new PageResult<>(List.of(), 1));
        assertThrows(ContractException.class, () -> service.exportPublishedResultsCsv(1L, filter));
        verifyNoInteractions(audit);
    }
}
