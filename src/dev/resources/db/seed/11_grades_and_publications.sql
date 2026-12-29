insert into grade_sheets(project_id,final_submission_id,final_effective_closes_at,grading_started_at,grading_assignment_id,created_at,updated_at)
select pid,s.id,effective_closes_at,b-interval '7 days',a.id,b-interval '7 days',b from pr
join submissions s on s.project_id=pid join milestones m on milestone_id=m.id and m.type='FINAL'
join supervisor_assignments a on a.project_id=pid where state in ('GRADING','GRADED','COMPLETED')
and version_no=(select max(version_no) from submissions where project_id=pid and milestone_id=m.id);
create temp view sheets as select pr.*,h.id sid,grading_assignment_id aid,a.lecturer_id teacher
from pr join grade_sheets h on h.project_id=pid join supervisor_assignments a on a.id=grading_assignment_id;
insert into grade_items(grade_sheet_id,student_id,criterion_id,score,entered_by,reviewed_assignment_id,created_at,updated_at)
select sid,student_id,r.id,case r.code when 'PROGRESS' then 8.25 when 'PRODUCT' then 8.55 else 9 end,teacher,aid,b-interval '6 days',b
from sheets join group_members on group_id=gid join rubric_criteria r on r.class_id=cid where ended_at is null;
insert into grade_finalizations(grade_sheet_id,sequence_no,finalized_by,assignment_id,finalized_at,created_at)
select sid,i,teacher,aid,dt,dt from sheets cross join lateral generate_series(1,case when n=5 and g=7 then 2 else 1 end)i
cross join lateral (select b-interval '5 days'+(i-1)*interval '2 days' dt) x where state<>'GRADING' or g=5;
insert into grade_finalization_items
select f.id,student_id,criterion_id,score,weight_percent,entered_by,finalized_at from grade_finalizations f
join grade_items i using(grade_sheet_id) join rubric_criteria r on criterion_id=r.id;
insert into grade_returns select f.id,admin,b-interval '4 days','Đề nghị kiểm tra minh chứng',b-interval '4 days'
from sheets cross join office join grade_finalizations f on grade_sheet_id=sid where n=5 and g in(5,7) and sequence_no=1;
update grade_sheets h set status=case when state='COMPLETED' then 'PUBLISHED' else 'FINALIZED' end,
version=sequence_no,current_finalization_id=f.id,finalized_at=f.finalized_at,
published_finalization_id=case when state='COMPLETED' then f.id end,
published_by=case when state='COMPLETED' then admin end,published_at=case when state='COMPLETED' then b-interval '2 days' end
from sheets cross join office join grade_finalizations f on grade_sheet_id=sid
where h.id=sid and state<>'GRADING' and not exists(select from grade_returns where finalization_id=f.id);
