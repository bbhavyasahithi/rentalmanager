begin;
select plan(10);
insert into auth.users(id,aud,role,email,encrypted_password,email_confirmed_at,created_at,updated_at) values
('79999999-9999-4999-8999-999999999991','authenticated','authenticated','utility-a@example.test','',now(),now(),now()),
('79999999-9999-4999-8999-999999999992','authenticated','authenticated','utility-b@example.test','',now(),now(),now());
insert into public.properties(id,landlord_id,name,full_address,city,state,pin_code) values
('89999999-9999-4999-8999-999999999991','79999999-9999-4999-8999-999999999991','Utility A','9 Utility Road','Hyderabad','Telangana','500009'),
('89999999-9999-4999-8999-999999999992','79999999-9999-4999-8999-999999999992','Utility B','10 Utility Road','Hyderabad','Telangana','500010');
insert into public.utility_meters(id,landlord_id,property_id,utility_type,meter_name,rate_per_unit)
values('99999999-9999-4999-8999-999999999991','79999999-9999-4999-8999-999999999991','89999999-9999-4999-8999-999999999991','electricity','Main meter',8.5);
set local role authenticated;
set local request.jwt.claim.sub='79999999-9999-4999-8999-999999999991';
select lives_ok($$$insert into public.utility_readings(landlord_id,meter_id,reading_date,previous_reading,current_reading,rate_per_unit) values('79999999-9999-4999-8999-999999999991','99999999-9999-4999-8999-999999999991',current_date,100,150,8.5)$$$,'owner can add reading');
select is((select units_consumed from public.utility_readings limit 1),50::numeric,'units are calculated from readings');
select is((select total_charge from public.utility_readings limit 1),425::numeric,'charge is calculated from units and rate');
select throws_ok($$$insert into public.utility_readings(landlord_id,meter_id,reading_date,previous_reading,current_reading,rate_per_unit) values('79999999-9999-4999-8999-999999999991','99999999-9999-4999-8999-999999999991',current_date,150,149,8.5)$$$, '23514', null, 'decreasing meter reading rejected');
select throws_ok($$$insert into public.utility_readings(landlord_id,meter_id,reading_date,previous_reading,current_reading,rate_per_unit) values('79999999-9999-4999-8999-999999999991','99999999-9999-4999-8999-999999999991','2999-01-01',150,160,8.5)$$$, '23514', null, 'future reading date rejected');
select throws_ok($$$insert into public.utility_readings(landlord_id,meter_id,reading_date,previous_reading,current_reading,rate_per_unit) values('79999999-9999-4999-8999-999999999991','99999999-9999-4999-8999-999999999991',current_date,150,160,8.5)$$$, '23505', null, 'duplicate meter date rejected');
select throws_ok($$$insert into public.utility_meters(landlord_id,property_id,utility_type,meter_name,rate_per_unit) values('79999999-9999-4999-8999-999999999991','89999999-9999-4999-8999-999999999992','water','Other property',2)$$$, '42501', null, 'cannot create meter for another landlord property');
select lives_ok($$$update public.utility_meters set rate_per_unit=9 where id='99999999-9999-4999-8999-999999999991'$$$,'owner can update meter rate');
select is((select count(*)::integer from public.utility_readings),1,'owner can read own meter readings');
set local role authenticated;
set local request.jwt.claim.sub='79999999-9999-4999-8999-999999999992';
select is((select count(*)::integer from public.utility_readings),0,'other landlord cannot read meter readings');
select * from finish();
rollback;
