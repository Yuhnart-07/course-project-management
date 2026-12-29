CREATE UNIQUE INDEX uq_coordinator_assignments_active
    ON coordinator_assignments (class_id)
    WHERE ended_at IS NULL;

CREATE UNIQUE INDEX uq_group_members_active
    ON group_members (class_id, student_id)
    WHERE ended_at IS NULL;

CREATE UNIQUE INDEX uq_group_invitations_active
    ON group_invitations (group_id, invited_student_id)
    WHERE status = 'PENDING';

CREATE UNIQUE INDEX uq_supervisor_assignments_active
    ON supervisor_assignments (project_id)
    WHERE ended_at IS NULL;

CREATE UNIQUE INDEX uq_milestones_active
    ON milestones (class_id)
    WHERE type = 'FINAL';

CREATE UNIQUE INDEX uq_business_exceptions_active
    ON business_exceptions (class_id, project_id, student_id, exception_type) NULLS NOT DISTINCT
    WHERE resolved_at IS NULL;
