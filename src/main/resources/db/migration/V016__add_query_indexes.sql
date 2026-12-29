CREATE INDEX ix_course_classes_semester_id_status ON course_classes (semester_id, status);

CREATE INDEX ix_audit_logs_entity_type_entity_id_occurred_at ON audit_logs (entity_type, entity_id, occurred_at);

CREATE INDEX ix_class_students_student_id_in_scope ON class_students (student_id, in_scope);

CREATE INDEX ix_student_groups_class_id_dissolved_at ON student_groups (class_id, dissolved_at);

CREATE INDEX ix_group_invitations_invited_student_id_status ON group_invitations (invited_student_id, status);

CREATE INDEX ix_topics_class_id_active ON topics (class_id, active);

CREATE INDEX ix_projects_status ON projects (status);

CREATE INDEX ix_review_decisions_registration_id_decided_at_id ON review_decisions (registration_id, decided_at, id);

CREATE INDEX ix_supervisor_assignments_lecturer_id_ended_at ON supervisor_assignments (lecturer_id, ended_at);

CREATE INDEX ix_business_exceptions_class_id_resolved_at ON business_exceptions (class_id, resolved_at);

CREATE INDEX ix_milestones_class_id_type ON milestones (class_id, type);

CREATE INDEX ix_milestone_extensions_milestone_id_project_id_changed_at ON milestone_extensions (milestone_id, project_id, changed_at);

CREATE INDEX ix_submissions_milestone_id_submitted_at ON submissions (milestone_id, submitted_at);

CREATE INDEX ix_grade_sheets_status ON grade_sheets (status);
