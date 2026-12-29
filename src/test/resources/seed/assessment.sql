select p.id from projects p left join grade_sheets h on h.project_id=p.id join student_groups g on g.id=p.group_id
where h.status is distinct from case p.status when 'GRADING' then 'DRAFT' when 'GRADED' then 'FINALIZED' when 'COMPLETED' then 'PUBLISHED' end
or h.final_submission_id<>(select s.id from submissions s join milestones m on m.id=s.milestone_id where s.project_id=p.id and m.type='FINAL' order by version_no desc limit 1)
or exists(select from grade_finalizations f join group_members gm on gm.group_id=g.id and gm.ended_at is null
join rubric_criteria r on r.class_id=g.class_id left join grade_finalization_items i on i.finalization_id=f.id and i.student_id=gm.student_id and i.criterion_id=r.id
where f.grade_sheet_id=h.id and (i.score is null or i.weight_percent<>r.weight_percent))
