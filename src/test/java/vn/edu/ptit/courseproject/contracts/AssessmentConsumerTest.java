package vn.edu.ptit.courseproject.contracts;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import vn.edu.ptit.courseproject.academic.contracts.dto.Criterion;
import vn.edu.ptit.courseproject.academic.contracts.dto.CriterionCode;
import vn.edu.ptit.courseproject.academic.contracts.dto.Rubric;
import vn.edu.ptit.courseproject.academic.contracts.query.RubricQuery;
import vn.edu.ptit.courseproject.registration.contracts.command.ProjectCommand;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectContext;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectRef;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.registration.contracts.dto.SheetRef;
import vn.edu.ptit.courseproject.registration.contracts.dto.StudentSummary;
import vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.GroupQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.web.ContractError;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AssessmentConsumerTest {
    @Test
    void runsIndependentScenario() {
        ConsumerExpectations.verify(ConsumerExpectations::assessment);
    }

    @Test
    void readsLockedMembersAndRubricWithNoCurrentAssignment() {
        var projects = mock(ProjectQuery.class);
        var groups = mock(GroupQuery.class);
        var assignments = mock(AssignmentQuery.class);
        var rubrics = mock(RubricQuery.class);
        when(projects.getProject(7L)).thenReturn(new ProjectContext(7L, 5L, 3L, 9L,
                ProjectStatus.APPROVED, 2, null, null));
        when(groups.getLockedMembers(7L)).thenReturn(List.of(
                new StudentSummary(1L, "SV01", "An", true), new StudentSummary(2L, "SV02", "Bình", true)));
        when(assignments.getCurrentAssignment(7L)).thenReturn(Optional.empty());
        when(rubrics.getLockedRubric(5L)).thenReturn(new Rubric(5L, List.of(
                new Criterion(1L, CriterionCode.PROGRESS, "Tiến độ", BigDecimal.valueOf(20)),
                new Criterion(2L, CriterionCode.PRODUCT, "Sản phẩm", BigDecimal.valueOf(50)),
                new Criterion(3L, CriterionCode.REPORT, "Báo cáo", BigDecimal.valueOf(30))), Instant.EPOCH));

        var project = projects.getProject(7L);
        assertThat(groups.getLockedMembers(project.projectId())).hasSize(2);
        assertThat(assignments.getCurrentAssignment(project.projectId())).isEmpty();
        assertThat(rubrics.getLockedRubric(project.classId()).criteria())
                .extracting(Criterion::weightPercent)
                .containsExactly(BigDecimal.valueOf(20), BigDecimal.valueOf(50), BigDecimal.valueOf(30));
    }

    @Test
    void staleFinalizationIsReportedAsConflict() {
        var commands = mock(ProjectCommand.class);
        var project = new ProjectRef(7L, 2);
        var sheet = new SheetRef(11L, 3);
        when(commands.completeAfterPublication(project, sheet, 14L, 8L))
                .thenThrow(new ContractException(ErrorCode.VERSION_CONFLICT));
        var error = assertThrows(ContractException.class,
                () -> commands.completeAfterPublication(project, sheet, 14L, 8L));
        assertThat(ContractError.from(error).code()).isEqualTo(ErrorCode.VERSION_CONFLICT);
    }
}
