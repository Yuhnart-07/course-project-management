package vn.edu.ptit.courseproject.assessment.publication.application;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import vn.edu.ptit.courseproject.assessment.contracts.dto.PublishedRow;
import vn.edu.ptit.courseproject.assessment.publication.support.PublicationTestSupport;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.pagination.PageRequest;
import vn.edu.ptit.courseproject.shared.pagination.ReportFilter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport.*;

class PublishedResultQueryIntegrationTest extends PublicationTestSupport {

    @Test
    void enforcesPersonalResultBeforeAndAfterPublicationAndForOutOfScopeMemberAt13_2() {
        // Before publication -> student gets Optional.empty()
        as(SV1_ID);
        assertThat(publishedResultQuery.getPersonalResult(PROJECT_A_ID)).isEmpty();
        // Outsider student denied
        as(SV_OUTSIDE_ID);
        assertThatThrownBy(() -> publishedResultQuery.getPersonalResult(PROJECT_A_ID))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.ACCESS_DENIED));

        // Publish Group A
        as(ADMIN_ID);
        publicationService.publishGradeSheet(
                PROJECT_A_ID, finalizationA1Id, ASSIGNMENT_A_ID, projectAVersion, sheetAVersion, "q-pub-a");

        // SV1 sees own result (8.20); mark SV2 in_scope = false -> SV2 still sees own locked published result (8.01)
        jdbc.update("update class_students set in_scope = false where class_id = ? and student_id = ?", CLASS_ID, SV2_ID);
        as(SV1_ID);
        assertThat(publishedResultQuery.getPersonalResult(PROJECT_A_ID)).hasValueSatisfying(res -> {
            assertThat(res.projectId()).isEqualTo(PROJECT_A_ID);
            assertThat(res.finalizationId()).isEqualTo(finalizationA1Id);
            assertThat(res.total()).isEqualByComparingTo("8.20");
        });
        as(SV2_ID);
        assertThat(publishedResultQuery.getPersonalResult(PROJECT_A_ID)).hasValueSatisfying(res ->
                assertThat(res.total()).isEqualByComparingTo("8.01"));

        // ADMIN and Lecturer denied personal result
        as(ADMIN_ID);
        assertThatThrownBy(() -> publishedResultQuery.getPersonalResult(PROJECT_A_ID))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.ACCESS_DENIED));
    }

    @Test
    void supportsSearchExportSummaryPermissionsAndConsistentPaginationAt15AndAt21_1() {
        as(ADMIN_ID);
        // Empty before publication
        var emptySummary = publishedResultQuery.getPublishedResultSummary(CLASS_ID, new ReportFilter(null, null, null));
        assertThat(emptySummary.projectCount()).isZero();
        assertThat(emptySummary.studentCount()).isZero();
        assertThat(emptySummary.aggregates()).isEmpty();

        publicationService.publishGradeSheet(
                PROJECT_A_ID, finalizationA1Id, ASSIGNMENT_A_ID, projectAVersion, sheetAVersion, "q-pub-a2");

        // ADMIN can search & summarize, CANNOT export CSV (§3.3)
        var filter = new ReportFilter("PUBLISHED", null, null);
        var adminPage = publishedResultQuery.searchPublishedResults(CLASS_ID, filter, new PageRequest(0, 10, "total", true));
        assertThat(adminPage.total()).isEqualTo(2);
        assertThat(adminPage.items()).extracting(PublishedRow::total)
                .usingElementComparator(BigDecimal::compareTo)
                .containsExactly(new BigDecimal("8.20"), new BigDecimal("8.01"));
        assertThatThrownBy(() -> publishedResultQuery.getPublishedResultsForExport(CLASS_ID, filter, new PageRequest(0, 10, null, false)))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.ACCESS_DENIED));

        Long last = jdbc.queryForObject("select id from milestones where class_id=? and type='FINAL'",
                Long.class, CLASS_ID);
        assertThat(publishedResultQuery.getPublishedResultSummary(CLASS_ID,
                new ReportFilter(null, last, null)).studentCount()).isEqualTo(2);
        assertThatThrownBy(() -> publishedResultQuery.getPublishedResultSummary(CLASS_ID,
                new ReportFilter(null, -1L, null)))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.ACCESS_DENIED));

        // Rejects DRAFT status filter
        assertThatThrownBy(() -> publishedResultQuery.searchPublishedResults(
                CLASS_ID, new ReportFilter("DRAFT", null, null), new PageRequest(0, 10, null, false)))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.VALIDATION_FAILED));

        // Summary returns 7 keys (v1.1): totals [8.01, 8.20] -> avg 8.11, median 8.11
        var summary = publishedResultQuery.getPublishedResultSummary(CLASS_ID, filter);
        assertThat(summary.projectCount()).isEqualTo(1);
        assertThat(summary.studentCount()).isEqualTo(2);
        assertThat(summary.aggregates())
                .containsOnlyKeys("averageTotal", "medianTotal", "minTotal", "maxTotal",
                        "averageProgress", "averageProduct", "averageReport")
                .containsEntry("minTotal", new BigDecimal("8.01"))
                .containsEntry("maxTotal", new BigDecimal("8.20"))
                .containsEntry("averageTotal", new BigDecimal("8.11"))
                .containsEntry("medianTotal", new BigDecimal("8.11"));

        // Final supervisor (ADVISOR_ID) can search & export across pages deterministically (AT15, AT21.1)
        as(ADVISOR_ID);
        var p0 = publishedResultQuery.getPublishedResultsForExport(CLASS_ID, filter, new PageRequest(0, 1, "studentCode", false));
        var p1 = publishedResultQuery.getPublishedResultsForExport(CLASS_ID, filter, new PageRequest(1, 1, "studentCode", false));
        assertThat(p0.total()).isEqualTo(2);
        assertThat(p1.total()).isEqualTo(2);
        Set<Long> seen = new HashSet<>();
        seen.add(p0.items().get(0).studentId());
        seen.add(p1.items().get(0).studentId());
        assertThat(seen).containsExactlyInAnyOrder(SV1_ID, SV2_ID);

        // Other unrelated lecturer denied search & export
        as(OTHER_LECTURER_ID);
        assertThatThrownBy(() -> publishedResultQuery.searchPublishedResults(CLASS_ID, filter, new PageRequest(0, 10, null, false)))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.ACCESS_DENIED));
        assertThatThrownBy(() -> publishedResultQuery.getPublishedResultsForExport(CLASS_ID, filter, new PageRequest(0, 10, null, false)))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.ACCESS_DENIED));
    }

    @Test
    void avoidsNPlusOneQueriesWhenScalingFrom2To20CompletedProjects() {
        jdbc.execute("create extension if not exists pg_stat_statements");
        as(ADMIN_ID);
        publicationService.publishGradeSheet(
                PROJECT_A_ID, finalizationA1Id, ASSIGNMENT_A_ID, projectAVersion, sheetAVersion, "n1-pub-a");

        // Measure with 1 published project
        long sqlSmall = measureSearchSelects();

        // Add 19 more completed & published projects
        long topicId = jdbc.queryForObject("select topic_id from projects where id = ?", Long.class, PROJECT_A_ID);
        Instant base = finalClosesAt.plusSeconds(100);
        for (int i = 1; i <= 19; i++) {
            long uid = 5000L + i;
            long gid = 6000L + i;
            long pid = 7000L + i;
            long aid = 8000L + i;
            long subId = 9100L + i;
            long sid = 9200L + i;
            long fid = 9300L + i;
            jdbc.update("insert into users(id, email, full_name, user_type, created_at, updated_at) values (?, ?, ?, 'STUDENT', now(), now())",
                    uid, "sv" + uid + "@ptit.edu.vn", "SV " + uid);
            jdbc.update("insert into accounts(user_id, username, password_hash, must_change_password, enabled, created_at, updated_at) values (?, ?, '$2a$10$h', false, true, now(), now())",
                    uid, "sv" + uid);
            jdbc.update("insert into student_profiles(user_id, student_code, created_at, updated_at) values (?, ?, now(), now())",
                    uid, "SV" + uid);
            jdbc.update("insert into class_students(class_id, student_id, in_scope, created_at, updated_at) values (?, ?, true, now(), now())",
                    CLASS_ID, uid);
            jdbc.update("insert into student_groups(id, class_id, name, leader_id, membership_locked_at, created_at, updated_at) values (?, ?, ?, ?, now(), now(), now())",
                    gid, CLASS_ID, "N" + i, uid);
            jdbc.update("insert into group_members(id, group_id, class_id, student_id, joined_at, created_at, updated_at) values (?, ?, ?, ?, now(), now(), now())",
                    9400L + i, gid, CLASS_ID, uid);
            jdbc.update("insert into projects(id, group_id, topic_id, status, version, created_at, updated_at) values (?, ?, ?, 'COMPLETED', 4, now(), now())",
                    pid, gid, topicId);
            jdbc.update("insert into supervisor_assignments(id, project_id, lecturer_id, assigned_by, started_at, ended_at, created_at, updated_at) values (?, ?, ?, ?, ?, ?, now(), now())",
                    aid, pid, ADVISOR_ID, COORD_ID, Timestamp.from(base.minusSeconds(3600)), Timestamp.from(base));
            jdbc.update("""
                    insert into submissions(id, project_id, milestone_id, version_no, submitted_by, submitted_at, is_late,
                                            description, original_filename, storage_key, media_type, size_bytes, checksum_sha256,
                                            effective_opens_at, effective_due_at, effective_closes_at, created_at)
                    values (?, ?, ?, 1, ?, ?, false, 'desc', 'f.zip', ?, 'application/zip', 100, ?, ?, ?, ?, now())
                    """, subId, pid, finalId, uid, Timestamp.from(FIXED_NOW.plusSeconds(100)), "k" + i, "0".repeat(64),
                    Timestamp.from(Instant.parse("2026-11-15T00:00:00Z")),
                    Timestamp.from(FIXED_NOW.plusSeconds(3600)),
                    Timestamp.from(finalClosesAt));
            jdbc.update("""
                    insert into grade_sheets(id, project_id, final_submission_id, grading_assignment_id,
                                             final_effective_closes_at, grading_started_at, status, version, created_at, updated_at)
                    values (?, ?, ?, ?, ?, ?, 'DRAFT', 0, now(), now())
                    """, sid, pid, subId, aid, Timestamp.from(finalClosesAt), Timestamp.from(base));
            jdbc.update("insert into grade_finalizations(id, grade_sheet_id, sequence_no, finalized_by, assignment_id, finalized_at, created_at) values (?, ?, 1, ?, ?, ?, now())",
                    fid, sid, ADVISOR_ID, aid, Timestamp.from(base));
            jdbc.update("""
                    insert into grade_finalization_items(finalization_id, student_id, criterion_id, score, weight_percent, entered_by, created_at)
                    values (?, ?, ?, 8.00, 20, ?, now()),
                           (?, ?, ?, 8.00, 50, ?, now()),
                           (?, ?, ?, 8.00, 30, ?, now())
                    """, fid, uid, progressCriterionId, ADVISOR_ID,
                    fid, uid, productCriterionId, ADVISOR_ID,
                    fid, uid, reportCriterionId, ADVISOR_ID);
            jdbc.update("""
                    update grade_sheets
                    set status='PUBLISHED', version=2, current_finalization_id=?, published_finalization_id=?,
                        finalized_at=?, published_at=?, published_by=?, updated_at=now()
                    where id=?
                    """, fid, fid, Timestamp.from(base), Timestamp.from(base), ADMIN_ID, sid);
        }

        long sqlLarge = measureSearchSelects();
        assertThat(sqlLarge).isEqualTo(sqlSmall);
    }

    @Test
    void blocksReplacedSupervisorWhileAllowingFinalSupervisorAfterPublication_TP4() {
        // Insert an earlier ended assignment for OTHER_LECTURER_ID before ADVISOR_ID took over
        jdbc.update("""
                insert into supervisor_assignments(id, project_id, lecturer_id, assigned_by, started_at, ended_at, reason, created_at, updated_at)
                values (9950, ?, ?, ?, '2026-10-05T00:00:00Z', '2026-10-10T00:00:00Z', 'Thay GVHD', now(), now())
                """, PROJECT_A_ID, OTHER_LECTURER_ID, COORD_ID);

        as(ADMIN_ID);
        publicationService.publishGradeSheet(
                PROJECT_A_ID, finalizationA1Id, ASSIGNMENT_A_ID, projectAVersion, sheetAVersion, "tp4-pub-a");

        var filter = new ReportFilter(null, null, null);
        var pageReq = new PageRequest(0, 10, "studentCode", false);

        // Final supervisor (ADVISOR_ID) can search and export (AT21.1)
        as(ADVISOR_ID);
        assertThat(publishedResultQuery.searchPublishedResults(CLASS_ID, filter, pageReq).total()).isEqualTo(2);
        assertThat(publishedResultQuery.getPublishedResultsForExport(CLASS_ID, filter, pageReq).total()).isEqualTo(2);

        // Replaced supervisor (OTHER_LECTURER_ID) is DENIED both search and export (AT21.1)
        as(OTHER_LECTURER_ID);
        assertThatThrownBy(() -> publishedResultQuery.searchPublishedResults(CLASS_ID, filter, pageReq))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.ACCESS_DENIED));
        assertThatThrownBy(() -> publishedResultQuery.getPublishedResultsForExport(CLASS_ID, filter, pageReq))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.ACCESS_DENIED));
    }

    private long measureSearchSelects() {
        jdbc.queryForObject("select pg_stat_statements_reset()", String.class);
        publishedResultQuery.searchPublishedResults(CLASS_ID, new ReportFilter(null, null, null),
                new PageRequest(0, 50, "studentCode", false));
        Long calls = jdbc.queryForObject("""
                select coalesce(sum(calls), 0)
                from pg_stat_statements
                where lower(query) like 'select%'
                  and query not like '%pg_stat_statements%'
                """, Long.class);
        return calls == null ? 0L : calls;
    }
}
