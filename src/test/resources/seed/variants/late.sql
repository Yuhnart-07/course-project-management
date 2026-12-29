create temporary table late_case on commit drop as
select p.id, g.name, p.status,timestamptz '2026-12-12 08:00+07' assigned,
timestamptz '2026-12-09 18:00+07' due,timestamptz '2026-12-10 18:00+07' closes
from projects p join student_groups g on g.id=p.group_id join course_classes c on c.id=g.class_id
where c.code='L05' and g.name in ('Nhóm 1','Nhóm 2','Nhóm 4');
