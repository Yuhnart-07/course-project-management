package vn.edu.ptit.courseproject.assessment.grading.support;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.List;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.edu.ptit.courseproject.academic.contracts.dto.AccountSummary;
import vn.edu.ptit.courseproject.academic.contracts.dto.Criterion;
import vn.edu.ptit.courseproject.academic.contracts.dto.CriterionCode;
import vn.edu.ptit.courseproject.academic.contracts.dto.Rubric;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.contracts.query.LecturerQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.RubricQuery;
import vn.edu.ptit.courseproject.assessment.grading.application.GradingProjectScope;
import vn.edu.ptit.courseproject.registration.contracts.command.ProjectCommand;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectRef;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.registration.contracts.dto.SheetRef;
import vn.edu.ptit.courseproject.registration.contracts.dto.Transition;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Top-level test configuration supplying M2/M3 fakes required by GradingConfiguration
 * (RubricQuery, ProjectCommand, GradingProjectScope) backed by PostgreSQL.
 */
@TestConfiguration(proxyBeanMethods = false)
public class GradingTestDependencies {

    public static final class GradingControl {
        public boolean failProjectCommand = false;
        public boolean rubricUnlocked = false;
        public BigDecimal progressWeight = BigDecimal.valueOf(20);
        public BigDecimal productWeight = BigDecimal.valueOf(50);
        public BigDecimal reportWeight = BigDecimal.valueOf(30);
    }

    @Bean
    GradingControl gradingControl() {
        return new GradingControl();
    }

    @Bean
    RubricQuery rubricQuery(JdbcTemplate jdbc, GradingControl gc) {
        RubricQuery query = mock(RubricQuery.class);
        when(query.getLockedRubric(any())).thenAnswer(call -> {
            Long classId = call.getArgument(0);
            if (gc.rubricUnlocked) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
            Timestamp lockedTs = jdbc.queryForObject(
                    "select rubric_locked_at from course_classes where id = ?", Timestamp.class, classId);
            if (lockedTs == null) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
            List<Criterion> criteria = jdbc.query("""
                    select id, code, name, weight_percent
                    from rubric_criteria
                    where class_id = ?
                    order by id asc
                    """, (rs, row) -> {
                CriterionCode code = CriterionCode.valueOf(rs.getString("code"));
                BigDecimal weight = switch (code) {
                    case PROGRESS -> gc.progressWeight;
                    case PRODUCT -> gc.productWeight;
                    case REPORT -> gc.reportWeight;
                };
                return new Criterion(rs.getLong("id"), code, rs.getString("name"), weight);
            }, classId);
            return new Rubric(classId, criteria, lockedTs.toInstant());
        });
        return query;
    }

    @Bean
    ProjectCommand projectCommand(JdbcTemplate jdbc, GradingControl gc) {
        ProjectCommand cmd = mock(ProjectCommand.class);
        when(cmd.recordFinalSubmission(any(), any())).thenAnswer(call -> {
            ProjectRef ref = call.getArgument(0);
            var row = jdbc.queryForMap("select status, version from projects where id = ? for update", ref.projectId());
            ProjectStatus status = ProjectStatus.valueOf((String) row.get("status"));
            int version = (Integer) row.get("version");
            if (version != ref.expectedProjectVersion()) {
                throw new ContractException(ErrorCode.VERSION_CONFLICT);
            }
            if (status == ProjectStatus.IN_PROGRESS) {
                jdbc.update("update projects set status='FINAL_SUBMITTED', version=version+1 where id=?", ref.projectId());
                return new Transition(ref.projectId(), status, ProjectStatus.FINAL_SUBMITTED, version + 1, null);
            }
            if (status != ProjectStatus.FINAL_SUBMITTED) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
            return new Transition(ref.projectId(), status, status, version, null);
        });
        when(cmd.beginGrading(any(), any(), any(), any())).thenAnswer(call -> {
            if (gc.failProjectCommand) {
                throw new IllegalStateException("Injected ProjectCommand.beginGrading failure");
            }
            ProjectRef ref = call.getArgument(0);
            var row = jdbc.queryForMap("select status, version from projects where id = ? for update", ref.projectId());
            ProjectStatus status = ProjectStatus.valueOf((String) row.get("status"));
            int version = (Integer) row.get("version");
            if (version != ref.expectedProjectVersion()) {
                throw new ContractException(ErrorCode.VERSION_CONFLICT);
            }
            if (status != ProjectStatus.FINAL_SUBMITTED) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
            jdbc.update("update projects set status='GRADING', version=version+1 where id=?", ref.projectId());
            return new Transition(ref.projectId(), status, ProjectStatus.GRADING, version + 1, null);
        });
        when(cmd.recordGradeFinalization(any(), any(), any(), any())).thenAnswer(call -> {
            if (gc.failProjectCommand) {
                throw new IllegalStateException("Injected ProjectCommand.recordGradeFinalization failure");
            }
            ProjectRef ref = call.getArgument(0);
            SheetRef sheetRef = call.getArgument(2);
            if (sheetRef == null) {
                throw new ContractException(ErrorCode.VALIDATION_FAILED);
            }
            var row = jdbc.queryForMap("select status, version from projects where id = ? for update", ref.projectId());
            ProjectStatus status = ProjectStatus.valueOf((String) row.get("status"));
            int version = (Integer) row.get("version");
            if (version != ref.expectedProjectVersion()) {
                throw new ContractException(ErrorCode.VERSION_CONFLICT);
            }
            if (status != ProjectStatus.GRADING) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
            jdbc.update("update projects set status='GRADED', version=version+1 where id=?", ref.projectId());
            return new Transition(ref.projectId(), status, ProjectStatus.GRADED, version + 1, null);
        });
        return cmd;
    }

    @Bean
    GradingProjectScope gradingProjectScope(JdbcTemplate jdbc, LecturerQuery lecturers) {
        record ScopedRow(GradingProjectScope.Entry entry, Long lecturerId) {}
        return (Long classId, AccountSummary actor) -> {
            boolean monitor = actor.userType() == UserType.ADMIN
                    || (actor.userType() == UserType.LECTURER && lecturers.isCurrentCoordinator(classId, actor.userId()));
            return jdbc.query("""
                    select p.id, p.status, a.id as assignment_id, a.lecturer_id
                    from projects p
                    join student_groups g on g.id = p.group_id
                    left join supervisor_assignments a on a.project_id = p.id and a.ended_at is null
                    where g.class_id = ?
                    order by p.id asc
                    """, (rs, row) -> new ScopedRow(
                    new GradingProjectScope.Entry(
                            rs.getLong("id"),
                            ProjectStatus.valueOf(rs.getString("status")),
                            rs.getObject("assignment_id", Long.class)),
                    rs.getObject("lecturer_id", Long.class)), classId).stream()
                    .filter(e -> monitor || actor.userId().equals(e.lecturerId()))
                    .map(ScopedRow::entry)
                    .toList();
        };
    }
}
