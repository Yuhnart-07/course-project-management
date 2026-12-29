create temporary table roster_case on commit drop as
select student_id, row_number() over(order by student_id) slot,false member,false leader,false invited
from class_students s join course_classes c on c.id=s.class_id where code='L03' order by student_id limit 6;
update roster_case set member=true,leader=slot=1 where slot<=3;
