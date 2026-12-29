insert into topics(class_id,title,description,source,owner_group_id,created_at,updated_at)
select c.cid,'L0'||c.n||' · '||(array['Quản lý thư viện','Cổng thực tập','Lịch phòng máy','Quản lý kho','Sổ tay học tập','Đặt lịch tư vấn','Theo dõi chi phí','Quản lý ký túc xá','Đăng ký hội thảo','Quản lý học liệu'])[i],
'Phân tích và triển khai ứng dụng quản lý',case when gid is null then 'CATALOG' else 'PROPOSED' end,gid,
c.b-interval '56 days',c.b-interval '56 days' from cls c cross join lateral generate_series(1,c.topics) i
left join teams r on r.cid=c.cid and i=r.g and c.n=4 and i=4;
insert into projects(group_id,topic_id,status,version,created_at,updated_at)
select gid,case when state<>'DRAFT' then id end,state,case when state='DRAFT' then 0 else 1 end,b-interval '58 days',b
from teams join (select *,row_number() over(partition by class_id order by id) idx from topics) x on class_id=cid and idx=g;
create temp view pr as select r.*,p.id pid,p.topic_id tid from teams r join projects p on group_id=gid;
insert into registrations(project_id,revision_no,topic_id,title_snapshot,description_snapshot,objectives_snapshot,scope_snapshot,submitted_by,submitted_at,created_at)
select pid,i,tid,title,description||' lần '||i,'Hoàn thiện ứng dụng','Trong phạm vi môn học',leader,dt,dt
from pr join topics on id=tid cross join lateral generate_series(1,case when n=4 and g=1 then 2 else 1 end)i
cross join lateral (select b-interval '54 days'+(i-1)*interval '3 days' dt) a;
insert into review_decisions(registration_id,reviewer_id,decision,reason,decided_at,notified_at,resubmit_due_at,required_resend_duration,created_at)
select id,coordinator,d,case when d<>'APPROVED' then 'Điều chỉnh phạm vi đề tài' end,dt,
case when d<>'APPROVED' then dt end,case when d<>'APPROVED' then
 (select least(resubmission_due_at,greatest(registration_due_at,dt+resend_duration)) from course_classes where id=cid) end,
case when d<>'APPROVED' then interval '48 hours' end,dt
from pr join registrations on project_id=pid cross join lateral
(select case when g=3 then 'REJECTED' when g<=2 then 'REVISION_REQUIRED' end choice) z
cross join lateral (select case when n=4 and g<=3 then choice else 'APPROVED' end d,
b-interval '1 day'*case when n=4 and g in (2,3) then 1 else 53 end dt) a
where n>=4 and revision_no=1;
insert into registration_extensions(project_id,decision_id,due_before,due_after,changed_by,changed_at,reason,created_at)
select pid,d.id,resubmit_due_at,resubmit_due_at+interval '1 day',coordinator,b,'Bổ sung tài liệu',b from pr
join registrations r on project_id=pid join review_decisions d on registration_id=r.id where n=4 and g=2;
insert into topic_approvals select tid,pid,d.id,decided_at from pr join registrations r on project_id=pid
join review_decisions d on registration_id=r.id where decision='APPROVED';
