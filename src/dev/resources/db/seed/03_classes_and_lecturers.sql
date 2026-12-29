create temp table classes on commit drop as
select n, t-case when n=6 then 200 when n=5 then 0 else 0 end*interval '1 day' b,
       first_sv,last_sv,topics,actors.id coordinator
from seed_clock cross join (values (1,1,10,2),(2,11,42,4),(3,43,56,7),(4,57,71,9),(5,71,90,10),(6,1,19,8))
v(n,first_sv,last_sv,topics) join actors on login='gv0'||n;
insert into course_classes(course_id,semester_id,code,status,active_at,registration_opens_at,registration_due_at,
resubmission_due_at,review_due_at,registration_actual_open_at,rubric_locked_at,closed_at,plan_starts_at,plan_ends_at,created_at,updated_at)
select c.id,s.id,'L0'||n,case n when 1 then 'PREPARING' when 6 then 'CLOSED' else 'ACTIVE' end,
case when n>1 then b-interval '65 days' end,b-interval '60 days',
b+interval '1 day'*case when n>=5 then -45 when n=2 then -1 else 4 end,
b+interval '1 day'*case when n>=5 then -40 else 10 end,
b+interval '1 day'*case when n>=5 then -35 else 14 end,
case when n>=3 then b-interval '60 days' end,case when n>=3 then b-interval '60 days' end,
case when n=6 then b end,b-interval '70 days',b+interval '1 day'*case when n=6 then 5 else 70 end,
b-interval '70 days',b from classes join courses c on c.code='MH0'||(1+(n-1)%3)
join semesters s on s.code=case when n=6 then 'HK01' else 'HK02' end;
create temp view cls as select x.*,c.id cid,c.registration_actual_open_at opened from classes x join course_classes c on code='L0'||n;
insert into class_lecturers(class_id,lecturer_id,is_active,created_at,updated_at)
select cid,id,n<>2 or id=coordinator,b-interval '70 days',b-interval '61 days' from cls cross join actors
where id=coordinator or login='gv07' or (n=5 and login='gv08');
insert into coordinator_assignments(class_id,lecturer_id,assigned_by,started_at,ended_at,created_at,updated_at)
select cid,coordinator,admin,b-interval '70 days',case when n=5 then b-interval '1 day' end,b-interval '70 days',b from cls cross join office;
insert into coordinator_assignments(class_id,lecturer_id,assigned_by,started_at,created_at,updated_at)
select cid,id,admin,b-interval '1 day',b-interval '1 day',b from cls cross join office cross join actors where n=5 and login='gv07';
