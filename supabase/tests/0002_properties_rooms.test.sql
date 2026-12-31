-- M2 properties and rooms: landlord isolation, validation and ownership.
begin;
select plan(13);
insert into auth.users (id,aud,role,email,encrypted_password,email_confirmed_at,created_at,updated_at) values
('41111111-1111-4111-8111-111111111111','authenticated','authenticated','m2-a@example.test','',now(),now(),now()),
('42222222-2222-4222-8222-222222222222','authenticated','authenticated','m2-b@example.test','',now(),now(),now());
insert into public.properties (id,landlord_id,name,full_address,city,state,pin_code) values
('51111111-1111-4111-8111-111111111111','41111111-1111-4111-8111-111111111111','A Home','1 Example Road','Hyderabad','Telangana','500001'),
('52222222-2222-4222-8222-222222222222','42222222-2222-4222-8222-222222222222','B Home','2 Example Road','Hyderabad','Telangana','500002');
insert into public.rooms (id,property_id,landlord_id,room_number,floor) values
('61111111-1111-4111-8111-111111111111','51111111-1111-4111-8111-111111111111','41111111-1111-4111-8111-111111111111', '101', null, 'Ground'),
('62222222-2222-4222-8222-222222222222','52222222-2222-4222-8222-222222222222','42222222-2222-4222-8222-222222222222','101',null);
set local role authenticated;
set local request.jwt.claim.sub = '41111111-1111-4111-8111-111111111111';
select is((select count(*)::integer from public.properties),1,'landlord A sees only their property');
select is((select count(*)::integer from public.rooms),1,'landlord A sees only their room');
select throws_ok($$$insert into public.properties (landlord_id,name,full_address,city,state,pin_code) values ('42222222-2222-4222-8222-222222222222','Forged','3 Example Road','Hyderabad','Telangana','500003')$$$, '42501', null, 'landlord A cannot create property for B');
select throws_ok($$$insert into public.rooms (property_id,landlord_id,room_number) values ('52222222-2222-4222-8222-222222222222','41111111-1111-4111-8111-111111111111','202')$$$, '42501', null, 'room cannot reference another landlord property');
select throws_ok($$$insert into public.rooms (property_id,landlord_id,room_number) values ('51111111-1111-4111-8111-111111111111','41111111-1111-4111-8111-111111111111',' 101 ')$$$, '23505', null, 'duplicate room identifier in same property is rejected');
select throws_ok($$$insert into public.properties (landlord_id,name,full_address,city,state,pin_code) values ('41111111-1111-4111-8111-111111111111','Bad PIN','4 Example Road','Hyderabad','Telangana','012345')$$$, '23514', null, 'invalid Indian PIN code is rejected');
select throws_ok($$$insert into public.properties (landlord_id,name,full_address,city,state,pin_code) values ('41111111-1111-4111-8111-111111111111','  ','4 Example Road','Hyderabad','Telangana','500004')$$$, '23514', null, 'blank property name is rejected');
select is_empty($$$update public.properties set name='tampered' where id='52222222-2222-4222-8222-222222222222' returning id$$$,'landlord A cannot update landlord B property');
select is_empty($$$update public.rooms set room_number='999' where id='62222222-2222-4222-8222-222222222222' returning id$$$,'landlord A cannot update landlord B room');
select throws_ok($$$delete from public.properties where id='51111111-1111-4111-8111-111111111111'$$$, '42501', null, 'property deletion is not granted');
select throws_ok($$$delete from public.rooms where id='61111111-1111-4111-8111-111111111111'$$$, '42501', null, 'room deletion is not granted');
set local request.jwt.claim.sub = '42222222-2222-4222-8222-222222222222';
select is((select count(*)::integer from public.properties),1,'landlord B sees only their property');
select is((select count(*)::integer from public.rooms),1,'landlord B sees only their room');
select * from finish();
rollback;
