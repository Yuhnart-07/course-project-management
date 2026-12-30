package vn.edu.ptit.courseproject.registration.group.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.edu.ptit.courseproject.registration.group.domain.GroupSizePolicy.SizeCheck.OUTSIDE_LIMITS;
import static vn.edu.ptit.courseproject.registration.group.domain.GroupSizePolicy.SizeCheck.WITHIN_LIMITS;
import static vn.edu.ptit.courseproject.registration.group.domain.GroupSizePolicy.SizeCheck.WITHIN_LIMITS_WITH_REMAINDER_WARNING;

import org.junit.jupiter.api.Test;

class GroupSizePolicyTest {
    private final GroupSizePolicy policy = new GroupSizePolicy(2, 3);

    @Test
    void fixedSizeRequiresExactDivisibility() {
        var triples = new GroupSizePolicy(3, 3);
        assertFalse(triples.canPartition(40));
        assertTrue(triples.canPartition(39));
        assertTrue(triples.canPartition(0));
    }

    @Test
    void at03_1_allowsMinimumSizeAndNoRemainder() {
        assertEquals(WITHIN_LIMITS, policy.checkFirstSubmission(4, 2));
        assertEquals(WITHIN_LIMITS, policy.checkFirstSubmission(2, 2));
    }

    @Test
    void at03_3_blocksInvalidSizeEvenWhenRemainderIsFeasible() {
        assertEquals(OUTSIDE_LIMITS, policy.checkFirstSubmission(4, 1));
        assertEquals(OUTSIDE_LIMITS, policy.checkFirstSubmission(6, 4));
    }

    @Test
    void at03_4_warnsWithoutBlockingWhenOneStudentRemains() {
        assertEquals(WITHIN_LIMITS_WITH_REMAINDER_WARNING,
                policy.checkFirstSubmission(40 - 12 * 3, 3));
    }

    @Test
    void at03_5_noWarningWhenTwoStudentsRemain() {
        assertEquals(WITHIN_LIMITS, policy.checkFirstSubmission(41 - 12 * 3, 3));
    }

    @Test
    void detectsGapEvenWhenRemainderExceedsMinimumSize() {
        assertFalse(new GroupSizePolicy(4, 5).canPartition(7));
        assertTrue(new GroupSizePolicy(4, 5).canPartition(9));
        assertTrue(policy.canPartition(Integer.MAX_VALUE));
    }

    @Test
    void rejectsInvalidConfigurationAndInconsistentCounts() {
        assertThrows(IllegalArgumentException.class, () -> new GroupSizePolicy(0, 3));
        assertThrows(IllegalArgumentException.class, () -> new GroupSizePolicy(3, 2));
        assertThrows(IllegalArgumentException.class, () -> policy.canPartition(-1));
        assertThrows(IllegalArgumentException.class, () -> policy.checkFirstSubmission(2, 3));
        assertThrows(IllegalArgumentException.class, () -> policy.checkFirstSubmission(2, -1));
    }
}
