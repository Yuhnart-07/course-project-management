insert into milestones(class_id,name,type,opens_at,due_at,closes_at,created_at,updated_at)
select cid,label,k,b+(op+shift)*interval '1 day',b+(due+shift)*interval '1 day',b+(cl+shift)*interval '1 day',b-interval '68 days',b
from cls cross join (values('Tiến độ','PROGRESS',-31,-24,-22),('Cuối kỳ','FINAL',-18,-10,-8)) z(label,k,op,due,cl)
cross join lateral (select case when n>=5 then 0 else 50 end shift) x;
insert into milestone_extensions(milestone_id,project_id,kind,due_before,due_after,closes_before,closes_after,changed_by,changed_at,reason,created_at)
select id,pid,'ON_TIME',due_at,b+interval '2 days',closes_at,b+interval '4 days',coordinator,b-interval '12 days','Bổ sung thời gian thực hiện',b-interval '12 days'
from pr join milestones on class_id=cid and type='FINAL' where n=5 and g<=2;
insert into milestone_extensions(milestone_id,kind,due_before,due_after,closes_before,closes_after,changed_by,changed_at,reason,created_at)
select id,'LATE_WINDOW',due_at,due_at,closes_at,closes_at+interval '1 day',coordinator,b-interval '23 days',
'Mở rộng nhận trễ tiến độ toàn lớp',b-interval '23 days'
from cls join milestones on class_id=cid and type='PROGRESS' where n=5;
