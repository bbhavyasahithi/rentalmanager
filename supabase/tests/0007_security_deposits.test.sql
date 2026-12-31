-- M6 security-deposit ledger, balance limits, ownership and idempotency.
begin;
select plan(14);

insert into auth.users (id,aud,role,email,encrypted_password,email_confirmed_at,created_at,updated_at) values
('75555555-5555-4555-8555-555555555555','authenticated','authenticated','m6-a@example.test','',now(),now(),now()),
('76666666-6666-4666-8666-666666666666','authenticated','authenticated','m6-b@example.test','',now(),now(),now());
insert into public.properties (id,landlord_id,name,full_address,city,state,pin_code) values
('85555555-5555-4555-8555-555555555555','75555555-5555-4555-8555-555555555555','M6 A','5 Example Road','Hyderabad','Telangana','500005'),
('86666666-6666-4666-8666-666666666666','76666666-6666-4666-8666-666666666666','M6 B','6 Example Road','Hyderabad','Telangana','500006');
insert into public.rooms (id,property_id,landlord_id,room_number) values
('95555555-5555-4555-8555-555555555555','85555555-5555-4555-8555-555555555555','75555555-5555-4555-8555-555555555555','501'),
('96666666-6666-4666-8666-666666666666','86666666-6666-4666-8666-666666666666','76666666-6666-4666-8666-666666666666','601');
insert into public.tenants (id,landlord_id,full_name,phone) values
('a5555555-5555-4555-8555-555555555555','75555555-5555-4555-8555-555555555555','M6 Tenant A','9876543215'),
('a6666666-6666-4666-8666-666666666666','76666666-6666-4666-8666-666666666666','M6 Tenant B','9876543216');
insert into public.tenancies (id,landlord_id,tenant_id,property_id,room_id,start_date,monthly_rent) values
('b5555555-5555-4555-8555-555555555555','75555555-5555-4555-8555-555555555555','a5555555-5555-4555-8555-555555555555','85555555-5555-4555-8555-555555555555','95555555-5555-4555-8555-555555555555','2026-01-01',12000),
('b6666666-6666-4666-8666-666666666666','76666666-6666-4666-8666-666666666666','a6666666-6666-4666-8666-666666666666','86666666-6666-4666-8666-666666666666','96666666-6666-4666-8666-666666666666','2026-01-01',12000);

set local role authenticated;
set local request.jwt.claim.sub = '75555555-5555-4555-8555-555555555555';
select is((select count(*)::integer from public.security_deposit_transactions),0,'new tenancy starts with no deposit ledger rows');
select is((public.record_security_deposit_transaction('b5555555-5555-4555-8555-555555555555','received',10000,'2026-12-01',null,'d5555555-5555-4555-8555-555555555555')).amount,10000::numeric,'deposit received is recorded');
select is((public.record_security_deposit_transaction('b5555555-5555-4555-8555-555555555555','received',10000,'2026-12-01',null,'d5555555-5555-4555-8555-555555555555')).id,(select id from public.security_deposit_transactions where idempotency_key='d5555555-5555-4555-8555-555555555555'),'same request retry returns original transaction');
select throws_ok($$$select public.record_security_deposit_transaction('b5555555-5555-4555-8555-555555555555','received',9000,'2026-12-01',null,'d5555555-5555-4555-8555-555555555555')$$$, '23505', null, 'idempotency key cannot be reused with changed amount');
select is((public.record_security_deposit_transaction('b5555555-5555-4555-8555-555555555555','deduction',1500,'2026-12-02','Wall repair','d5555555-5555-4555-8555-555555555556')).amount,1500::numeric,'deduction is recorded with reason');
select is((public.record_security_deposit_transaction('b5555555-5555-4555-8555-555555555555','refund',2000,'2026-12-03','Partial refund','d5555555-5555-4555-8555-555555555557')).amount,2000::numeric,'refund is recorded with reason');
select is((select sum(case when transaction_type='received' then amount else -amount end) from public.security_deposit_transactions where tenancy_id='b5555555-5555-4555-8555-555555555555'),6500::numeric,'balance is received minus deductions and refunds');
select throws_ok($$$select public.record_security_deposit_transaction('b5555555-5555-4555-8555-555555555555','refund',7000,'2026-12-04','Too much','d5555555-5555-4555-8555-555555555558')$$$, '22023', null, 'refund cannot exceed available balance');
select throws_ok($$$select public.record_security_deposit_transaction('b5555555-5555-4555-8555-555555555555','deduction',100,'2026-12-04','   ','d5555555-5555-4555-8555-555555555559')$$$, '22023', null, 'deduction requires a nonblank reason');
select throws_ok($$select public.record_security_deposit_transaction('b5555555-5555-4555-8555-555555555555','received',100,'2999-01-01',null,'d5555555-5555-4555-8555-555555555560')$$, '22023', null, 'future deposit date is rejected');
select throws_ok($$select public.record_security_deposit_transaction('b5555555-5555-4555-8555-555555555555',null,100,'2026-12-04',null,'d5555555-5555-4555-8555-555555555563')$$, '22023', null, 'transaction type is required');
select throws_ok($$$select public.record_security_deposit_transaction('b6666666-6666-4666-8666-666666666666','received',1000,'2026-12-01',null,'d5555555-5555-4555-8555-555555555561')$$$, 'P0002', null, 'landlord cannot record deposit against another landlord tenancy');
select throws_ok($$$insert into public.security_deposit_transactions (landlord_id,tenancy_id,transaction_type,amount,transaction_date,idempotency_key) values ('75555555-5555-4555-8555-555555555555','b5555555-5555-4555-8555-555555555555','received',100,'2026-12-01','d5555555-5555-4555-8555-555555555562')$$$, '42501', null, 'direct ledger insert is not granted');
select throws_ok($$$delete from public.security_deposit_transactions$$$, '42501', null, 'deposit ledger deletion is not granted');

select * from finish();
rollback;
