-- M9: utility meters and dated consumption readings.
create table if not exists public.utility_meters (
 id uuid primary key default gen_random_uuid(),
 landlord_id uuid not null references auth.users(id) on delete restrict,
 property_id uuid not null,
 room_id uuid,
 utility_type text not null check (utility_type in ('electricity','water')),
 meter_name text not null check (char_length(btrim(meter_name)) > 0),
 unit_label text not null default 'unit' check (char_length(btrim(unit_label)) > 0),
 rate_per_unit numeric(12,4) not null check (rate_per_unit > 0),
 is_active boolean not null default true,
 created_at timestamptz not null default now(),
 updated_at timestamptz not null default now(),
 constraint utility_meters_property_owner_fk foreign key(property_id,landlord_id)
  references public.properties(id,landlord_id) on update restrict on delete restrict,
 constraint utility_meters_room_property_owner_fk foreign key(room_id,property_id,landlord_id)
  references public.rooms(id,property_id,landlord_id) on update restrict on delete restrict,
 constraint utility_meters_id_owner_unique unique(id,landlord_id)
);
create unique index if not exists utility_meters_unique_room_type
 on public.utility_meters(property_id,coalesce(room_id,'00000000-0000-0000-0000-000000000000'::uuid),utility_type,lower(btrim(meter_name)));
create table if not exists public.utility_readings (
 id uuid primary key default gen_random_uuid(),
 landlord_id uuid not null references auth.users(id) on delete restrict,
 meter_id uuid not null,
 reading_date date not null check(reading_date <= (now() at time zone 'Asia/Kolkata')::date),
 previous_reading numeric(14,3) not null check(previous_reading >= 0),
 current_reading numeric(14,3) not null check(current_reading >= previous_reading),
 units_consumed numeric(14,3) generated always as (current_reading-previous_reading) stored,
 rate_per_unit numeric(12,4) not null check(rate_per_unit > 0),
 total_charge numeric(14,2) generated always as (round((current_reading-previous_reading)*rate_per_unit,2)) stored,
 notes text,
 created_at timestamptz not null default now(),
 constraint utility_readings_meter_owner_fk foreign key(meter_id,landlord_id)
  references public.utility_meters(id,landlord_id) on update restrict on delete restrict,
 constraint utility_readings_meter_date_unique unique(meter_id,reading_date)
);
create index if not exists utility_readings_owner_meter_date_idx
 on public.utility_readings(landlord_id,meter_id,reading_date desc);
drop trigger if exists utility_meters_set_updated_at on public.utility_meters;
create trigger utility_meters_set_updated_at before update on public.utility_meters
 for each row execute function public.set_updated_at();
alter table public.utility_meters enable row level security;
alter table public.utility_readings enable row level security;
revoke all on table public.utility_meters,public.utility_readings from anon,authenticated;
grant select,insert,update,delete on public.utility_meters,public.utility_readings to authenticated;
drop policy if exists utility_meters_owner_all on public.utility_meters;
create policy utility_meters_owner_all on public.utility_meters for all to authenticated
 using((select auth.uid())=landlord_id)
 with check((select auth.uid())=landlord_id and exists(select 1 from public.properties p where p.id=property_id and p.landlord_id=(select auth.uid())));
drop policy if exists utility_readings_owner_all on public.utility_readings;
create policy utility_readings_owner_all on public.utility_readings for all to authenticated
 using((select auth.uid())=landlord_id)
 with check((select auth.uid())=landlord_id and exists(select 1 from public.utility_meters m where m.id=meter_id and m.landlord_id=(select auth.uid())));
