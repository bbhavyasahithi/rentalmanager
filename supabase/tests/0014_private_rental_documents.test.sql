-- M14: private document metadata, tenancy identity and landlord isolation.
begin;
select plan(15);

insert into auth.users (id,aud,role,email,encrypted_password,email_confirmed_at,created_at,updated_at) values
('a4111111-1111-4111-8111-111111111111','authenticated','authenticated','m14-a@example.test','',now(),now(),now()),
('a4222222-2222-4222-8222-222222222222','authenticated','authenticated','m14-b@example.test','',now(),now(),now());

insert into public.properties (id,landlord_id,name,full_address,city,state,pin_code) values
('a5111111-1111-4111-8111-111111111111','a4111111-1111-4111-8111-111111111111','A Home','1 Example Road','Hyderabad','Telangana','500001'),
('a5222222-2222-4222-8222-222222222222','a4222222-2222-4222-8222-222222222222','B Home','2 Example Road','Hyderabad','Telangana','500002');
insert into public.rooms (id,property_id,landlord_id,room_number) values
('a6111111-1111-4111-8111-111111111111','a5111111-1111-4111-8111-111111111111','a4111111-1111-4111-8111-111111111111','101'),
('a6222222-2222-4222-8222-222222222222','a5222222-2222-4222-8222-222222222222','a4222222-2222-4222-8222-222222222222','101');
insert into public.tenants (id,landlord_id,full_name,phone) values
('a7111111-1111-4111-8111-111111111111','a4111111-1111-4111-8111-111111111111','Tenant A1','9876543210'),
('a7122222-2222-4222-8222-222222222222','a4111111-1111-4111-8111-111111111111','Tenant A2','9876543211'),
('a7222222-2222-4222-8222-222222222222','a4222222-2222-4222-8222-222222222222','Tenant B','9876543212');
insert into public.tenancies (id,landlord_id,tenant_id,property_id,room_id,start_date,monthly_rent) values
('a8111111-1111-4111-8111-111111111111','a4111111-1111-4111-8111-111111111111','a7111111-1111-4111-8111-111111111111','a5111111-1111-4111-8111-111111111111','a6111111-1111-4111-8111-111111111111','2026-01-01',12000),
('a8222222-2222-4222-8222-222222222222','a4222222-2222-4222-8222-222222222222','a7222222-2222-4222-8222-222222222222','a5222222-2222-4222-8222-222222222222','a6222222-2222-4222-8222-222222222222','2026-01-01',12000);
insert into public.property_documents
(id,landlord_id,property_id,tenant_id,tenancy_id,document_name,storage_path,mime_type,file_size_bytes) values
('a9111111-1111-4111-8111-111111111111','a4111111-1111-4111-8111-111111111111','a5111111-1111-4111-8111-111111111111','a7111111-1111-4111-8111-111111111111','a8111111-1111-4111-8111-111111111111','A agreement','a4111111-1111-4111-8111-111111111111/a5111111-1111-4111-8111-111111111111/a.pdf','application/pdf',100),
('a9222222-2222-4222-8222-222222222222','a4222222-2222-4222-8222-222222222222','a5222222-2222-4222-8222-222222222222','a7222222-2222-4222-8222-222222222222','a8222222-2222-4222-8222-222222222222','B agreement','a4222222-2222-4222-8222-222222222222/a5222222-2222-4222-8222-222222222222/b.pdf','application/pdf',100);

select has_table('public','property_documents','property document metadata table exists');
select has_column('public','property_documents','storage_path','storage path is recorded');
select has_column('public','property_documents','tenancy_id','documents can be linked to a tenancy');
select has_unique('public','tenancies','tenancies_document_identity_unique','tenancy exposes a composite identity for document links');
select has_fk('public','property_documents','property_documents_tenancy_identity_fk','document tenancy, tenant and property must match');
select ok((select relrowsecurity from pg_class where oid='public.property_documents'::regclass),'document metadata has RLS enabled');
select is((select public from storage.buckets where id='rental-documents'),false,'rental document bucket is private');
select is((select file_size_limit from storage.buckets where id='rental-documents'),10485760::bigint,'document bucket enforces 10 MB maximum');
select is((select cardinality(allowed_mime_types) from storage.buckets where id='rental-documents'),3,'bucket allows only PDF, JPG and PNG');
select has_policy('storage','objects','rental_documents_select_own','storage reads are restricted by owner folder');
select has_policy('storage','objects','rental_documents_insert_own','storage uploads are restricted by owner folder');
select has_policy('storage','objects','rental_documents_delete_own','storage deletes are restricted by owner folder');

set local role authenticated;
set local request.jwt.claim.sub = 'a4111111-1111-4111-8111-111111111111';
select is((select count(*)::integer from public.property_documents),1,'landlord A sees only own document metadata');
select throws_ok($$$insert into public.property_documents (landlord_id,property_id,tenant_id,tenancy_id,document_name,storage_path,mime_type,file_size_bytes) values ('a4111111-1111-4111-8111-111111111111','a5111111-1111-4111-8111-111111111111','a7122222-2222-4222-8222-222222222222','a8111111-1111-4111-8111-111111111111','Mismatched tenant','a4111111-1111-4111-8111-111111111111/mismatch.pdf','application/pdf',100)$$$, '23503', null, 'document tenant must match its linked tenancy');
select throws_ok($$$insert into public.property_documents (landlord_id,property_id,tenant_id,tenancy_id,document_name,storage_path,mime_type,file_size_bytes) values ('a4222222-2222-4222-8222-222222222222','a5222222-2222-4222-8222-222222222222','a7222222-2222-4222-8222-222222222222','a8222222-2222-4222-8222-222222222222','Forged owner','a4222222-2222-4222-8222-222222222222/forged.pdf','application/pdf',100)$$$, '42501', null, 'landlord A cannot insert landlord B document metadata');
select * from finish();
rollback;
