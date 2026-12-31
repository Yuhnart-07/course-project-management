package vn.edu.ptit.courseproject.assessment.integration;

import java.util.UUID;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.pagination.PageRequest;
import vn.edu.ptit.courseproject.shared.pagination.ReportFilter;
import vn.edu.ptit.courseproject.support.fixtures.ConsumerFixtures;
import vn.edu.ptit.courseproject.support.seed.SeedImporter;
import vn.edu.ptit.courseproject.support.seed.SeedSettings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Kiểm chứng đồng thời provider thật M1 & M2 trên bộ dữ liệu seed {@code CPM01} (PostgreSQL 18.7).
 */
class M1M2SeedCpm01IntegrationTest extends M1M2IntegrationTestSupport {

    @Autowired DataSource dataSource;

    @Override
    protected void seedBaseClass() {
        // Không chèn dữ liệu cơ bản — dùng trực tiếp bộ dữ liệu CPM01 từ SeedImporter.
    }

    @Test
    void realM1AndM2ProvidersAgreeOnSeededClassesL04L05AndL06() throws Exception {
        control.now = ConsumerFixtures.T;
        new SeedImporter(dataSource, new BCryptPasswordEncoder(4))
                .load(new SeedSettings(storageParent.resolve("cpm01-m1m2"), ConsumerFixtures.T, UUID.randomUUID().toString()));

        long adminId = userId("admin01");
        long l05 = classId("L05");
        long l06 = classId("L06");
        long gv07 = userId("gv07");
        long gv08 = userId("gv08");
        long l05Group1 = projectId("L05", "Nhóm 1");
        long l05Group4 = projectId("L05", "Nhóm 4");

        // L05 Nhóm 1: GV07 từng bị thay bởi GV08 (GV07 chỉ còn quyền điều phối lớp nếu là coordinator)
        as(gv08);
        assertThat(projectQuery.getProject(l05Group1).status()).isNotNull();
        assertThat(assignmentQuery.getCurrentAssignment(l05Group1))
                .hasValueSatisfying(a -> assertThat(a.lecturerId()).isEqualTo(gv08));

        // L05 Nhóm 4: GRADING do GV07 chấm
        as(gv07);
        assertThat(projectQuery.getProject(l05Group4).status()).isEqualTo(ProjectStatus.GRADING);
        assertThat(gradingQuery.getGradingStatus(l05Group4).status()).isEqualTo(GradeSheetStatus.DRAFT);

        // L06 (CLOSED): 5 COMPLETED (PUBLISHED), 1 NOT_COMPLETED, sv19 chưa tham gia
        as(adminId);
        var l06Readiness = projectQuery.getClosureReadiness(l06);
        assertThat(l06Readiness.pendingProjectIds()).isEmpty();
        assertThat(l06Readiness.unresolvedStudentIds()).isEmpty();
        assertThat(l06Readiness.duplicateStudentIds()).isEmpty();
        assertThat(l06Readiness.activeAssignmentIds()).isEmpty();
        assertThat(l06Readiness.exceptionIds()).isEmpty();

        var l06Pub = publishedResultQuery.searchPublishedResults(l06, new ReportFilter(null, null, null),
                new PageRequest(0, 50, "studentCode", false));
        assertThat(l06Pub.total()).isPositive();
        var l06Sub = submissionQuery.getClassSubmissionSummary(l06, new ReportFilter(null, null, null));
        assertThat(l06Sub.byMilestone()).isNotEmpty();
        var l06Grd = gradingQuery.getClassGradingSummary(l06, new ReportFilter(null, null, null));
        assertThat(l06Grd.countsByStatus().get(GradeSheetStatus.PUBLISHED)).isEqualTo(5L);

        // Kiểm tra chặn quyền: SV chưa tham gia (sv19) không xem được thống kê lớp L06
        long sv19 = userId("sv19");
        as(sv19);
        assertThatThrownBy(() -> publishedResultQuery.searchPublishedResults(l06, new ReportFilter(null, null, null),
                new PageRequest(0, 10, "studentCode", false)))
                .isInstanceOfSatisfying(ContractException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.ACCESS_DENIED));
    }

    private long userId(String username) {
        return jdbc.queryForObject("select user_id from accounts where username = ?", Long.class, username);
    }

    private long classId(String code) {
        return jdbc.queryForObject("select id from course_classes where code = ?", Long.class, code);
    }

    private long projectId(String classCode, String groupName) {
        return jdbc.queryForObject("""
                select p.id from projects p
                join student_groups g on g.id = p.group_id
                join course_classes c on c.id = g.class_id
                where c.code = ? and g.name = ?
                """, Long.class, classCode, groupName);
    }
}
