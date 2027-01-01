package vn.edu.ptit.courseproject.academic.lookup.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import vn.edu.ptit.courseproject.academic.authentication.application.AcademicActorGuard;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassRepository;
import vn.edu.ptit.courseproject.registration.contracts.dto.TopicSource;
import vn.edu.ptit.courseproject.registration.contracts.dto.TopicSummary;
import vn.edu.ptit.courseproject.registration.contracts.query.TopicQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.pagination.PageRequest;
import vn.edu.ptit.courseproject.shared.pagination.PageResult;

class TopicAndRegistrationLookupServiceTest {
    @Test void countsMatchesAcrossSourcePagesAndRejectsIncompleteResults() {
        CourseClassRepository repo = mock();
        AcademicActorGuard guard = mock();
        AccountRecord admin = mock();
        when(admin.userType()).thenReturn(UserType.ADMIN);
        when(guard.requireActiveActor()).thenReturn(admin);
        var summary = mock(vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassSummary.class);
        when(repo.findById(1L)).thenReturn(Optional.of(summary));
        ObjectProvider<TopicQuery> provider = mock();
        TopicQuery query = mock();
        when(provider.getIfAvailable()).thenReturn(query);
        var service = new TopicAndRegistrationLookupService(repo, mock(), guard, provider, mock(), mock(), mock());
        var first = java.util.stream.LongStream.rangeClosed(1, 200).mapToObj(id ->
                new TopicSummary(id, id == 200 ? "Đồ án & UI" : "A", "", TopicSource.CATALOG, true, null)).toList();
        var last = new TopicSummary(201L, "B", "đồ án & CSDL", TopicSource.CATALOG, true, null);
        when(query.searchTopics(eq(1L), any(), any())).thenReturn(new PageResult<>(first, 201))
                .thenReturn(new PageResult<>(List.of(last), 201)).thenReturn(new PageResult<>(List.of(), 201));
        var page = service.searchTopics(1L, " ĐỒ ÁN & ", new PageRequest(1, 1, null, false));
        assertEquals(2L, page.total());
        assertEquals(List.of(last), page.items());
        assertThrows(ContractException.class, () -> service.searchTopics(1L, "A", new PageRequest(0, 1, null, false)));
    }
}
