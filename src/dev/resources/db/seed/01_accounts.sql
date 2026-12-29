insert into users(email,full_name,user_type,created_at,updated_at)
select login||'@example.invalid',label||' '||login,role,t-interval '370 days',t-interval '370 days'
from seed_clock cross join seed_people;
insert into accounts(user_id,username,password_hash,must_change_password,enabled,created_at,updated_at)
select id,login,hash,login='sv09',login<>'sv10',created_at,updated_at
from users join seed_people on email=login||'@example.invalid';
insert into student_profiles select user_id,upper(username),created_at,updated_at from accounts where username like 'sv%';
create temp view actors as select user_id id,username login from accounts;
create temp view office as select id admin from actors where login='admin01';
