-- M2: landlord-owned properties and rooms.
create table if not exists public.properties (
 id uuid primary key default gen_random_uuid(),
 landlord_id uuid not null references auth.users(id) on delete restrict,
 name text not null check (char_length(btrim(name)) > 0),
 full_address text not null check (char_length(btrim(full_address)) > 0),
 city text not null check (char_length(btrim(city)) > 0),
 state text not null check (char_length(btrim(state)) > 0),
 pin_code text not null check (pin_code ~ '^[1-9][0-9]{5}$'),
 description text,
 created_at timestamptz not null default now(),
 updated_at timestamptz not null default now(),
 constraint properties_id_landlord_unique unique (id, landlord_id)
);
create index if not exists properties_landlord_created_idx on public.properties (landlord_id, created_at desc);
create table if not exists public.rooms (
 id uuid primary key default gen_random_uuid(),
 property_id uuid not null,
 landlord_id uuid not null references auth.users(id) on delete restrict,
 room_number text not null check (char_length(btrim(room_number)) > 0),
 floor text,
 created_at timestamptz not null default now(),
 updated_at timestamptz not null default now(),
 constraint rooms_property_owner_fk foreign key (property_id, landlord_id)
  references public.properties (id, landlord_id) on update restrict on delete restrict
);
create unique index if not exists rooms_property_room_number_unique on public.rooms (property_id, lower(btrim(room_number)));
create index if not exists rooms_landlord_property_idx on public.rooms (landlord_id, property_id);
drop trigger if exists properties_set_updated_at on public.properties;
create trigger properties_set_updated_at before update on public.properties for each row execute function public.set_updated_at();
drop trigger if exists rooms_set_updated_at on public.rooms;
create trigger rooms_set_updated_at before update on public.rooms for each row execute function public.set_updated_at();
alter table public.properties enable row level security;
alter table public.rooms enable row level security;
revoke all on table public.properties from anon, authenticated;
revoke all on table public.rooms from anon, authenticated;
grant select, insert, update on table public.properties to authenticated;
grant select, insert, update on table public.rooms to authenticated;
drop policy if exists properties_select_own on public.properties;
create policy properties_select_own on public.properties for select to authenticated using ((select auth.uid()) = landlord_id);
drop policy if exists properties_insert_own on public.properties;
create policy properties_insert_own on public.properties for insert to authenticated with check ((select auth.uid()) = landlord_id);
drop policy if exists properties_update_own on public.properties;
create policy properties_update_own on public.properties for update to authenticated using ((select auth.uid()) = landlord_id) with check ((select auth.uid()) = landlord_id);
drop policy if exists rooms_select_own on public.rooms;
create policy rooms_select_own on public.rooms for select to authenticated using ((select auth.uid()) = landlord_id);
drop policy if exists rooms_insert_own on public.rooms;
create policy rooms_insert_own on public.rooms for insert to authenticated with check ((select auth.uid()) = landlord_id and exists (select 1 from public.properties p where p.id = property_id and p.landlord_id = (select auth.uid())));
drop policy if exists rooms_update_own on public.rooms;
create policy rooms_update_own on public.rooms for update to authenticated using ((select auth.uid()) = landlord_id) with check ((select auth.uid()) = landlord_id and exists (select 1 from public.properties p where p.id = property_id and p.landlord_id = (select auth.uid())));
