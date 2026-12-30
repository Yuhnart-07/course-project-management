package vn.edu.ptit.courseproject.registration.group.domain;

/** BR02: check a class configuration and the effect of a first submission. */
public record GroupSizePolicy(int minMembers, int maxMembers) {

    public GroupSizePolicy {
        if (minMembers < 1 || maxMembers < minMembers) {
            throw new IllegalArgumentException("Invalid group size limits");
        }
    }

    public boolean canPartition(int students) {
        if (students < 0) {
            throw new IllegalArgumentException("Negative student count");
        }
        // Round up without overflowing when students is close to Integer.MAX_VALUE.
        int fewestGroups = students == 0 ? 0 : 1 + (students - 1) / maxMembers;
        return fewestGroups <= students / minMembers;
    }

    /**
     * Use a consistent class snapshot. Unlocked students include the submitting
     * group, other draft groups and ungrouped students. Call only on first submission.
     */
    public SizeCheck checkFirstSubmission(int unlockedStudents, int submittingMembers) {
        if (submittingMembers < 0 || submittingMembers > unlockedStudents) {
            throw new IllegalArgumentException("Inconsistent unlocked and submitting counts");
        }
        if (submittingMembers < minMembers || submittingMembers > maxMembers) {
            return SizeCheck.OUTSIDE_LIMITS;
        }
        return canPartition(unlockedStudents - submittingMembers)
                ? SizeCheck.WITHIN_LIMITS
                : SizeCheck.WITHIN_LIMITS_WITH_REMAINDER_WARNING;
    }

    public enum SizeCheck {
        OUTSIDE_LIMITS,
        WITHIN_LIMITS,
        WITHIN_LIMITS_WITH_REMAINDER_WARNING
    }
}
