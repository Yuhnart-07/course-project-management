select s.student_id from class_students s join course_classes c on c.id=s.class_id where c.status='CLOSED' and
((select count(*) from group_members m join projects p on p.group_id=m.group_id where m.student_id=s.student_id and m.class_id=c.id and ended_at is null and p.status in ('COMPLETED','NOT_COMPLETED'))+
(s.non_participation_at is not null)::int<>1
or exists(select from business_exceptions where class_id=c.id and resolved_at is null))
