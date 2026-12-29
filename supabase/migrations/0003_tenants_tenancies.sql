-- M3: landlord-owned tenants and durable tenancy history.
create extension if not exists btree_gist;

create table if not exists public.tenants (
    id uuid primary key default gen_random_uuid(),
    landlord_id uuid not null references auth.users(id) on delete restrict,
    full_name text not null check (char_length(btrim(full_name)) > 0),
    phone text not null check (char_length(btrim(phone)) >= 8),
    email text,
    alternate_contact text,
    notes text,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    constraint tenants_id_landlord_unique unique (id, landlord_id)
);

create index if not exists tenants_landlord_name_idx
    on public.tenants (landlord_id, lower(full_name));

drop trigger if exists tenants_set_updated_at on public.tenants;
create trigger tenants_set_updated_at before update on public.tenants
for each row execute function public.set_updated_at();

-- Composite room reference ensures the selected room belongs to the selected
-- property and landlord, even if a client submits manipulated identifiers.
alter table public.rooms
    add constraint rooms_id_property_landlord_unique unique (id, property_id, landlord_id);

create table if not exists public.tenancies (
    id uuid primary key default gen_random_uuid(),
    landlord_id uuid not null references auth.users(id) on delete restrict,
    tenant_id uuid not null,
    property_id uuid not null,
    room_id uuid not null,
    start_date date not null,
    end_date date,
    monthly_rent numeric(12,2) not null check (monthly_rent > 0),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    constraint tenancies_id_landlord_unique unique (id, landlord_id),
    constraint tenancies_valid_dates check (end_date is null or end_date >= start_date),
    constraint tenancies_tenant_owner_fk foreign key (tenant_id, landlord_id)
        references public.tenants (id, landlord_id) on update restrict on delete restrict,
    constraint tenancies_property_owner_fk foreign key (property_id, landlord_id)
        references public.properties (id, landlord_id) on update restrict on delete restrict,
    constraint tenancies_room_property_owner_fk foreign key (room_id, property_id, landlord_id)
        references public.rooms (id, property_id, landlord_id) on update restrict on delete restrict,
    constraint tenancies_no_overlapping_room_periods
        exclude using gist (
            room_id with =,
            (daterange(start_date, case when end_date is null then null else end_date + 1 end, '[)')) with &&
        )
);

create index if not exists tenancies_landlord_tenant_start_idx
    on public.tenancies (landlord_id, tenant_id, start_date desc);
create index if not exists tenancies_landlord_room_dates_idx
    on public.tenancies (landlord_id, room_id, start_date, end_date);

drop trigger if exists tenancies_set_updated_at on public.tenancies;
create trigger tenancies_set_updated_at before update on public.tenancies
for each row execute function public.set_updated_at();

alter table public.tenants enable row level security;
alter table public.tenancies enable row level security;

revoke all on table public.tenants from anon, authenticated;
revoke all on table public.tenancies from anon, authenticated;
grant select, insert, update on table public.tenants to authenticated;
grant select, insert, update on table public.tenancies to authenticated;

drop policy if exists tenants_select_own on public.tenants;
create policy tenants_select_own on public.tenants for select to authenticated
using ((select auth.uid()) = landlord_id);
drop policy if exists tenants_insert_own on public.tenants;
create policy tenants_insert_own on public.tenants for insert to authenticated
with check ((select auth.uid()) = landlord_id);
drop policy if exists tenants_update_own on public.tenants;
create policy tenants_update_own on public.tenants for update to authenticated
using ((select auth.uid()) = landlord_id)
with check ((select auth.uid()) = landlord_id);

drop policy if exists tenancies_select_own on public.tenancies;
create policy tenancies_select_own on public.tenancies for select to authenticated
using ((select auth.uid()) = landlord_id);
drop policy if exists tenancies_insert_own on public.tenancies;
create policy tenancies_insert_own on public.tenancies for insert to authenticated
with check (
    (select auth.uid()) = landlord_id
    and exists (select 1 from public.tenants t where t.id = tenant_id and t.landlord_id = (select auth.uid()))
    and exists (select 1 from public.properties p where p.id = property_id and p.landlord_id = (select auth.uid()))
    and exists (select 1 from public.rooms r where r.id = room_id and r.property_id = property_id and r.landlord_id = (select auth.uid()))
);
drop policy if exists tenancies_update_own on public.tenancies;
create policy tenancies_update_own on public.tenancies for update to authenticated
using ((select auth.uid()) = landlord_id)
with check (
    (select auth.uid()) = landlord_id
    and exists (select 1 from public.tenants t where t.id = tenant_id and t.landlord_id = (select auth.uid()))
    and exists (select 1 from public.properties p where p.id = property_id and p.landlord_id = (select auth.uid()))
    and exists (select 1 from public.rooms r where r.id = room_id and r.property_id = property_id and r.landlord_id = (select auth.uid()))
);
