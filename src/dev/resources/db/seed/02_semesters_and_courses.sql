insert into semesters(code,name,starts_on,ends_on,created_at,updated_at)
select 'HK0'||n,'Học kỳ '||n,t::date-365+180*(n-1),t::date-186+365*(n-1),t-interval '365 days',t-interval '365 days'
from seed_clock cross join generate_series(1,2) n;
insert into courses(code,name,active,created_at,updated_at)
select 'MH0'||n,title,true,t-interval '365 days',t-interval '365 days' from seed_clock
cross join unnest(array['Cơ sở dữ liệu','Kỹ thuật phần mềm','Phân tích hệ thống']) with ordinality a(title,n);
