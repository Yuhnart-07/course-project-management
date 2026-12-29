insert into business_exceptions(class_id,project_id,student_id,exception_type,reason,recorded_at,created_at,updated_at)
select c.id,p.id,null,x.kind,x.reason,c.updated_at,c.updated_at,c.updated_at
from (values ('L04','Nhóm 1','RESUBMISSION_OPPORTUNITY','Yêu cầu sửa mới chưa được thông báo'),
             ('L04','Nhóm 4','PLAN_ADJUSTMENT','Cần điều chỉnh kế hoạch vượt quyền phụ trách'),
             ('L04','Nhóm 6','LATE_ASSIGNMENT_SUBMISSION','Cần xác minh lại mốc sau điều phối')) x(code,name,kind,reason)
join course_classes c on c.code=x.code join student_groups g on g.class_id=c.id and g.name=x.name
join projects p on p.group_id=g.id;
insert into business_exceptions(class_id,student_id,exception_type,reason,recorded_at,created_at,updated_at)
select c.id,g.leader_id,'ACADEMIC_ROSTER_CHANGE','Quyết định học vụ buộc xử lý đại diện nhóm nháp',c.updated_at,c.updated_at,c.updated_at
from course_classes c join student_groups g on g.class_id=c.id where c.code='L03' and g.name='Nhóm 1';
