create temporary table opening on commit drop as
select c.id, registration_actual_open_at actual, rubric_locked_at locked,
timestamptz '2026-12-10 18:00+07' deadline,
(select count(*) from class_students where class_id=c.id) students,
(select sum(max_supervised_groups) from class_lecturers where class_id=c.id and is_active) capacity,
(select count(*) from business_exceptions where class_id=c.id and exception_type='REGISTRATION_NOT_OPENED' and resolved_at is null) pending
from course_classes c where code='L02' and status='ACTIVE';
