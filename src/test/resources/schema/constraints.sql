-- Isolated constraint fixtures. IDs 1 and 2 identify distinct classes and projects.
INSERT INTO users
SELECT n, n || '@test.invalid', 'Test ' || n, CASE WHEN n < 3 THEN 'STUDENT' ELSE 'LECTURER' END, now(), now()
FROM generate_series(1,4) n;
INSERT INTO student_profiles SELECT n, 'S' || n, now(), now() FROM generate_series(1,2) n;
INSERT INTO semesters VALUES (1,'S','Semester','2026-01-01','2026-06-01',now(),now());
INSERT INTO courses VALUES (1,'C','Course',true,now(),now());
INSERT INTO course_classes(id,course_id,semester_id,code,created_at,updated_at)
SELECT n,1,1,'C' || n,now(),now() FROM generate_series(1,2) n;
INSERT INTO class_lecturers(class_id,lecturer_id,created_at,updated_at)
VALUES (1,3,now(),now()), (1,4,now(),now()), (2,4,now(),now());
INSERT INTO class_students(class_id,student_id,created_at,updated_at)
VALUES (1,1,now(),now()), (1,2,now(),now()), (2,2,now(),now());
INSERT INTO student_groups(id,class_id,name,leader_id,created_at,updated_at)
VALUES (1,1,'G1',1,now(),now()), (2,2,'G2',2,now(),now()), (3,1,'G3',2,now(),now());
INSERT INTO topics(id,class_id,title,description,source,created_at,updated_at)
SELECT n,n,'Topic','Description','CATALOG',now(),now() FROM generate_series(1,2) n;
INSERT INTO projects(id,group_id,topic_id,created_at,updated_at)
SELECT n,n,n,now(),now() FROM generate_series(1,2) n;
INSERT INTO registrations
SELECT n,n,1,n,'Title','Description','Objectives','Scope',n,now(),now() FROM generate_series(1,2) n;
INSERT INTO review_decisions(id,registration_id,reviewer_id,decision,decided_at,created_at)
SELECT n,n,3,'APPROVED',now(),now() FROM generate_series(1,2) n;
INSERT INTO supervisor_assignments(id,project_id,lecturer_id,assigned_by,started_at,ended_at,created_at,updated_at)
SELECT n,n,n+2,3,'2026-01-01'::timestamptz,'2026-05-01'::timestamptz,now(),now() FROM generate_series(1,2) n;
INSERT INTO milestones
SELECT n,n,'Progress','PROGRESS','2026-02-01'::timestamptz,'2026-03-01'::timestamptz,'2026-04-01'::timestamptz,now(),now()
FROM generate_series(1,2) n;
INSERT INTO submissions
SELECT n,n,n,1,n,'2026-04-01'::timestamptz,true,'Test',NULL,'report.pdf','key-' || n,
       'application/pdf',20971520,repeat('a',64),'2026-02-01'::timestamptz,'2026-03-01'::timestamptz,
       '2026-04-01'::timestamptz,now()
FROM generate_series(1,2) n;
INSERT INTO grade_sheets(id,project_id,final_submission_id,final_effective_closes_at,grading_started_at,
                         grading_assignment_id,created_at,updated_at)
SELECT n,n,n,'2026-04-01'::timestamptz,'2026-04-02'::timestamptz,n,now(),now()
FROM generate_series(1,2) n;
INSERT INTO grade_finalizations
SELECT n,n,1,n+2,n,'2026-04-03'::timestamptz,now() FROM generate_series(1,2) n;
