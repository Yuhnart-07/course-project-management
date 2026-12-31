package vn.edu.ptit.courseproject.assessment.milestone.infrastructure.persistence;

import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Hỗ trợ lấy khóa bi quan đúng thứ tự toàn cục giữa M1 ({@code assessment}) và M2 ({@code registration})
 * nhằm triệt tiêu deadlock AB–BA và race condition (ví dụ AT07.4, AT06.2, AT12.8).
 *
 * <p>Thứ tự khóa toàn cục:
 * (0) advisory lock chống gửi lặp → (1) khóa lớp {@code registration:<classId>} →
 * (2) {@code projects FOR UPDATE} (ID tăng dần) → (3) {@code supervisor_assignments} →
 * (4) {@code milestones FOR UPDATE} (ID tăng dần) → (5) {@code submissions} →
 * (6) {@code grade_sheets FOR UPDATE} → (7) {@code business_exceptions}.
 */
public class AssessmentProjectLock {

    private final JdbcTemplate jdbc;

    public AssessmentProjectLock(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Lấy khóa tư vấn cấp lớp khớp với {@code GroupStore.lockClass} của M2. */
    public void lockClassScope(Long classId) {
        jdbc.query("select pg_advisory_xact_lock(hashtextextended('registration:' || cast(? as text), 0))",
                rs -> { }, classId);
    }

    /** Khóa một hồ sơ đồ án ({@code projects FOR UPDATE}) trước khi khóa mốc nộp hoặc bảng điểm. */
    public void lockProject(Long projectId) {
        jdbc.query("select id from projects where id = ? for update", rs -> { }, projectId);
    }

    /** Khóa toàn bộ hồ sơ chưa giải tán của lớp theo thứ tự ID tăng dần (dùng khi gia hạn chung toàn lớp). */
    public void lockClassProjects(Long classId) {
        jdbc.query("""
                select p.id
                from projects p
                join student_groups g on g.id = p.group_id
                where g.class_id = ? and g.dissolved_at is null
                order by p.id asc
                for update of p
                """, rs -> { }, classId);
    }
}
