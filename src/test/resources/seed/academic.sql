select c.code from course_classes c
where (registration_actual_open_at is null)<>(code in ('L01','L02'))
or registration_actual_open_at is distinct from rubric_locked_at
or (select array_agg(weight_percent::int order by case code when 'PROGRESS' then 1 when 'PRODUCT' then 2 else 3 end) from rubric_criteria where class_id=c.id)
is distinct from case when c.code='L05' then array[30,40,30] else array[20,50,30] end
or (select count(*) from coordinator_assignments where class_id=c.id and ended_at is null)<>1
or (select count(*) from milestones where class_id=c.id and type='FINAL')<>1
or not exists(select from milestones where class_id=c.id and type='PROGRESS' and due_at>c.review_due_at)
