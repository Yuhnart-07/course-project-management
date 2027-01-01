package vn.edu.ptit.courseproject.assessment.publication.infrastructure.persistence;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus;

/**
 * Truy cập dữ liệu kiểm tra, trả lại, công bố và kết quả đã công bố (V011–V014).
 * <p><strong>Ranh giới vật lý AT12.2:</strong> lớp này TUYỆT ĐỐI KHÔNG truy vấn bảng {@code grade_items}.
 */
public class PublicationRepository {

    public static final String OP_RETURN_GRADE = "RETURN_GRADE";
    public static final String OP_PUBLISH_GRADE = "PUBLISH_GRADE";

    public enum QueueTab {
        PENDING,
        PUBLISHED,
        RETURNED,
        ALL;

        public static QueueTab parse(@Nullable String raw) {
            if (raw == null || raw.isBlank()) {
                return PENDING;
            }
            return switch (raw.trim().toLowerCase()) {
                case "pending" -> PENDING;
                case "published" -> PUBLISHED;
                case "returned" -> RETURNED;
                case "all" -> ALL;
                default -> PENDING;
            };
        }

        public String slug() {
            return name().toLowerCase();
        }
    }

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

    public record QueueCounts(
            long pendingCount,
            long publishedCount,
            long returnedCount) {
    }

    public record QueueSheetRow(
            Long sheetId,
            Long projectId,
            GradeSheetStatus status,
            @Nullable Instant finalizedAt,
            @Nullable Instant publishedAt,
            @Nullable Long publishedBy,
            @Nullable Long latestFinalizationId,
            @Nullable Integer latestSequenceNo,
            @Nullable Long latestFinalizedBy,
            @Nullable Instant latestFinalizedAt,
            @Nullable Long latestReturnedBy,
            @Nullable Instant latestReturnedAt,
            boolean hasReturnHistory) {
    }

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;

    public PublicationRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.namedJdbc = new NamedParameterJdbcTemplate(jdbc);
    }

    public void lockRequest(long actorId, String operation, String idempotencyKey) {
        jdbc.query("select pg_advisory_xact_lock(hashtextextended(?, 0))", rs -> { },
                "publication:" + actorId + ":" + operation + ":" + idempotencyKey);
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
                """, PublicationRepository::mapSheet, projectId).stream().findFirst();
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
                """, PublicationRepository::mapSheet, projectId).stream().findFirst();
    }

    public Optional<String> milestoneType(Long classId, Long milestoneId) {
        return jdbc.queryForList("select type from milestones where class_id=? and id=?",
                String.class, classId, milestoneId).stream().findFirst();
    }

    public List<SheetRow> findPublishedSheetsByProjectIds(Collection<Long> projectIds, @Nullable Long milestoneId) {
        if (projectIds.isEmpty()) {
            return List.of();
        }
        return namedJdbc.query("""
                select id, project_id, final_submission_id, status, version,
                       finalized_at, published_at, published_by,
                       final_effective_closes_at, grading_started_at,
                       current_finalization_id, published_finalization_id,
                       grading_assignment_id, review_required
                from grade_sheets
                where project_id in (:ids)
                  and (cast(:milestone as bigint) is null or exists (
                      select 1 from submissions s where s.id=grade_sheets.final_submission_id
                      and s.milestone_id=:milestone and s.project_id=grade_sheets.project_id))
                  and status = 'PUBLISHED'
                  and published_finalization_id is not null
                  and published_at is not null
                order by project_id asc
                """, new MapSqlParameterSource("ids", projectIds).addValue("milestone", milestoneId),
                PublicationRepository::mapSheet);
    }

    public Optional<FinalizationRow> findFinalizationById(Long finalizationId) {
        return jdbc.query("""
                select id, grade_sheet_id, sequence_no, finalized_by, assignment_id, finalized_at
                from grade_finalizations
                where id = ?
                """, PublicationRepository::mapFinalization, finalizationId).stream().findFirst();
    }

    public List<FinalizationRow> findFinalizationsBySheetId(Long sheetId) {
        return jdbc.query("""
                select id, grade_sheet_id, sequence_no, finalized_by, assignment_id, finalized_at
                from grade_finalizations
                where grade_sheet_id = ?
                order by sequence_no asc, id asc
                """, PublicationRepository::mapFinalization, sheetId);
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
                """, new MapSqlParameterSource("ids", finalizationIds), PublicationRepository::mapFinalizationItem);
    }

    public List<FinalizationItemRow> findFinalizationItemsForStudent(Long finalizationId, Long studentId) {
        return jdbc.query("""
                select finalization_id, student_id, criterion_id, score, weight_percent, entered_by
                from grade_finalization_items
                where finalization_id = ? and student_id = ?
                order by criterion_id asc
                """, PublicationRepository::mapFinalizationItem, finalizationId, studentId);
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

    public boolean hasReturn(Long finalizationId) {
        Integer count = jdbc.queryForObject(
                "select count(*) from grade_returns where finalization_id = ?",
                Integer.class, finalizationId);
        return count != null && count > 0;
    }

    public void insertGradeReturn(Long finalizationId, Long returnedBy, Instant returnedAt, String reason) {
        jdbc.update("""
                insert into grade_returns(finalization_id, returned_by, returned_at, reason, created_at)
                values (?, ?, ?, ?, ?)
                """, finalizationId, returnedBy, Timestamp.from(returnedAt), reason, Timestamp.from(returnedAt));
    }

    public void markSheetReturnedToDraft(Long sheetId, Instant updatedAt) {
        jdbc.update("""
                update grade_sheets
                set status = 'DRAFT',
                    version = version + 1,
                    current_finalization_id = null,
                    finalized_at = null,
                    updated_at = ?
                where id = ?
                """, Timestamp.from(updatedAt), sheetId);
    }

    public void markSheetPublished(Long sheetId, Long finalizationId, Long publishedBy, Instant publishedAt) {
        jdbc.update("""
                update grade_sheets
                set status = 'PUBLISHED',
                    version = version + 1,
                    published_finalization_id = ?,
                    published_at = ?,
                    published_by = ?,
                    updated_at = ?
                where id = ?
                """,
                finalizationId,
                Timestamp.from(publishedAt),
                publishedBy,
                Timestamp.from(publishedAt),
                sheetId);
    }

    public QueueCounts countQueueCategories(@Nullable Collection<Long> filterProjectIds) {
        if (filterProjectIds != null && filterProjectIds.isEmpty()) {
            return new QueueCounts(0L, 0L, 0L);
        }
        String whereFilter = filterProjectIds == null ? "" : " where gs.project_id in (:projectIds) ";
        MapSqlParameterSource params = new MapSqlParameterSource();
        if (filterProjectIds != null) {
            params.addValue("projectIds", filterProjectIds);
        }
        return namedJdbc.queryForObject("""
                select
                    coalesce(sum(case when gs.status = 'FINALIZED' then 1 else 0 end), 0) as pending_count,
                    coalesce(sum(case when gs.status = 'PUBLISHED' then 1 else 0 end), 0) as published_count,
                    coalesce(sum(case when gs.status = 'DRAFT' and exists (
                        select 1 from grade_finalizations gf where gf.grade_sheet_id = gs.id
                    ) then 1 else 0 end), 0) as returned_count
                from grade_sheets gs
                """ + whereFilter, params, (rs, row) -> new QueueCounts(
                rs.getLong("pending_count"),
                rs.getLong("published_count"),
                rs.getLong("returned_count")));
    }

    public record QueuePageResult(List<QueueSheetRow> items, long total) {
    }

    public QueuePageResult findQueuePage(QueueTab tab,
                                         @Nullable Collection<Long> filterProjectIds,
                                         int offset,
                                         int limit) {
        if (filterProjectIds != null && filterProjectIds.isEmpty()) {
            return new QueuePageResult(List.of(), 0L);
        }
        String tabClause = switch (tab) {
            case PENDING -> "gs.status = 'FINALIZED'";
            case PUBLISHED -> "gs.status = 'PUBLISHED'";
            case RETURNED -> """
                    gs.status = 'DRAFT' and exists (
                        select 1 from grade_finalizations gf where gf.grade_sheet_id = gs.id
                    )""";
            case ALL -> """
                    (gs.status in ('FINALIZED', 'PUBLISHED') or exists (
                        select 1 from grade_finalizations gf where gf.grade_sheet_id = gs.id
                    ))""";
        };
        String where = "where " + tabClause
                + (filterProjectIds == null ? "" : " and gs.project_id in (:projectIds)");
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("offset", offset)
                .addValue("limit", limit);
        if (filterProjectIds != null) {
            params.addValue("projectIds", filterProjectIds);
        }
        Long total = namedJdbc.queryForObject(
                "select count(*) from grade_sheets gs " + where, params, Long.class);
        long safeTotal = total == null ? 0L : total;
        if (safeTotal == 0L) {
            return new QueuePageResult(List.of(), 0L);
        }
        List<QueueSheetRow> items = namedJdbc.query("""
                select gs.id as sheet_id,
                       gs.project_id,
                       gs.status,
                       gs.finalized_at,
                       gs.published_at,
                       gs.published_by,
                       lf.id as latest_finalization_id,
                       lf.sequence_no as latest_sequence_no,
                       lf.finalized_by as latest_finalized_by,
                       lf.finalized_at as latest_finalized_at,
                       lr.returned_by as latest_returned_by,
                       lr.returned_at as latest_returned_at,
                       exists (
                           select 1
                           from grade_finalizations gf2
                           join grade_returns gr2 on gr2.finalization_id = gf2.id
                           where gf2.grade_sheet_id = gs.id
                       ) as has_return_history
                from grade_sheets gs
                left join lateral (
                    select gf.id, gf.sequence_no, gf.finalized_by, gf.finalized_at
                    from grade_finalizations gf
                    where gf.grade_sheet_id = gs.id
                    order by gf.sequence_no desc, gf.id desc
                    limit 1
                ) lf on true
                left join lateral (
                    select gr.returned_by, gr.returned_at
                    from grade_finalizations gf
                    join grade_returns gr on gr.finalization_id = gf.id
                    where gf.grade_sheet_id = gs.id
                    order by gr.returned_at desc, gf.sequence_no desc
                    limit 1
                ) lr on true
                """ + where + """
                 order by coalesce(gs.published_at, lr.returned_at, gs.finalized_at, gs.updated_at) desc, gs.id desc
                limit :limit offset :offset
                """, params, (rs, row) -> new QueueSheetRow(
                rs.getLong("sheet_id"),
                rs.getLong("project_id"),
                GradeSheetStatus.valueOf(rs.getString("status")),
                toInstant(rs.getTimestamp("finalized_at")),
                toInstant(rs.getTimestamp("published_at")),
                rs.getObject("published_by", Long.class),
                rs.getObject("latest_finalization_id", Long.class),
                rs.getObject("latest_sequence_no", Integer.class),
                rs.getObject("latest_finalized_by", Long.class),
                toInstant(rs.getTimestamp("latest_finalized_at")),
                rs.getObject("latest_returned_by", Long.class),
                toInstant(rs.getTimestamp("latest_returned_at")),
                rs.getBoolean("has_return_history")));
        return new QueuePageResult(items, safeTotal);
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

    private static FinalizationRow mapFinalization(ResultSet rs, int row) throws SQLException {
        return new FinalizationRow(
                rs.getLong("id"),
                rs.getLong("grade_sheet_id"),
                rs.getInt("sequence_no"),
                rs.getLong("finalized_by"),
                rs.getLong("assignment_id"),
                rs.getTimestamp("finalized_at").toInstant());
    }

    private static FinalizationItemRow mapFinalizationItem(ResultSet rs, int row) throws SQLException {
        return new FinalizationItemRow(
                rs.getLong("finalization_id"),
                rs.getLong("student_id"),
                rs.getLong("criterion_id"),
                rs.getBigDecimal("score"),
                rs.getBigDecimal("weight_percent"),
                rs.getLong("entered_by"));
    }

    private static @Nullable Instant toInstant(@Nullable Timestamp ts) {
        return ts == null ? null : ts.toInstant();
    }
}
