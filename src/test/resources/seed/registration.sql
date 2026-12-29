select g.id from student_groups g join course_classes c on c.id=g.class_id
left join projects p on p.group_id=g.id left join registrations r on r.project_id=p.id
left join review_decisions d on d.registration_id=r.id
where p.id is null or (g.membership_locked_at is null)<>(p.status='DRAFT')
or not exists(select from group_members m where m.group_id=g.id and m.student_id=g.leader_id and ended_at is null)
or (g.membership_locked_at is not null and (select count(*) from group_members m where m.group_id=g.id and ended_at is null) not between c.min_members and c.max_members)
or (decision in ('REJECTED','REVISION_REQUIRED') and d.resubmit_due_at<>least(c.resubmission_due_at,greatest(c.registration_due_at,d.decided_at+c.resend_duration)))
or exists(select from topics where id=p.topic_id and (class_id<>c.id or owner_group_id<>g.id))
