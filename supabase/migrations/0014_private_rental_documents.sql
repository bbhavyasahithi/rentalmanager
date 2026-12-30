-- M14: private rental agreements and property/tenant documents.
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('rental-documents', 'rental-documents', false, 10485760,
        array['application/pdf','image/jpeg','image/png'])
on conflict (id) do update set
  public = false,
  file_size_limit = 10485760,
  allowed_mime_types = excluded.allowed_mime_types;

create table if not exists public.property_documents (
 id uuid primary key default gen_random_uuid(),
 landlord_id uuid not null references auth.users(id) on delete restrict,
 property_id uuid not null,
 tenant_id uuid,
 tenancy_id uuid,
 document_name text not null check (char_length(btrim(document_name)) between 1 and 160),
 storage_path text not null unique,
 mime_type text not null check (mime_type in ('application/pdf','image/jpeg','image/png')),
 file_size_bytes bigint not null check (file_size_bytes between 1 and 10485760),
 created_at timestamptz not null default now(),
 constraint property_documents_property_owner_fk foreign key (property_id, landlord_id)
   references public.properties(id, landlord_id) on delete restrict,
 constraint property_documents_tenant_owner_fk foreign key (tenant_id, landlord_id)
   references public.tenants(id, landlord_id) on delete restrict,
 constraint property_documents_tenancy_owner_fk foreign key (tenancy_id, landlord_id)
   references public.tenancies(id, landlord_id) on delete restrict,
 constraint property_documents_tenancy_property_fk foreign key (tenancy_id, property_id)
   references public.tenancies(id, property_id) on delete restrict,
 constraint property_documents_tenant_tenancy_fk foreign key (tenancy_id, tenant_id)
   references public.tenancies(id, tenant_id) on delete restrict,
 constraint property_documents_tenancy_requires_tenant check (tenancy_id is null or tenant_id is not null)
);
create index if not exists property_documents_owner_property_idx
 on public.property_documents(landlord_id, property_id, created_at desc);
alter table public.property_documents enable row level security;
revoke all on public.property_documents from anon, authenticated;
grant select, insert, delete on public.property_documents to authenticated;
create policy property_documents_select_own on public.property_documents for select to authenticated
 using ((select auth.uid()) = landlord_id);
create policy property_documents_insert_own on public.property_documents for insert to authenticated
 with check ((select auth.uid()) = landlord_id and storage_path like landlord_id::text || '/%');
create policy property_documents_delete_own on public.property_documents for delete to authenticated
 using ((select auth.uid()) = landlord_id);

drop policy if exists rental_documents_select_own on storage.objects;
create policy rental_documents_select_own on storage.objects for select to authenticated
 using (bucket_id = 'rental-documents' and (storage.foldername(name))[1] = (select auth.uid())::text);
drop policy if exists rental_documents_insert_own on storage.objects;
create policy rental_documents_insert_own on storage.objects for insert to authenticated
 with check (bucket_id = 'rental-documents' and (storage.foldername(name))[1] = (select auth.uid())::text);
drop policy if exists rental_documents_delete_own on storage.objects;
create policy rental_documents_delete_own on storage.objects for delete to authenticated
 using (bucket_id = 'rental-documents' and (storage.foldername(name))[1] = (select auth.uid())::text);
