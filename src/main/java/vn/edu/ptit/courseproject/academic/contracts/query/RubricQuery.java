package vn.edu.ptit.courseproject.academic.contracts.query;

import org.jspecify.annotations.NullMarked;
import vn.edu.ptit.courseproject.academic.contracts.dto.Rubric;

/** Lấy ngữ cảnh từ máy chủ và lọc theo quyền trước khi trả dữ liệu. */
@NullMarked
public interface RubricQuery {

    /** Sinh viên thuộc lớp được xem trước khi có nhóm và sau khi khóa. criteria gồm criterionId, code, name, weightPercent. */
    Rubric getRubric(Long classId);

    /** Phục vụ chấm. Đủ PROGRESS, PRODUCT, REPORT, trọng số dương tổng 100 và có dấu khóa. Sai điều kiện trả INVALID_STATE. */
    Rubric getLockedRubric(Long classId);

    java.util.Map<Long, vn.edu.ptit.courseproject.academic.contracts.dto.CriterionCode> getPublishedCriterionCodes(Long classId, Long projectId);
}
