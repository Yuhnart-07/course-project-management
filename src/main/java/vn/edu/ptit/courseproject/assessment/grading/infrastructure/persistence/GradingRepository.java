package vn.edu.ptit.courseproject.assessment.grading.infrastructure.persistence;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus;
import vn.edu.ptit.courseproject.assessment.grading.domain.GradingPolicy.GradeItemRecord;

/**
 * Truy cập các bảng {@code grade_sheets}, {@code grade_items}, {@code grade_finalizations},
 * {@code grade_finalization_items}, {@code grade_returns} và {@code request_deduplications} (V011–V014).
 */
public class GradingRepository {

    public static final String OP_BEGIN_GRADING = "BEGIN_GRADING";
    public static final String OP_FINALIZE_GRADE = "FINALIZE_GRADE";

    public record SheetRow(
            Long id,
            Long projectId,
            Long finalSubmissionId,
            GradeSheetStatus status,
            Integer version,
            @Nullable Instant finalizedAt,
            @Nullable Instant publishedAt,
            @Nullable Long publishedBy,
            Instant finalEffectiveClosesAt,
            Instant gradingStartedAt,
            @Nullable Long currentFinalizationId,
            @Nullable Long publishedFinalizationId,
            Long gradingAssignmentId,
            boolean reviewRequired) {
    }

    public record ItemRow(
            Long gradeSheetId,
            Long studentId,
            Long criterionId,
            BigDecimal score,
            @Nullable String comment,
            Long enteredBy,
            @Nullable Long reviewedAssignmentId,
            Instant createdAt,
            Instant updatedAt) {

        public GradeItemRecord toPolicyRecord() {
            return new GradeItemRecord(studentId, criterionId, score, comment, enteredBy, reviewedAssignmentId);
        }
    }

    public record FinalizationRow(
            Long id,
            Long gradeSheetId,
            Integer sequenceNo,
            Long finalizedBy,
            Long assignmentId,
            Instant finalizedAt) {
    }

    public record FinalizationItemRow(
            Long finalizationId,
            Long studentId,
            Long criterionId,
            BigDecimal score,
            BigDecimal weightPercent,
            Long enteredBy) {
    }

    public record ReturnRow(
            Long finalizationId,
            Long returnedBy,
            Instant returnedAt,
            String reason) {
    }

    public record RecordedRequest(
            String requestHash,
            @Nullable Long resourceId) {
    }

    public record LockedSubmissionRow(
            Long id,
            int versionNo,
            Instant submittedAt) {
    }

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;

    public GradingRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.namedJdbc = new NamedParameterJdbcTemplate(jdbc);
    }

    public void lockRequest(long actorId, String operation, String idempotencyKey) {
        jdbc.query("select pg_advisory_xact_lock(hashtextextended(?, 0))", rs -> { },
                "grading:" + actorId + ":" + operation + ":" + idempotencyKey);
    }

    public Optional<RecordedRequest> findRecordedRequest(long actorId, String operation, String idempotencyKey) {
        return jdbc.query("""
                select request_hash, resource_id
                from request_deduplications
                where actor_id = ? and operation = ? and idempotency_key = ?
                """,
                (rs, row) -> new RecordedRequest(
                        rs.getString("request_hash"),
                        rs.getObject("resource_id", Long.class)),
                actorId, operation, idempotencyKey).stream().findFirst();
    }

    public boolean recordDeduplication(long actorId, String operation, String idempotencyKey,
                                       String requestHash, Long resourceId, Instant createdAt) {
        return jdbc.update("""
                insert into request_deduplications(actor_id, operation, idempotency_key, request_hash, resource_id, created_at)
                values (?, ?, ?, ?, ?, ?)
                on conflict (actor_id, operation, idempotency_key) do nothing
                """, actorId, operation, idempotencyKey, requestHash, resourceId, Timestamp.from(createdAt)) == 1;
    }

    public Optional<SheetRow> findSheetByProjectId(Long projectId) {
        return jdbc.query("""
                select id, project_id, final_submission_id, status, version,
                       finalized_at, published_at, published_by,
                       final_effective_closes_at, grading_started_at,
                       current_finalization_id, published_finalization_id,
                       grading_assignment_id, review_required
                from grade_sheets
                where project_id = ?
                """, GradingRepository::mapSheet, projectId).stream().findFirst();
    }

    public Optional<SheetRow> lockSheetByProjectId(Long projectId) {
        return jdbc.query("""
                select id, project_id, final_submission_id, status, version,
                       finalized_at, published_at, published_by,
                       final_effective_closes_at, grading_started_at,
                       current_finalization_id, published_finalization_id,
                       grading_assignment_id, review_required
                from grade_sheets
                where project_id = ?
                for update
                """, GradingRepository::mapSheet, projectId).stream().findFirst();
    }

    public Optional<SheetRow> findSheetById(Long sheetId) {
        return jdbc.query("""
                select id, project_id, final_submission_id, status, version,
                       finalized_at, published_at, published_by,
                       final_effective_closes_at, grading_started_at,
                       current_finalization_id, published_finalization_id,
                       grading_assignment_id, review_required
                from grade_sheets
                where id = ?
                """, GradingRepository::mapSheet, sheetId).stream().findFirst();
    }

    public Map<GradeSheetStatus, Long> countSheetsByStatus(Collection<Long> projectIds) {
        Map<GradeSheetStatus, Long> result = new EnumMap<>(GradeSheetStatus.class);
        for (GradeSheetStatus s : GradeSheetStatus.values()) {
            result.put(s, 0L);
        }
        if (projectIds.isEmpty()) {
            return result;
        }
        namedJdbc.query("""
                select status, count(*) as total
                from grade_sheets
                where project_id in (:ids)
                group by status
                """, new MapSqlParameterSource("ids", projectIds), rs -> {
            GradeSheetStatus status = GradeSheetStatus.valueOf(rs.getString("status"));
            result.put(status, rs.getLong("total"));
        });
        return result;
    }

    public long countProjectsWithSheet(Collection<Long> projectIds) {
        if (projectIds.isEmpty()) {
            return 0L;
        }
        Long count = namedJdbc.queryForObject("""
                select count(*) from grade_sheets where project_id in (:ids)
                """, new MapSqlParameterSource("ids", projectIds), Long.class);
        return count == null ? 0L : count;
    }

    public Optional<LockedSubmissionRow> lockLatestEligibleFinalSubmission(Long projectId, Long milestoneId,
                                                                           Instant effectiveClose) {
        return jdbc.query("""
                select id, version_no, submitted_at
                from submissions
                where project_id = ? and milestone_id = ? and submitted_at <= ?
                order by version_no desc
                limit 1
                for update
                """,
                (rs, row) -> new LockedSubmissionRow(
                        rs.getLong("id"),
                        rs.getInt("version_no"),
                        rs.getTimestamp("submitted_at").toInstant()),
                projectId, milestoneId, Timestamp.from(effectiveClose)).stream().findFirst();
    }

    public Long insertGradeSheet(Long projectId, Long finalSubmissionId, Long assignmentId,
                                 Instant finalEffectiveClosesAt, Instant gradingStartedAt) {
        return jdbc.queryForObject("""
                insert into grade_sheets(
                    project_id, final_submission_id, status, version,
                    final_effective_closes_at, grading_started_at,
                    grading_assignment_id, review_required, created_at, updated_at)
                values (?, ?, 'DRAFT', 0, ?, ?, ?, false, ?, ?)
                returning id
                """, Long.class,
                projectId, finalSubmissionId,
                Timestamp.from(finalEffectiveClosesAt),
                Timestamp.from(gradingStartedAt),
                assignmentId,
                Timestamp.from(gradingStartedAt),
                Timestamp.from(gradingStartedAt));
    }

    public void bumpSheetVersion(Long sheetId, Instant updatedAt) {
        jdbc.update("""
                update grade_sheets
                set version = version + 1, updated_at = ?
                where id = ?
                """, Timestamp.from(updatedAt), sheetId);
    }

    public void transferSheetResponsibility(Long sheetId, Long newAssignmentId, Instant updatedAt) {
        jdbc.update("""
                update grade_sheets
                set grading_assignment_id = ?, review_required = true, version = version + 1, updated_at = ?
                where id = ?
                """, newAssignmentId, Timestamp.from(updatedAt), sheetId);
    }

    public List<ItemRow> findItemsBySheetId(Long sheetId) {
        return jdbc.query("""
                select grade_sheet_id, student_id, criterion_id, score, comment,
                       entered_by, reviewed_assignment_id, created_at, updated_at
                from grade_items
                where grade_sheet_id = ?
                order by student_id asc, criterion_id asc
                """, GradingRepository::mapItem, sheetId);
    }

    public void insertItem(Long sheetId, Long studentId, Long criterionId, BigDecimal score,
                           @Nullable String comment, Long enteredBy,
                           @Nullable Long reviewedAssignmentId, Instant now) {
        jdbc.update("""
                insert into grade_items(
                    grade_sheet_id, student_id, criterion_id, score, comment,
                    entered_by, reviewed_assignment_id, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                sheetId, studentId, criterionId, score, comment, enteredBy, reviewedAssignmentId,
                Timestamp.from(now), Timestamp.from(now));
    }

    public void updateItemWithNewScore(Long sheetId, Long studentId, Long criterionId, BigDecimal score,
                                       @Nullable String comment, Long enteredBy,
                                       @Nullable Long reviewedAssignmentId, Instant now) {
        jdbc.update("""
                update grade_items
                set score = ?, comment = ?, entered_by = ?, reviewed_assignment_id = ?, updated_at = ?
                where grade_sheet_id = ? and student_id = ? and criterion_id = ?
                """,
                score, comment, enteredBy, reviewedAssignmentId, Timestamp.from(now),
                sheetId, studentId, criterionId);
    }

    public void updateItemKeepAuthor(Long sheetId, Long studentId, Long criterionId,
                                     @Nullable String comment, @Nullable Long reviewedAssignmentId, Instant now) {
        jdbc.update("""
                update grade_items
                set comment = ?, reviewed_assignment_id = ?, updated_at = ?
                where grade_sheet_id = ? and student_id = ? and criterion_id = ?
                """,
                comment, reviewedAssignmentId, Timestamp.from(now),
                sheetId, studentId, criterionId);
    }

    public void deleteItem(Long sheetId, Long studentId, Long criterionId) {
        jdbc.update("""
                delete from grade_items
                where grade_sheet_id = ? and student_id = ? and criterion_id = ?
                """, sheetId, studentId, criterionId);
    }

    public int nextSequenceNo(Long sheetId) {
        Integer next = jdbc.queryForObject("""
                select coalesce(max(sequence_no), 0) + 1
                from grade_finalizations
                where grade_sheet_id = ?
                """, Integer.class, sheetId);
        return next == null ? 1 : next;
    }

    public Long insertFinalization(Long sheetId, int sequenceNo, Long finalizedBy,
                                   Long assignmentId, Instant finalizedAt) {
        return jdbc.queryForObject("""
                insert into grade_finalizations(grade_sheet_id, sequence_no, finalized_by, assignment_id, finalized_at, created_at)
                values (?, ?, ?, ?, ?, ?)
                returning id
                """, Long.class,
                sheetId, sequenceNo, finalizedBy, assignmentId,
                Timestamp.from(finalizedAt), Timestamp.from(finalizedAt));
    }

    public void insertFinalizationItem(Long finalizationId, Long studentId, Long criterionId,
                                       BigDecimal score, BigDecimal weightPercent,
                                       Long enteredBy, Instant createdAt) {
        jdbc.update("""
                insert into grade_finalization_items(
                    finalization_id, student_id, criterion_id, score, weight_percent, entered_by, created_at)
                values (?, ?, ?, ?, ?, ?, ?)
                """,
                finalizationId, studentId, criterionId, score, weightPercent, enteredBy,
                Timestamp.from(createdAt));
    }

    public void markSheetFinalized(Long sheetId, Long finalizationId, Instant finalizedAt) {
        jdbc.update("""
                update grade_sheets
                set status = 'FINALIZED',
                    version = version + 1,
                    current_finalization_id = ?,
                    finalized_at = ?,
                    review_required = false,
                    updated_at = ?
                where id = ?
                """,
                finalizationId, Timestamp.from(finalizedAt), Timestamp.from(finalizedAt), sheetId);
    }

    public Optional<FinalizationRow> findFinalizationById(Long finalizationId) {
        return jdbc.query("""
                select id, grade_sheet_id, sequence_no, finalized_by, assignment_id, finalized_at
                from grade_finalizations
                where id = ?
                """, GradingRepository::mapFinalization, finalizationId).stream().findFirst();
    }

    public List<FinalizationRow> findFinalizationsBySheetId(Long sheetId) {
        return jdbc.query("""
                select id, grade_sheet_id, sequence_no, finalized_by, assignment_id, finalized_at
                from grade_finalizations
                where grade_sheet_id = ?
                order by sequence_no asc, id asc
                """, GradingRepository::mapFinalization, sheetId);
    }

    public List<FinalizationItemRow> findFinalizationItemsByFinalizationIds(Collection<Long> finalizationIds) {
        if (finalizationIds.isEmpty()) {
            return List.of();
        }
        return namedJdbc.query("""
                select finalization_id, student_id, criterion_id, score, weight_percent, entered_by
                from grade_finalization_items
                where finalization_id in (:ids)
                order by finalization_id asc, student_id asc, criterion_id asc
                """, new MapSqlParameterSource("ids", finalizationIds),
                (rs, row) -> new FinalizationItemRow(
                        rs.getLong("finalization_id"),
                        rs.getLong("student_id"),
                        rs.getLong("criterion_id"),
                        rs.getBigDecimal("score"),
                        rs.getBigDecimal("weight_percent"),
                        rs.getLong("entered_by")));
    }

    public Map<Long, ReturnRow> findReturnsByFinalizationIds(Collection<Long> finalizationIds) {
        if (finalizationIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, ReturnRow> result = new HashMap<>();
        namedJdbc.query("""
                select finalization_id, returned_by, returned_at, reason
                from grade_returns
                where finalization_id in (:ids)
                """, new MapSqlParameterSource("ids", finalizationIds), rs -> {
            long fid = rs.getLong("finalization_id");
            result.put(fid, new ReturnRow(
                    fid,
                    rs.getLong("returned_by"),
                    rs.getTimestamp("returned_at").toInstant(),
                    rs.getString("reason")));
        });
        return result;
    }

    private static SheetRow mapSheet(ResultSet rs, int row) throws SQLException {
        return new SheetRow(
                rs.getLong("id"),
                rs.getLong("project_id"),
                rs.getLong("final_submission_id"),
                GradeSheetStatus.valueOf(rs.getString("status")),
                rs.getInt("version"),
                toInstant(rs.getTimestamp("finalized_at")),
                toInstant(rs.getTimestamp("published_at")),
                rs.getObject("published_by", Long.class),
                rs.getTimestamp("final_effective_closes_at").toInstant(),
                rs.getTimestamp("grading_started_at").toInstant(),
                rs.getObject("current_finalization_id", Long.class),
                rs.getObject("published_finalization_id", Long.class),
                rs.getLong("grading_assignment_id"),
                rs.getBoolean("review_required"));
    }

    private static ItemRow mapItem(ResultSet rs, int row) throws SQLException {
        return new ItemRow(
                rs.getLong("grade_sheet_id"),
                rs.getLong("student_id"),
                rs.getLong("criterion_id"),
                rs.getBigDecimal("score"),
                rs.getString("comment"),
                rs.getLong("entered_by"),
                rs.getObject("reviewed_assignment_id", Long.class),
                rs.getTimestamp("created_at").toInstant(),
                rs.getTimestamp("updated_at").toInstant());
    }

    private static FinalizationRow mapFinalization(ResultSet rs, int row) throws SQLException {
        return new FinalizationRow(
                rs.getLong("id"),
                rs.getLong("grade_sheet_id"),
                rs.getInt("sequence_no"),
                rs.getLong("finalized_by"),
                rs.getLong("assignment_id"),
                rs.getTimestamp("finalized_at").toInstant());
    }

    private static @Nullable Instant toInstant(@Nullable Timestamp ts) {
        return ts == null ? null : ts.toInstant();
    }
}
