begin;
select plan(9);
insert into auth.users(id,aud,role,email,encrypted_password,email_confirmed_at,created_at,updated_at)
values('79999999-9999-4999-8999-999999999981','authenticated','authenticated','bill-a@example.test','',now(),now(),now());
insert into public.properties(id,landlord_id,name,full_address,city,state,pin_code)
values('89999999-9999-4999-8999-999999999981','79999999-9999-4999-8999-999999999981','Bill property','1 Bill Road','Hyderabad','Telangana','500081');
insert into public.rooms(id,property_id,landlord_id,room_number)
values('89999999-9999-4999-8999-999999999982','89999999-9999-4999-8999-999999999981','79999999-9999-4999-8999-999999999981','A1');
insert into public.tenants(id,landlord_id,full_name,phone)
values('89999999-9999-4999-8999-999999999983','79999999-9999-4999-8999-999999999981','Utility Tenant','9876543298');
insert into public.tenancies(id,landlord_id,tenant_id,property_id,room_id,start_date,monthly_rent)
values('89999999-9999-4999-8999-999999999984','79999999-9999-4999-8999-999999999981','89999999-9999-4999-8999-999999999983','89999999-9999-4999-8999-999999999981','89999999-9999-4999-8999-999999999982','2026-01-01',10000);
insert into public.utility_meters(id,landlord_id,property_id,room_id,utility_type,meter_name,rate_per_unit)
values('89999999-9999-4999-8999-999999999985','79999999-9999-4999-8999-999999999981','89999999-9999-4999-8999-999999999981','89999999-9999-4999-8999-999999999982','electricity','Room A1',10);
insert into public.utility_readings(id,landlord_id,meter_id,reading_date,previous_reading,current_reading,rate_per_unit)
values('89999999-9999-4999-8999-999999999986','79999999-9999-4999-8999-999999999981','89999999-9999-4999-8999-999999999985','2026-12-20',20,50,10);
set local role authenticated;
set local request.jwt.claim.sub='79999999-9999-4999-8999-999999999981';
select lives_ok($$$select public.bill_utility_reading('89999999-9999-4999-8999-999999999986','89999999-9999-4999-8999-999999999984','2026-12-01')$$$,'reading can be billed to matching active tenancy');
select is((select utility_due from public.rent_records where tenancy_id='89999999-9999-4999-8999-999999999984' and billing_month='2026-12-01'),300::numeric,'utility charge is attached to monthly rent record');
select is((select count(*)::integer from public.utility_charges),1,'utility billing ledger stores one charge');
select is((select (public.bill_utility_reading('89999999-9999-4999-8999-999999999986','89999999-9999-4999-8999-999999999984','2026-12-01')).id), (select id from public.utility_charges limit 1),'retry returns original utility charge');
select throws_ok($$$select public.bill_utility_reading('89999999-9999-4999-8999-999999999986','89999999-9999-4999-8999-999999999984','2027-01-01')$$$, '22023', null, 'reading cannot be billed in a different month');
select is((public.record_rent_payment((select id from public.rent_records where tenancy_id='89999999-9999-4999-8999-999999999984'),10300,'2026-12-21','89999999-9999-4999-8999-999999999987',null,null)).amount,10300::numeric,'payment can settle rent plus utility charge');
select throws_ok($$$select public.record_rent_payment((select id from public.rent_records where tenancy_id='89999999-9999-4999-8999-999999999984'),1,'2026-12-21','89999999-9999-4999-8999-999999999988',null,null)$$$, '22023', null, 'payment beyond combined rent and utility balance rejected');
select is((select count(*)::integer from public.payments),1,'combined settlement is stored in normal payment ledger');
select is((select utility_due from public.rent_records where tenancy_id='89999999-9999-4999-8999-999999999984'),300::numeric,'utility component remains separately auditable');
select * from finish();
rollback;
