insert into audit_logs(actor_id,action,entity_type,entity_id,occurred_at,details,created_at)
select actor,action,entity,ref,dt,info,dt from (
select coordinator actor,'OPEN' action,'CLASS' entity,cid ref,opened dt,jsonb_build_object('class',cid) info from cls where opened is not null
union all select recorded_by,'EXCEPTION','EXCEPTION',id,recorded_at,to_jsonb(e) from business_exceptions e
union all select resolved_by,'RESOLVE','EXCEPTION',id,resolved_at,to_jsonb(e) from business_exceptions e where resolved_at is not null
union all select assigned_by,'ASSIGN','PROJECT',project_id,started_at,to_jsonb(a) from supervisor_assignments a
union all select changed_by,'EXTEND','MILESTONE',milestone_id,changed_at,to_jsonb(e) from milestone_extensions e
union all select changed_by,'RESUBMIT','PROJECT',project_id,changed_at,to_jsonb(e) from registration_extensions e
union all select finalized_by,'FINALIZE','SHEET',grade_sheet_id,finalized_at,to_jsonb(f) from grade_finalizations f
union all select returned_by,'RETURN','FINALIZATION',finalization_id,returned_at,to_jsonb(r) from grade_returns r
union all select published_by,'PUBLISH','SHEET',id,published_at,to_jsonb(h) from grade_sheets h where status='PUBLISHED'
union all select confirmed_by,'CLOSE_PROJECT','PROJECT',project_id,confirmed_at,to_jsonb(c) from project_closures c
union all select non_participation_by,'ABSENT','CLASS',class_id,non_participation_at,to_jsonb(s) from class_students s where non_participation_at is not null
union all select admin,'CLOSE','CLASS',id,closed_at,to_jsonb(c) from course_classes c cross join office where closed_at is not null
) events;
insert into audit_logs(actor_id,action,entity_type,entity_id,from_status,to_status,reason,occurred_at,details,created_at)
select reviewer_id,'REVIEW','PROJECT',project_id,'SUBMITTED',decision,reason,decided_at,to_jsonb(d),decided_at
from review_decisions d join registrations r on r.id=d.registration_id;
update audit_logs set from_status='ACTIVE',to_status='CLOSED' where action='CLOSE';
update audit_logs set from_status='DRAFT',to_status='FINALIZED' where action='FINALIZE';
update audit_logs set from_status='FINALIZED',to_status='PUBLISHED' where action='PUBLISH';
update audit_logs set from_status='FINALIZED',to_status='DRAFT' where action='RETURN';
update audit_logs set from_status='IN_PROGRESS',to_status='NOT_COMPLETED' where action='CLOSE_PROJECT';
insert into audit_logs(actor_id,action,entity_type,entity_id,reason,occurred_at,details,created_at)
select leader,'TRANSFER','GROUP',gid,'Chuyển trưởng nhóm nháp',b-interval '1 day',
jsonb_build_object('before',leader,'after',id),b-interval '1 day' from teams cross join actors where n=3 and g=2 and login='sv45'
union all select admin,'COORDINATOR_CHANGE','CLASS',cid,'Đổi phụ trách lớp',b-interval '1 day',
jsonb_build_object('before',coordinator,'after',id),b-interval '1 day' from cls cross join office cross join actors where n=5 and login='gv07';
update student_groups set leader_id=(select id from actors where login='sv45') where id=(select gid from teams where n=3 and g=2);
