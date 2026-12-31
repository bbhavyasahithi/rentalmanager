-- M4 rent snapshots, payment limits, idempotency and immutable reversals.
begin;
select plan(42);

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

-- Valid same-landlord targets used to prove historical identity cannot be reassigned.
insert into public.properties (id,landlord_id,name,full_address,city,state,pin_code) values
('85555555-5555-4555-8555-555555555555','73333333-3333-4333-8333-333333333333','M4 A2','5 Example Road','Hyderabad','Telangana','500005');
insert into public.rooms (id,property_id,landlord_id,room_number) values
('95555555-5555-4555-8555-555555555555','85555555-5555-4555-8555-555555555555','73333333-3333-4333-8333-333333333333','302');
insert into public.tenants (id,landlord_id,full_name,phone) values
('a5555555-5555-4555-8555-555555555555','73333333-3333-4333-8333-333333333333','M4 Tenant A2','9876543215');

set local role authenticated;
set local request.jwt.claim.sub = '73333333-3333-4333-8333-333333333333';
select is((select count(*)::integer from public.rent_records),1,'landlord sees own rent record');
select throws_ok($$update public.rent_records set rent_due=1 where id='c3333333-3333-4333-8333-333333333333'$$, '42501', null, 'generated rent snapshot cannot be edited');
select throws_ok($$update public.tenancies set tenant_id='a5555555-5555-4555-8555-555555555555' where id='b3333333-3333-4333-8333-333333333333'$$, '23514', null, 'billed tenancy cannot be reassigned to another same-owner tenant');
select throws_ok($$update public.tenancies set property_id='85555555-5555-4555-8555-555555555555', room_id='95555555-5555-4555-8555-555555555555' where id='b3333333-3333-4333-8333-333333333333'$$, '23514', null, 'billed tenancy cannot be moved to another same-owner property or room');
select throws_ok($$$insert into public.rent_records (landlord_id,tenancy_id,billing_month,period_start,period_end,rent_due,due_date) values ('73333333-3333-4333-8333-333333333333','b3333333-3333-4333-8333-333333333333','2026-12-01','2026-12-01','2026-12-31',12000,'2026-12-05')$$$, '42501', null, 'landlord cannot insert or alter generated rent snapshots directly');
select is((public.record_rent_payment('c3333333-3333-4333-8333-333333333333',5000,'2026-12-01','d3333333-3333-4333-8333-333333333333','cash',null)).amount,5000::numeric,'partial payment is recorded');
select is((public.record_rent_payment('c3333333-3333-4333-8333-333333333333',5000,'2026-12-01','d3333333-3333-4333-8333-333333333333','cash',null)).id,(select id from public.payments where idempotency_key='d3333333-3333-4333-8333-333333333333'),'retry returns original payment');
select throws_ok($$$select public.record_rent_payment('c3333333-3333-4333-8333-333333333333',8000,'2026-12-02','d4444444-4444-4444-8444-444444444444',null,null)$$$, '22023', null, 'overpayment is rejected');
select throws_ok($$select public.record_rent_payment('c3333333-3333-4333-8333-333333333333',1.001,'2026-12-02','d7777777-7777-4777-8777-777777777777',null,null)$$, '22023', null, 'backend rejects payment amounts with more than two decimal places');
select throws_ok($$update public.tenancies set monthly_rent='NaN'::numeric where id='b3333333-3333-4333-8333-333333333333'$$, '23514', null, 'database rejects NaN as a tenancy rent amount');
select throws_ok($$select public.record_rent_payment('c3333333-3333-4333-8333-333333333333','NaN'::numeric,'2026-12-02','d8888888-8888-4888-8888-888888888888',null,null)$$, '22023', null, 'payment RPC rejects NaN before recording a payment');
select throws_ok($pg$$select public.record_rent_payment('c3333333-3333-4333-8333-333333333333',5000,'2026-12-01','d3333333-3333-4333-8333-333333333333', 'UPI', null, 'different reference')$pg$$, '23505', null, 'retry with changed payment metadata is rejected');
select throws_ok($pg$$select public.record_rent_payment('c3333333-3333-4333-8333-333333333333',4000,'2026-12-01','d3333333-3333-4333-8333-333333333333','cash',null)$pg$$, '23505', null, 'retry with changed amount is rejected');
select throws_ok($$$select public.record_rent_payment('c3333333-3333-4333-8333-333333333333',100,'2999-01-01','d5555555-5555-4555-8555-555555555555',null,null)$$$, '22023', null, 'future payment date is rejected');
select lives_ok($$$select public.reverse_rent_payment((select id from public.payments where idempotency_key='d3333333-3333-4333-8333-333333333333'),'Entered against wrong bill')$$$,'payment reversal is recorded with reason');
select is((select count(*)::integer from public.payment_reversals),1,'reversal audit row is retained');
select is((public.reverse_rent_payment((select id from public.payments where idempotency_key='d3333333-3333-4333-8333-333333333333'),'Retry after lost response')).id,(select id from public.payment_reversals where payment_id=(select id from public.payments where idempotency_key='d3333333-3333-4333-8333-333333333333')),'reversal retry returns the original audit row');
select throws_ok($$$insert into public.payments (landlord_id,rent_record_id,amount,payment_date,idempotency_key) values ('73333333-3333-4333-8333-333333333333','c3333333-3333-4333-8333-333333333333',1,'2026-12-01','d6666666-6666-4666-8666-666666666666')$$$, '42501', null, 'direct payment insert is not granted');
select throws_ok($$$update public.payments set amount=1 where idempotency_key='d3333333-3333-4333-8333-333333333333'$$$, '42501', null, 'payment update is not granted');
select throws_ok($$$insert into public.payment_reversals (landlord_id,payment_id,reason) values ('73333333-3333-4333-8333-333333333333',(select id from public.payments where idempotency_key='d3333333-3333-4333-8333-333333333333'),'direct insert')$$$, '42501', null, 'direct reversal insert is not granted');
select throws_ok($$$delete from public.payment_reversals$$$, '42501', null, 'reversal deletion is not granted');

select is(public.generate_monthly_rent_records('2026-12-01'),0,'existing rent snapshot is not duplicated');
select throws_ok($$$select public.generate_monthly_rent_records('2026-12-02')$$$, '22023', null, 'billing month must be first of month');
update public.tenancies set monthly_rent=15000, end_date='2027-01-20' where id='b3333333-3333-4333-8333-333333333333';
select is((select rent_due from public.rent_records where tenancy_id='b3333333-3333-4333-8333-333333333333' and billing_month='2026-12-01'),12000::numeric,'changing tenancy terms does not rewrite an existing rent amount snapshot');
select is((select period_end from public.rent_records where tenancy_id='b3333333-3333-4333-8333-333333333333' and billing_month='2026-12-01'),'2026-12-31'::date,'changing move-out date does not rewrite an existing rent period snapshot');
select is((select sum(amount) from public.payments where rent_record_id='c3333333-3333-4333-8333-333333333333'),5000::numeric,'historical payment remains attached to its original rent snapshot after tenancy edits');
select is((select count(*)::integer from public.payment_reversals pr join public.payments p on p.id=pr.payment_id where p.rent_record_id='c3333333-3333-4333-8333-333333333333'),1,'historical reversal remains attached to its original payment after tenancy edits');
select is((select rr.rent_due - coalesce(sum(p.amount) filter (where pr.id is null),0) from public.rent_records rr left join public.payments p on p.rent_record_id=rr.id left join public.payment_reversals pr on pr.payment_id=p.id where rr.id='c3333333-3333-4333-8333-333333333333' group by rr.rent_due),12000::numeric,'outstanding balance uses the immutable rent snapshot and excludes reversed payments');
select is(public.generate_monthly_rent_records('2027-01-01'),1,'updated tenancy generates a prorated final-month rent record');
select is((select rent_due from public.rent_records where tenancy_id='b3333333-3333-4333-8333-333333333333' and billing_month='2027-01-01'),9677.42::numeric,'future rent uses updated monthly rate and inclusive end date');
select is((select due_date from public.rent_records where tenancy_id='b3333333-3333-4333-8333-333333333333' and billing_month='2027-01-01'),'2027-01-20'::date,'updated final-month rent is due on move-out date');

update public.tenancies set start_date='2027-03-12', end_date=null, monthly_rent=12000 where id='b3333333-3333-4333-8333-333333333333';
select is(public.generate_monthly_rent_records('2027-03-01'),1,'partial first month generates a rent snapshot');
select is((select rent_due from public.rent_records where tenancy_id='b3333333-3333-4333-8333-333333333333' and billing_month='2027-03-01'),7741.94::numeric,'partial first month is prorated inclusively and rounded to two decimals');
select is((select due_date from public.rent_records where tenancy_id='b3333333-3333-4333-8333-333333333333' and billing_month='2027-03-01'),'2027-03-12'::date,'partial first month is due on move-in date when after the fifth');

update public.tenancies set start_date='2026-01-01', end_date='2027-04-12', monthly_rent=12000 where id='b3333333-3333-4333-8333-333333333333';
select is(public.generate_monthly_rent_records('2027-04-01'),1,'partial final month generates a rent snapshot');
select is((select rent_due from public.rent_records where tenancy_id='b3333333-3333-4333-8333-333333333333' and billing_month='2027-04-01'),4800::numeric,'partial final month is prorated inclusively');
select is((select due_date from public.rent_records where tenancy_id='b3333333-3333-4333-8333-333333333333' and billing_month='2027-04-01'),'2027-04-12'::date,'partial final month is due on move-out date when after the fifth');

update public.tenancies set start_date='2027-05-12', end_date='2027-05-20' where id='b3333333-3333-4333-8333-333333333333';
select is(public.generate_monthly_rent_records('2027-05-01'),1,'tenancy beginning and ending in one month generates one snapshot');
select is((select rent_due from public.rent_records where tenancy_id='b3333333-3333-4333-8333-333333333333' and billing_month='2027-05-01'),3483.87::numeric,'same-month partial rent counts both boundary dates');
select is((select due_date from public.rent_records where tenancy_id='b3333333-3333-4333-8333-333333333333' and billing_month='2027-05-01'),'2027-05-20'::date,'same-month partial rent uses the later move-out due date');
select is((select count(*)::integer from public.rent_records where billing_month='2026-12-01'),1,'rent generation remains idempotent');
select is((select due_date from public.rent_records where id='c3333333-3333-4333-8333-333333333333'),'2026-12-05'::date,'full-month due date is the fifth');

select * from finish();
rollback;
