create temp table roster on commit drop as
select cls.*,g::int,sz,first_sv+sum(sz) over(partition by n order by g)-sz lo,
case n when 3 then (array['DRAFT','DRAFT','SUBMITTED','SUBMITTED','SUBMITTED'])[g]
when 4 then (array['SUBMITTED','REVISION_REQUIRED','REJECTED','APPROVED','APPROVED','IN_PROGRESS'])[g]
when 5 then (array['IN_PROGRESS','IN_PROGRESS','FINAL_SUBMITTED','GRADING','GRADING','GRADED','GRADED','COMPLETED'])[g]
else case when g=6 then 'NOT_COMPLETED' else 'COMPLETED' end end state
from cls cross join lateral unnest(case n when 3 then array[1,2,3,3,3] when 4 then array[2,2,2,3,3,3]
when 5 then array[2,2,2,2,3,3,3,3] when 6 then array[3,3,3,3,3,3] end) with ordinality z(sz,g);
insert into student_groups(class_id,name,leader_id,membership_locked_at,created_at,updated_at)
select cid,'Nhóm '||g,id,case when state<>'DRAFT' then b-interval '54 days' end,b-interval '58 days',b
from roster join actors on login='sv'||lpad(lo::text,2,'0');
create temp view teams as select r.*,s.id gid,s.leader_id leader from roster r join student_groups s on s.class_id=cid and s.name='Nhóm '||g;
insert into group_members(group_id,student_id,class_id,joined_at,ended_at,created_at,updated_at)
select gid,id,cid,b-interval '58 days',case when i=56 and n=3 then b-interval '55 days' end,b-interval '58 days',b
from teams cross join lateral generate_series(lo,lo+sz-1) i join actors on login='sv'||lpad(i::text,2,'0')
union all select gid,id,cid,b-interval '57 days',b-interval '55 days',b-interval '57 days',b from teams cross join actors where n=3 and g=1 and login='sv56';
insert into group_invitations(group_id,invited_student_id,invited_by,status,responded_at,created_at,updated_at)
select gid,student_id,leader,'ACCEPTED',joined_at,joined_at,joined_at from teams join group_members on group_id=gid where student_id<>leader
union all select gid,id,leader,st,case when st<>'PENDING' then b-interval '54 days' end,
case when st='EXPIRED' then b-interval '58 days' else b-interval '55 days' end,b
from teams join (values(1,'sv55','PENDING'),(2,'sv55','DECLINED'),(2,'sv56','CANCELLED'),(3,'sv55','EXPIRED')) q(k,u,st) on n=3 and g=k
join actors on login=u;
