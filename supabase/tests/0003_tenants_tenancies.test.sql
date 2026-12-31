-- M3 tenant and tenancy ownership, date and overlap safeguards.
begin;
select plan(13);
insert into auth.users (id,aud,role,email,encrypted_password,email_confirmed_at,created_at,updated_at) values
('71111111-1111-4111-8111-111111111111','authenticated','authenticated','m3-a@example.test','',now(),now(),now()),
('72222222-2222-4222-8222-222222222222','authenticated','authenticated','m3-b@example.test','',now(),now(),now());
insert into public.properties (id,landlord_id,name,full_address,city,state,pin_code) values
('81111111-1111-4111-8111-111111111111','71111111-1111-4111-8111-111111111111','A Home','1 Example Road','Hyderabad','Telangana','500001'),
('82222222-2222-4222-8222-222222222222','72222222-2222-4222-8222-222222222222','B Home','2 Example Road','Hyderabad','Telangana','500002');
insert into public.rooms (id,property_id,landlord_id,room_number) values
('91111111-1111-4111-8111-111111111111','81111111-1111-4111-8111-111111111111','71111111-1111-4111-8111-111111111111','101'),
('92222222-2222-4222-8222-222222222222','82222222-2222-4222-8222-222222222222','72222222-2222-4222-8222-222222222222','101');
insert into public.tenants (id,landlord_id,full_name,phone) values
('a1111111-1111-4111-8111-111111111111','71111111-1111-4111-8111-111111111111','Tenant A','9876543210'),
('a2222222-2222-4222-8222-222222222222','72222222-2222-4222-8222-222222222222','Tenant B','9876543211');
insert into public.tenancies (id,landlord_id,tenant_id,property_id,room_id,start_date,monthly_rent) values
('b1111111-1111-4111-8111-111111111111','71111111-1111-4111-8111-111111111111','a1111111-1111-4111-8111-111111111111','81111111-1111-4111-8111-111111111111','91111111-1111-4111-8111-111111111111','2026-01-01',12000);
set local role authenticated;
set local request.jwt.claim.sub = '71111111-1111-4111-8111-111111111111';
select is((select count(*)::integer from public.tenants),1,'landlord sees own tenant only');
select is((select count(*)::integer from public.tenancies),1,'landlord sees own tenancy only');
select throws_ok($$$insert into public.tenants (landlord_id,full_name,phone) values ('72222222-2222-4222-8222-222222222222','Forged','9876543212')$$$, '42501', null, 'cannot create tenant for another landlord');
select throws_ok($$$insert into public.tenancies (landlord_id,tenant_id,property_id,room_id,start_date,monthly_rent) values ('71111111-1111-4111-8111-111111111111','a2222222-2222-4222-8222-222222222222','81111111-1111-4111-8111-111111111111','91111111-1111-4111-8111-111111111111','2026-02-01',12000)$$$, '42501', null, 'cannot assign another landlord tenant');
select throws_ok($$$insert into public.tenancies (landlord_id,tenant_id,property_id,room_id,start_date,monthly_rent) values ('71111111-1111-4111-8111-111111111111','a1111111-1111-4111-8111-111111111111','81111111-1111-4111-8111-111111111111','92222222-2222-4222-8222-222222222222','2026-02-01',12000)$$$, '42501', null, 'room must belong to selected property and landlord');
select throws_ok($$$insert into public.tenancies (landlord_id,tenant_id,property_id,room_id,start_date,monthly_rent) values ('71111111-1111-4111-8111-111111111111','a1111111-1111-4111-8111-111111111111','81111111-1111-4111-8111-111111111111','91111111-1111-4111-8111-111111111111','2026-01-10',12000)$$$, '23P01', null, 'overlapping room period is rejected');
select throws_ok($$$insert into public.tenancies (landlord_id,tenant_id,property_id,room_id,start_date,monthly_rent) values ('71111111-1111-4111-8111-111111111111','a1111111-1111-4111-8111-111111111111','81111111-1111-4111-8111-111111111111','91111111-1111-4111-8111-111111111111','2026-02-01',0)$$$, '23514', null, 'zero monthly rent is rejected');
select throws_ok($$$insert into public.tenancies (landlord_id,tenant_id,property_id,room_id,start_date,end_date,monthly_rent) values ('71111111-1111-4111-8111-111111111111','a1111111-1111-4111-8111-111111111111','81111111-1111-4111-8111-111111111111','91111111-1111-4111-8111-111111111111','2026-03-10','2026-03-09',12000)$$$, '23514', null, 'end date before start date is rejected');
select lives_ok($$$update public.tenancies set end_date='2026-01-31' where id='b1111111-1111-4111-8111-111111111111'$$$,'move-out records an inclusive end date');
select lives_ok($$$insert into public.tenancies (landlord_id,tenant_id,property_id,room_id,start_date,monthly_rent) values ('71111111-1111-4111-8111-111111111111','a1111111-1111-4111-8111-111111111111','81111111-1111-4111-8111-111111111111','91111111-1111-4111-8111-111111111111','2026-02-01',13000)$$$,'room can be reoccupied the day after inclusive end date');
select throws_ok($$$delete from public.tenants where id='a1111111-1111-4111-8111-111111111111'$$$, '42501', null, 'tenant deletion is not granted');
select is((select count(*)::integer from public.tenancies where tenant_id='a1111111-1111-4111-8111-111111111111'),2,'tenant can have multiple tenancy periods and history is retained');
set local request.jwt.claim.sub = '72222222-2222-4222-8222-222222222222';
select is((select count(*)::integer from public.tenants),1,'landlord B sees only own tenant');
select * from finish();
rollback;
