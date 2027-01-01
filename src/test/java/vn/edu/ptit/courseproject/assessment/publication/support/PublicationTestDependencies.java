package vn.edu.ptit.courseproject.assessment.publication.support;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import vn.edu.ptit.courseproject.academic.contracts.dto.AccountSummary;
import vn.edu.ptit.courseproject.academic.contracts.dto.Criterion;
import vn.edu.ptit.courseproject.academic.contracts.dto.CriterionCode;
import vn.edu.ptit.courseproject.academic.contracts.dto.Rubric;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;
import vn.edu.ptit.courseproject.academic.contracts.query.LecturerQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.RubricQuery;
import vn.edu.ptit.courseproject.assessment.publication.application.PublicationProjectScope;
import vn.edu.ptit.courseproject.registration.contracts.command.ProjectCommand;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectRef;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.registration.contracts.dto.SheetRef;
import vn.edu.ptit.courseproject.registration.contracts.dto.StudentSummary;
import vn.edu.ptit.courseproject.registration.contracts.dto.Transition;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Top-level test configuration supplying M2/M3 fakes backed by PostgreSQL for Sub-module 5
 * ({@code RubricQuery}, {@code ProjectCommand}, {@code PublicationProjectScope}).
 */
@TestConfiguration(proxyBeanMethods = false)
public class PublicationTestDependencies {

    public static final class PublicationControl {
        public boolean failProjectCommand = false;
        public boolean rubricUnlocked = false;
        public boolean disableBatchStudentResolver = false;
        public Instant now = Instant.parse("2026-12-10T03:00:00Z");
    }

    @Bean
    PublicationControl publicationControl() {
        return new PublicationControl();
    }

    @Bean
    RubricQuery rubricQuery(JdbcTemplate jdbc, PublicationControl pc) {
        RubricQuery query = mock(RubricQuery.class);
        when(query.getLockedRubric(any())).thenAnswer(call -> {
            Long classId = call.getArgument(0);
            if (pc.rubricUnlocked) {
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
                    """, (rs, row) -> new Criterion(
                    rs.getLong("id"),
                    CriterionCode.valueOf(rs.getString("code")),
                    rs.getString("name"),
                    rs.getBigDecimal("weight_percent")), classId);
            return new Rubric(classId, criteria, lockedTs.toInstant());
        });
        when(query.getPublishedCriterionCodes(any(), any())).thenAnswer(call ->
                query.getLockedRubric(call.getArgument(0)).criteria().stream()
                        .collect(java.util.stream.Collectors.toMap(Criterion::criterionId, Criterion::code)));
        return query;
    }

    @Bean
    ProjectCommand projectCommand(JdbcTemplate jdbc, PublicationControl pc) {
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
            ProjectRef ref = call.getArgument(0);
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
        when(cmd.recordGradeReturn(any(), any(), any(), any())).thenAnswer(call -> {
            if (pc.failProjectCommand) {
                throw new IllegalStateException("Injected ProjectCommand.recordGradeReturn failure");
            }
            ProjectRef ref = call.getArgument(0);
            SheetRef sheetRef = call.getArgument(1);
            if (sheetRef == null) {
                throw new ContractException(ErrorCode.VALIDATION_FAILED);
            }
            var row = jdbc.queryForMap("select status, version from projects where id = ? for update", ref.projectId());
            ProjectStatus status = ProjectStatus.valueOf((String) row.get("status"));
            int version = (Integer) row.get("version");
            if (version != ref.expectedProjectVersion()) {
                throw new ContractException(ErrorCode.VERSION_CONFLICT);
            }
            if (status != ProjectStatus.GRADED) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
            jdbc.update("update projects set status='GRADING', version=version+1, updated_at=now() where id=?", ref.projectId());
            return new Transition(ref.projectId(), status, ProjectStatus.GRADING, version + 1, null);
        });
        when(cmd.completeAfterPublication(any(), any(), any(), any())).thenAnswer(call -> {
            if (pc.failProjectCommand) {
                throw new IllegalStateException("Injected ProjectCommand.completeAfterPublication failure");
            }
            ProjectRef ref = call.getArgument(0);
            Long assignmentId = call.getArgument(3);
            var row = jdbc.queryForMap("select status, version from projects where id = ? for update", ref.projectId());
            ProjectStatus status = ProjectStatus.valueOf((String) row.get("status"));
            int version = (Integer) row.get("version");
            if (version != ref.expectedProjectVersion()) {
                throw new ContractException(ErrorCode.VERSION_CONFLICT);
            }
            if (status != ProjectStatus.GRADED) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
            var assignRows = jdbc.queryForList("""
                    select id, ended_at from supervisor_assignments
                    where project_id = ? and id = ? for update
                    """, ref.projectId(), assignmentId);
            if (assignRows.isEmpty() || assignRows.get(0).get("ended_at") != null) {
                throw new ContractException(ErrorCode.VERSION_CONFLICT);
            }
            jdbc.update("""
                    update supervisor_assignments
                    set ended_at = ?, updated_at = now()
                    where id = ? and ended_at is null
                    """, Timestamp.from(pc.now), assignmentId);
            jdbc.update("""
                    update projects
                    set status = 'COMPLETED', version = version + 1, updated_at = now()
                    where id = ?
                    """, ref.projectId());
            return new Transition(ref.projectId(), status, ProjectStatus.COMPLETED, version + 1, assignmentId);
        });
        return cmd;
    }

    @Bean
    PublicationProjectScope publicationProjectScope(JdbcTemplate jdbc,
                                                    LecturerQuery lecturers,
                                                    PublicationControl pc) {
        NamedParameterJdbcTemplate namedJdbc = new NamedParameterJdbcTemplate(jdbc);
        return new PublicationProjectScope() {
            @Override
            public List<ProjectEntry> visibleProjectsInClass(Long classId, AccountSummary actor) {
                record Row(ProjectEntry entry, Long lecturerId) {}
                boolean monitor = actor.userType() == UserType.ADMIN
                        || (actor.userType() == UserType.LECTURER
                        && lecturers.isCurrentCoordinator(classId, actor.userId()));
                return jdbc.query("""
                        select p.id, p.status, g.class_id,
                               sa.id as assignment_id, sa.lecturer_id
                        from projects p
                        join student_groups g on g.id = p.group_id
                        left join lateral (
                            select a.id, a.lecturer_id
                            from supervisor_assignments a
                            where a.project_id = p.id
                              and (
                                  (p.status in ('COMPLETED', 'NOT_COMPLETED') and a.ended_at is not null)
                                  or (p.status not in ('COMPLETED', 'NOT_COMPLETED') and a.ended_at is null)
                              )
                            order by a.ended_at desc nulls first, a.id desc
                            limit 1
                        ) sa on true
                        where g.class_id = ?
                        order by p.id asc
                        """, (rs, row) -> new Row(
                        new ProjectEntry(
                                rs.getLong("id"),
                                rs.getLong("class_id"),
                                ProjectStatus.valueOf(rs.getString("status")),
                                rs.getObject("assignment_id", Long.class)),
                        rs.getObject("lecturer_id", Long.class)), classId).stream()
                        .filter(r -> monitor || actor.userId().equals(r.lecturerId()))
                        .map(Row::entry)
                        .toList();
            }

            @Override
            public Map<Long, StudentSummary> resolveStudents(Long classId,
                                                             Collection<Long> projectIds,
                                                             AccountSummary actor) {
                if (pc.disableBatchStudentResolver || projectIds.isEmpty()) {
                    return Map.of();
                }
                Map<Long, StudentSummary> map = new HashMap<>();
                namedJdbc.query("""
                        select distinct sp.user_id, sp.student_code, u.full_name, cs.in_scope
                        from projects p
                        join student_groups g on g.id = p.group_id
                        join group_members gm on gm.group_id = g.id and gm.ended_at is null
                        join student_profiles sp on sp.user_id = gm.student_id
                        join users u on u.id = sp.user_id
                        join class_students cs on cs.class_id = g.class_id and cs.student_id = sp.user_id
                        where g.class_id = :classId and p.id in (:projectIds)
                        """, new MapSqlParameterSource()
                        .addValue("classId", classId)
                        .addValue("projectIds", projectIds), rs -> {
                    long id = rs.getLong("user_id");
                    map.put(id, new StudentSummary(
                            id,
                            rs.getString("student_code"),
                            rs.getString("full_name"),
                            rs.getBoolean("in_scope")));
                });
                return map;
            }

            @Override
            public List<Long> listAdminClassIds() {
                return jdbc.queryForList("select id from course_classes order by code asc", Long.class);
            }
        };
    }
}
