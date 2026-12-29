-- M4 rent snapshots, payment limits, idempotency and immutable reversals.
begin;
select plan(22);

insert into auth.users (id,aud,role,email,encrypted_password,email_confirmed_at,created_at,updated_at) values
('73333333-3333-4333-8333-333333333333','authenticated','authenticated','m4-a@example.test','',now(),now(),now()),
('74444444-4444-4444-8444-444444444444','authenticated','authenticated','m4-b@example.test','',now(),now(),now());

insert into public.properties (id,landlord_id,name,full_address,city,state,pin_code) values
('83333333-3333-4333-8333-333333333333','73333333-3333-4333-8333-333333333333','M4 A','3 Example Road','Hyderabad','Telangana','500003'),
('84444444-4444-4444-8444-444444444444','74444444-4444-4444-8444-444444444444','M4 B','4 Example Road','Hyderabad','Telangana','500004');
insert into public.rooms (id,property_id,landlord_id,room_number) values
('93333333-3333-4333-8333-333333333333','83333333-3333-4333-8333-333333333333','73333333-3333-4333-8333-333333333333','301'),
('94444444-4444-4444-8444-444444444444','84444444-4444-4444-8444-444444444444','74444444-4444-4444-8444-444444444444','401');
insert into public.tenants (id,landlord_id,full_name,phone) values
('a3333333-3333-4333-8333-333333333333','73333333-3333-4333-8333-333333333333','M4 Tenant A','9876543213'),
('a4444444-4444-4444-8444-444444444444','74444444-4444-4444-8444-444444444444','M4 Tenant B','9876543214');
insert into public.tenancies (id,landlord_id,tenant_id,property_id,room_id,start_date,monthly_rent) values
('b3333333-3333-4333-8333-333333333333','73333333-3333-4333-8333-333333333333','a3333333-3333-4333-8333-333333333333','83333333-3333-4333-8333-333333333333','93333333-3333-4333-8333-333333333333','2026-01-01',12000);

insert into public.rent_records (id,landlord_id,tenancy_id,billing_month,period_start,period_end,rent_due,due_date) values
('c3333333-3333-4333-8333-333333333333','73333333-3333-4333-8333-333333333333','b3333333-3333-4333-8333-333333333333','2026-12-01','2026-12-01','2026-12-31',12000,'2026-12-05');

set local role authenticated;
set local request.jwt.claim.sub = '73333333-3333-4333-8333-333333333333';
select is((select count(*)::integer from public.rent_records),1,'landlord sees own rent record');
select throws_ok($update public.rent_records set rent_due=1 where id='c3333333-3333-4333-8333-333333333333'$,'42501','generated rent snapshot cannot be edited');
select throws_ok($$insert into public.rent_records (landlord_id,tenancy_id,billing_month,period_start,period_end,rent_due,due_date) values ('73333333-3333-4333-8333-333333333333','b3333333-3333-4333-8333-333333333333','2026-12-01','2026-12-01','2026-12-31',12000,'2026-12-05')$$,'23505','duplicate tenancy and month is rejected');
select throws_ok($$insert into public.rent_records (landlord_id,tenancy_id,billing_month,period_start,period_end,rent_due,due_date) values ('73333333-3333-4333-8333-333333333333','b3333333-3333-4333-8333-333333333333','2026-11-01','2026-11-20','2026-11-01',12000,'2026-11-05')$$,'23514','invalid rent period is rejected');
select throws_ok($$insert into public.rent_records (landlord_id,tenancy_id,billing_month,period_start,period_end,rent_due,due_date) values ('73333333-3333-4333-8333-333333333333','b3333333-3333-4333-8333-333333333333','2026-11-01','2026-11-01','2026-11-30',0,'2026-11-05')$$,'23514','zero rent due is rejected');
select throws_ok($$insert into public.rent_records (landlord_id,tenancy_id,billing_month,period_start,period_end,rent_due,due_date) values ('74444444-4444-4444-8444-444444444444','b3333333-3333-4333-8333-333333333333','2026-11-01','2026-11-01','2026-11-30',12000,'2026-11-05')$$,'42501','cannot create another landlord rent record');
select is((public.record_rent_payment('c3333333-3333-4333-8333-333333333333',5000,'2026-12-01','d3333333-3333-4333-8333-333333333333','cash',null)).amount,5000::numeric,'partial payment is recorded');
select is((public.record_rent_payment('c3333333-3333-4333-8333-333333333333',5000,'2026-12-01','d3333333-3333-4333-8333-333333333333','cash',null)).id,(select id from public.payments where idempotency_key='d3333333-3333-4333-8333-333333333333'),'retry returns original payment');
select throws_ok($$select public.record_rent_payment('c3333333-3333-4333-8333-333333333333',8000,'2026-12-02','d4444444-4444-4444-8444-444444444444',null,null)$$,'22023','overpayment is rejected');
select throws_ok($$select public.record_rent_payment('c3333333-3333-4333-8333-333333333333',100,'2999-01-01','d5555555-5555-4555-8555-555555555555',null,null)$$,'22023','future payment date is rejected');
select lives_ok($$select public.reverse_rent_payment((select id from public.payments where idempotency_key='d3333333-3333-4333-8333-333333333333'),'Entered against wrong bill')$$,'payment reversal is recorded with reason');
select is((select count(*)::integer from public.payment_reversals),1,'reversal audit row is retained');
select throws_ok($$select public.reverse_rent_payment((select id from public.payments where idempotency_key='d3333333-3333-4333-8333-333333333333'),'Second reversal')$$,'23505','payment cannot be reversed twice');
select throws_ok($$insert into public.payments (landlord_id,rent_record_id,amount,payment_date,idempotency_key) values ('73333333-3333-4333-8333-333333333333','c3333333-3333-4333-8333-333333333333',1,'2026-12-01','d6666666-6666-4666-8666-666666666666')$$,'42501','direct payment insert is not granted');
select throws_ok($$update public.payments set amount=1 where idempotency_key='d3333333-3333-4333-8333-333333333333'$$,'42501','payment update is not granted');
select throws_ok($$insert into public.payment_reversals (landlord_id,payment_id,reason) values ('73333333-3333-4333-8333-333333333333',(select id from public.payments where idempotency_key='d3333333-3333-4333-8333-333333333333'),'direct insert')$$,'42501','direct reversal insert is not granted');
select throws_ok($$delete from public.payment_reversals$$,'42501','reversal deletion is not granted');

select is(public.generate_monthly_rent_records('2026-12-01'),0,'existing rent snapshot is not duplicated');
select throws_ok($$select public.generate_monthly_rent_records('2026-12-02')$$,'22023','billing month must be first of month');
select is(public.generate_monthly_rent_records('2027-01-01'),0,'no eligible tenancy means no rent record is generated');
select is((select count(*)::integer from public.rent_records where billing_month='2026-12-01'),1,'rent generation remains idempotent');
select is((select due_date from public.rent_records where id='c3333333-3333-4333-8333-333333333333'),'2026-12-05'::date,'full-month due date is the fifth');

select * from finish();
rollback;
