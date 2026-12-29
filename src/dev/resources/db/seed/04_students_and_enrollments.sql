insert into class_students
select cid,id,true,case when absent then b-interval '2 days' end,case when absent then coordinator end,
case when absent then 'Không tham gia nhóm sau hạn đăng ký' end,b-interval '68 days',b
from cls cross join lateral generate_series(first_sv,last_sv) i
join actors on login='sv'||lpad(i::text,2,'0') cross join lateral (select n=6 and i=19 absent) a;
