ALTER TABLE coordinator_assignments
    ADD CONSTRAINT fk_coordinator_assignments_lecturer FOREIGN KEY (class_id, lecturer_id)
        REFERENCES class_lecturers (class_id, lecturer_id) ON DELETE RESTRICT;

ALTER TABLE group_members
    ADD CONSTRAINT fk_group_members_class FOREIGN KEY (group_id, class_id)
        REFERENCES student_groups (id, class_id) ON DELETE RESTRICT;

ALTER TABLE group_members
    ADD CONSTRAINT fk_group_members_student FOREIGN KEY (class_id, student_id)
        REFERENCES class_students (class_id, student_id) ON DELETE RESTRICT;

ALTER TABLE review_decisions
    ADD CONSTRAINT fk_review_decisions_previous_decision FOREIGN KEY (registration_id, previous_decision_id)
        REFERENCES review_decisions (registration_id, id) ON DELETE RESTRICT;

ALTER TABLE business_exceptions
    ADD CONSTRAINT fk_business_exceptions_student FOREIGN KEY (class_id, student_id)
        REFERENCES class_students (class_id, student_id) ON DELETE RESTRICT;

ALTER TABLE grade_sheets
    ADD CONSTRAINT fk_grade_sheets_final_submission FOREIGN KEY (project_id, final_submission_id)
        REFERENCES submissions (project_id, id) ON DELETE RESTRICT;

ALTER TABLE grade_sheets
    ADD CONSTRAINT fk_grade_sheets_grading_assignment FOREIGN KEY (project_id, grading_assignment_id)
        REFERENCES supervisor_assignments (project_id, id) ON DELETE RESTRICT;

ALTER TABLE grade_sheets
    ADD CONSTRAINT fk_grade_sheets_current_finalization FOREIGN KEY (id, current_finalization_id)
        REFERENCES grade_finalizations (grade_sheet_id, id) ON DELETE RESTRICT;

ALTER TABLE grade_sheets
    ADD CONSTRAINT fk_grade_sheets_published_finalization FOREIGN KEY (id, published_finalization_id)
        REFERENCES grade_finalizations (grade_sheet_id, id) ON DELETE RESTRICT;
