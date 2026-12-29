insert into project_closures(project_id,from_status,confirmed_by,confirmed_at,reason,created_at)
select pid,'IN_PROGRESS',coordinator,b-interval '5 days','Đã hết hạn và không có bài cuối kỳ',b-interval '5 days' from pr where state='NOT_COMPLETED';
insert into business_exceptions(class_id,exception_type,reason,recorded_by,recorded_at,resolved_by,resolved_at,resolution_note,created_at,updated_at)
select cid,'REGISTRATION_NOT_OPENED','Thiếu định mức hướng dẫn',null,b-interval '60 days',null,null,null,b-interval '60 days',b from cls where n=2
;
insert into business_exceptions(class_id,project_id,exception_type,reason,recorded_by,recorded_at,resolved_by,resolved_at,resolution_note,created_at,updated_at)
select cid,pid,'SUPERVISOR_CAPACITY','Hồ sơ đã duyệt chờ điều phối hướng dẫn',coordinator,b-interval '53 days',
coordinator,b-interval '52 days','Đã phân công GV07, còn đủ thời gian nộp đúng hạn',b-interval '53 days',b
from pr where n=4 and g=6;
