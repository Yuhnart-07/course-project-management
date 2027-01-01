package vn.edu.ptit.courseproject.assessment.grading.infrastructure;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.assessment.contracts.query.AssessmentEvidenceQuery;
import vn.edu.ptit.courseproject.registration.contracts.dto.ProjectStatus;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;

public class JdbcAssessmentEvidence implements AssessmentEvidenceQuery {
    private final JdbcClient db;
    private final CurrentUser current;

    public JdbcAssessmentEvidence(JdbcClient db, CurrentUser current) {
        this.db = db;
        this.current = current;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void verify(Long projectId, Long assignmentId, ProjectStatus target, Long submissionId,
                       Long sheetId, Integer sheetVersion, Long finalizationId) {
        current.requireUserId();
        if (projectId == null || assignmentId == null || target == null
                || (target == ProjectStatus.FINAL_SUBMITTED && submissionId == null)
                || (target != ProjectStatus.FINAL_SUBMITTED && sheetId == null)
                || (target == ProjectStatus.GRADING && finalizationId == null && submissionId == null)
                || ((target == ProjectStatus.GRADED || target == ProjectStatus.COMPLETED) && finalizationId == null)) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        long project = projectId;
        long assignment = assignmentId;
        if (target == ProjectStatus.FINAL_SUBMITTED) {
            boolean ok = db.sql("""
                    select exists(
                        select 1 from submissions s
                        join milestones m on m.id = s.milestone_id
                        where s.id = ? and s.project_id = ? and m.type = 'FINAL'
                    )
                    """).params(submissionId, project).query(Boolean.class).single();
            if (!ok) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
            return;
        }
        if (target == ProjectStatus.GRADING && finalizationId == null) {
            boolean ok = db.sql("""
                    select exists(
                        select 1 from grade_sheets
                        where id = ? and project_id = ? and final_submission_id = ?
                          and grading_assignment_id = ? and status = 'DRAFT'
                    )
                    """).params(sheetId, project, submissionId, assignment)
                    .query(Boolean.class).single();
            if (!ok) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
            return;
        }
        record SheetSnapshot(long projectId, long assignmentId, String status, int version,
                             Long currentFinalizationId, Long publishedFinalizationId) {}
        SheetSnapshot sheet = db.sql("""
                select project_id, grading_assignment_id assignment_id, status, version,
                       current_finalization_id, published_finalization_id
                from grade_sheets where id = ?
                """).param(sheetId).query(SheetSnapshot.class).optional()
                .orElseThrow(() -> new ContractException(ErrorCode.INVALID_STATE));
        if (sheet.projectId() != project) {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
        Integer expectedBefore = sheetVersion;
        if (expectedBefore == null || sheet.version() != expectedBefore + 1) {
            throw new ContractException(ErrorCode.VERSION_CONFLICT);
        }
        if (target == ProjectStatus.GRADED) {
            if (!"FINALIZED".equals(sheet.status())) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
            if (sheet.assignmentId() != assignment
                    || !finalizationId.equals(sheet.currentFinalizationId())) {
                throw new ContractException(ErrorCode.VERSION_CONFLICT);
            }
            boolean finOk = db.sql("""
                    select exists(
                        select 1 from grade_finalizations
                        where id = ? and grade_sheet_id = ? and assignment_id = ?
                    )
                    """).params(finalizationId, sheetId, assignment)
                    .query(Boolean.class).single();
            if (!finOk) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
        } else if (target == ProjectStatus.GRADING) {
            if (!"DRAFT".equals(sheet.status()) || sheet.currentFinalizationId() != null) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
            boolean returnOk = db.sql("""
                    select exists(
                        select 1 from grade_returns r
                        join grade_finalizations gf on gf.id = r.finalization_id
                        where r.finalization_id = ? and gf.grade_sheet_id = ?
                    )
                    """).params(finalizationId, sheetId)
                    .query(Boolean.class).single();
            if (!returnOk) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
        } else if (target == ProjectStatus.COMPLETED) {
            if (!"PUBLISHED".equals(sheet.status())) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
            if (sheet.assignmentId() != assignment
                    || !finalizationId.equals(sheet.publishedFinalizationId())) {
                throw new ContractException(ErrorCode.VERSION_CONFLICT);
            }
            boolean finOk = db.sql("""
                    select exists(
                        select 1 from grade_finalizations
                        where id = ? and grade_sheet_id = ? and assignment_id = ?
                    )
                    """).params(finalizationId, sheetId, assignment)
                    .query(Boolean.class).single();
            if (!finOk) {
                throw new ContractException(ErrorCode.INVALID_STATE);
            }
        } else {
            throw new ContractException(ErrorCode.INVALID_STATE);
        }
    }
}
