package vn.edu.ptit.courseproject.academic.courseclass.domain;

import org.jspecify.annotations.NullMarked;

/** Kiểm tra tính khả thi phân chia sĩ số nhóm theo §3.5 và AT18.5. */
@NullMarked
public final class GroupSizeFeasibility {
    private GroupSizeFeasibility() {
    }

    /**
     * Số lượng sinh viên N có thể chia hết thành k nhóm (mỗi nhóm từ minMembers đến maxMembers)
     * khi và chỉ khi tồn tại số nguyên dương k sao cho k * minMembers <= N <= k * maxMembers,
     * tương đương ceil(N / maxMembers) <= floor(N / minMembers).
     */
    public static boolean isFeasible(long studentCount, int minMembers, int maxMembers) {
        if (studentCount <= 0 || minMembers <= 0 || minMembers > maxMembers) {
            return false;
        }
        long minGroups = (studentCount + maxMembers - 1) / maxMembers;
        long maxGroups = studentCount / minMembers;
        return minGroups <= maxGroups;
    }
}
