insert into supervisor_assignments(project_id,lecturer_id,assigned_by,started_at,ended_at,reason,created_at,updated_at)
select pid,id,coordinator,dt,case state when 'COMPLETED' then b-interval '2 days' when 'NOT_COMPLETED' then b-interval '5 days' end,
case when n=5 and g=1 then 'Điều phối lại giảng viên' end,dt,b
from pr join actors on login=case when n=5 and g=1 then 'gv08' else 'gv07' end
cross join lateral (select b-interval '1 day'*case when n=5 and g=1 then 32 else 52 end dt) a
where n>=5 or (n=4 and g=6)
union all select pid,id,coordinator,b-interval '52 days',b-interval '32 days','Thay hướng dẫn',b-interval '52 days',b
from pr cross join actors where n=5 and g=1 and login='gv07';
