insert into rubric_criteria(class_id,code,name,weight_percent,created_at,updated_at)
select cid,k,label,case when n=5 then alt else base end,b-interval '68 days',b-interval '68 days'
from cls cross join (values ('PROGRESS','Tiến độ',20,30),('PRODUCT','Sản phẩm',50,40),('REPORT','Báo cáo',30,30)) r(k,label,base,alt);
