begin;
select plan(10);
insert into auth.users(id,aud,role,email,encrypted_password,email_confirmed_at,created_at,updated_at) values
('77777777-7777-4777-8777-777777777777','authenticated','authenticated','expense-a@example.test','',now(),now(),now()),
('78888888-8888-4888-8888-888888888888','authenticated','authenticated','expense-b@example.test','',now(),now(),now());
insert into public.properties(id,landlord_id,name,full_address,city,state,pin_code) values
('87777777-7777-4777-8777-777777777777','77777777-7777-4777-8777-777777777777','Expense A','7 Example Road','Hyderabad','Telangana','500007'),
('88888888-8888-4888-8888-888888888888','78888888-8888-4888-8888-888888888888','Expense B','8 Example Road','Hyderabad','Telangana','500008');
set local role authenticated;
set local request.jwt.claim.sub='77777777-7777-4777-8777-777777777777';
select lives_ok($$$insert into public.property_expenses(landlord_id,property_id,category,description,amount,expense_date) values ('77777777-7777-4777-8777-777777777777','87777777-7777-4777-8777-777777777777','maintenance','Lift service',2500,'2026-12-01')$$$,'owner can add property expense');
select is((select count(*)::integer from public.property_expenses),1,'owner can read own expense');
select throws_ok($$$insert into public.property_expenses(landlord_id,property_id,category,description,amount,expense_date) values ('77777777-7777-4777-8777-777777777777','88888888-8888-4888-8888-888888888888','maintenance','Other owner property',100,'2026-12-01')$$$, '42501', null, 'cannot attach expense to another landlord property');
select throws_ok($$$insert into public.property_expenses(landlord_id,property_id,category,description,amount,expense_date) values ('77777777-7777-4777-8777-777777777777','87777777-7777-4777-8777-777777777777','invalid','Bad category',100,'2026-12-01')$$$, '23514', null, 'category is constrained');
select throws_ok($$$insert into public.property_expenses(landlord_id,property_id,category,description,amount,expense_date) values ('77777777-7777-4777-8777-777777777777','87777777-7777-4777-8777-777777777777','other','Bad amount',1.001,'2026-12-01')$$$, '23514', null, 'amount precision is constrained');
select throws_ok($$$insert into public.property_expenses(landlord_id,property_id,category,description,amount,expense_date) values ('77777777-7777-4777-8777-777777777777','87777777-7777-4777-8777-777777777777','other','Future',100,'2999-01-01')$$$, '23514', null, 'future expense date is rejected');
select throws_ok($$$insert into public.property_expenses(landlord_id,property_id,category,description,amount,expense_date) values ('77777777-7777-4777-8777-777777777777','87777777-7777-4777-8777-777777777777','other',' ',100,'2026-12-01')$$$, '23514', null, 'description cannot be blank');
select lives_ok($$$update public.property_expenses set amount=3000,notes='Invoice 234' where description='Lift service'$$$,'owner can update own expense');
select lives_ok($$$delete from public.property_expenses where description='Lift service'$$$,'owner can delete own expense');
set local role authenticated;
set local request.jwt.claim.sub='78888888-8888-4888-8888-888888888888';
select is((select count(*)::integer from public.property_expenses),0,'other landlord cannot read expense rows');
select * from finish();
rollback;
