package vn.edu.ptit.courseproject.assessment.submission.application;

import java.security.MessageDigest;
import java.util.HexFormat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import vn.edu.ptit.courseproject.assessment.submission.support.SubmissionTestSupport;
import vn.edu.ptit.courseproject.support.seed.*;
import static org.assertj.core.api.Assertions.*;
import static vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport.FIXED_NOW;

@Import(SubmissionTestSupport.Dependencies.class)
class SubmissionSeedIntegrationTest extends SubmissionTestSupport {
    @Autowired SubmissionHistoryService history;

    @Override @BeforeEach protected void seed() {
        control.now = FIXED_NOW;
    }

    private void verifyRestoredFiles() throws Exception {
        // No writer is active while the paired snapshot is taken.
        var snapshot = storageParent.resolve("snapshot");
        var restoredStore = new vn.edu.ptit.courseproject.assessment.submission.infrastructure.storage.LocalSubmissionStorage(snapshot);
        try (var files = java.nio.file.Files.list(storageParent.resolve("private/submissions"))) {
            for (var file : files.toList()) {
                java.nio.file.Files.copy(file, snapshot.resolve("submissions").resolve(file.getFileName()));
            }
        }
        assertThat(POSTGRES.execInContainer("pg_dump", "-U", POSTGRES.getUsername(), "-Fc", "-f", "/tmp/submission.dump",
                POSTGRES.getDatabaseName()).getExitCode()).isZero();
        assertThat(POSTGRES.execInContainer("createdb", "-U", POSTGRES.getUsername(), "submission_restore").getExitCode()).isZero();
        assertThat(POSTGRES.execInContainer("pg_restore", "-U", POSTGRES.getUsername(), "--exit-on-error",
                "-d", "submission_restore", "/tmp/submission.dump").getExitCode()).isZero();
        var restored = new org.springframework.jdbc.core.JdbcTemplate(new org.springframework.jdbc.datasource.DriverManagerDataSource(
                POSTGRES.getJdbcUrl().replace("/" + POSTGRES.getDatabaseName(), "/submission_restore"),
                POSTGRES.getUsername(), POSTGRES.getPassword()));
        var sql = "select id, project_id, version_no, storage_key, checksum_sha256, size_bytes from submissions order by id";
        var rows = restored.queryForList(sql);
        assertThat(rows).isNotEmpty().isEqualTo(jdbc.queryForList(sql));
        for (var file : rows) {
            restoredStore.verify((String)file.get("storage_key"), (Long)file.get("size_bytes"),
                    (String)file.get("checksum_sha256"));
        }
    }

    @Test void downloadsCpm01VersionsOfBothClassesThroughHistoryService() throws Exception {
        new SeedImporter(jdbc.getDataSource(), new BCryptPasswordEncoder(4)).load(
                new SeedSettings(storageParent.resolve("private"), FIXED_NOW, java.util.UUID.randomUUID().toString()));
        verifyRestoredFiles();
        // Model the completed first-login flow on this isolated copy of CPM01.
        jdbc.update("update accounts set must_change_password=false where enabled and must_change_password");
        for (String code : new String[]{"L05", "L06"}) {
            var files = jdbc.queryForList("""
                    select s.project_id,s.id,(select gm.student_id from projects p join group_members gm on gm.group_id=p.group_id
                        join accounts a on a.user_id=gm.student_id and a.enabled where p.id=s.project_id and gm.ended_at is null
                        order by gm.student_id limit 1) as member_id,s.checksum_sha256,s.size_bytes
                    from submissions s join milestones m on m.id=s.milestone_id
                    join course_classes c on c.id=m.class_id where c.code=? order by s.version_no
                    """, code);
            assertThat(files).isNotEmpty();
            for (var file : files) {
                as((Long) file.get("member_id"));
                long project = (Long) file.get("project_id");
                assertThat(history.history(project).milestones()).isNotEmpty();
                var download = history.download(project, (Long) file.get("id"));
                try (var stream = download.input()) {
                    byte[] bytes = stream.readAllBytes();
                    assertThat((long)bytes.length).isEqualTo(file.get("size_bytes"));
                    assertThat(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)))
                            .isEqualTo(file.get("checksum_sha256"));
                }
            }
        }
        var next = jdbc.queryForMap("""
                select p.id,p.version,s.submitted_by,s.milestone_id,m.due_at,s.version_no,a.id assignment_id
                from submissions s join projects p on p.id=s.project_id join milestones m on m.id=s.milestone_id
                join course_classes c on c.id=m.class_id join supervisor_assignments a on a.project_id=p.id and a.ended_at is null
                join accounts ac on ac.user_id=s.submitted_by and ac.enabled
                where m.type='PROGRESS' and c.status='ACTIVE' and p.status in ('IN_PROGRESS','FINAL_SUBMITTED')
                and not exists(select from grade_sheets g where g.project_id=p.id)
                order by s.version_no desc limit 1
                """);
        as((Long)next.get("submitted_by"));
        control.now = jdbc.queryForObject("select due_at from milestones where id=?", java.sql.Timestamp.class,
                next.get("milestone_id")).toInstant();
        var input = new vn.edu.ptit.courseproject.assessment.submission.application.dto.SubmissionInput(
                (Long)next.get("id"), (Long)next.get("milestone_id"),
                vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType.PROGRESS,
                (Long)next.get("assignment_id"), (Integer)next.get("version"), (Integer)next.get("version_no"),
                "v2." + java.util.UUID.randomUUID(), "", null, "report.zip", "application/zip");
        assertThat(send(input, 1).version()).isEqualTo(input.milestoneVersion() + 1);
    }
}
