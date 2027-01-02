insert into submissions(project_id,milestone_id,version_no,submitted_by,submitted_at,is_late,description,original_filename,storage_key,media_type,size_bytes,checksum_sha256,effective_opens_at,effective_due_at,effective_closes_at,created_at)
select pid,m.id,rev,leader,dt,dt>due_at,case when kind='FINAL' then 'Báo cáo cuối kỳ' else 'Báo cáo tiến độ' end,filename,key,mime,bytes,sha,opens_at,due_at,closes_at,dt
from seed_files join pr on n=class_no and g=team join milestones m on m.class_id=cid and type=kind
cross join lateral (select due_at+(rev-1)*interval '1 minute' dt) z;
insert into feedbacks(submission_id,lecturer_id,content,created_at)
select s.id,lecturer_id,'Bổ sung minh chứng kiểm thử',submitted_at+interval '1 hour' from submissions s
join supervisor_assignments a on a.project_id=s.project_id and submitted_at>=started_at and (ended_at is null or submitted_at<ended_at)
join milestones m on m.id=milestone_id where type='PROGRESS';
insert into request_deduplications(actor_id,operation,idempotency_key,request_hash,resource_id,created_at)
select submitted_by,'SUBMIT','sample-'||storage_key,encode(sha256(convert_to(concat_ws('|',project_id,milestone_id,description,checksum_sha256),'UTF8')),'hex'),id,submitted_at from submissions;
