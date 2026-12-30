-- M15: landlord-owned maintenance requests and work history.
alter table public.rooms
  add constraint rooms_id_property_owner_unique unique (id, property_id, landlord_id);

create table public.maintenance_requests (
  id uuid primary key default gen_random_uuid(),
  landlord_id uuid not null references auth.users(id) on delete restrict,
  property_id uuid not null,
  room_id uuid,
  title text not null check (char_length(btrim(title)) between 3 and 120),
  description text not null check (char_length(btrim(description)) between 3 and 4000),
  category text not null default 'general'
    check (category in ('plumbing','electrical','appliance','structural','cleaning','pest_control','general','other')),
  priority text not null default 'normal' check (priority in ('low','normal','high','urgent')),
  status text not null default 'open' check (status in ('open','scheduled','in_progress','completed','cancelled')),
  reported_date date not null default (now() at time zone 'Asia/Kolkata')::date,
  scheduled_date date,
  completed_date date,
  resolution_notes text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  constraint maintenance_property_owner_fk foreign key (property_id,landlord_id)
    references public.properties(id,landlord_id) on update restrict on delete restrict,
  constraint maintenance_room_property_owner_fk foreign key (room_id,property_id,landlord_id)
    references public.rooms(id,property_id,landlord_id) on update restrict on delete restrict,
  constraint maintenance_completion_consistency check (
    (status = 'completed' and completed_date is not null) or
    (status <> 'completed' and completed_date is null)
  ),
  constraint maintenance_scheduled_date_check check (scheduled_date is null or scheduled_date >= reported_date),
  constraint maintenance_completed_date_check check (completed_date is null or completed_date >= reported_date)
);

create index maintenance_owner_status_date_idx
  on public.maintenance_requests(landlord_id,status,reported_date desc);
create index maintenance_property_date_idx
  on public.maintenance_requests(landlord_id,property_id,reported_date desc);

create trigger maintenance_requests_set_updated_at before update on public.maintenance_requests
  for each row execute function public.set_updated_at();

alter table public.maintenance_requests enable row level security;
revoke all on table public.maintenance_requests from anon,authenticated;
grant select,insert,update,delete on table public.maintenance_requests to authenticated;

create policy maintenance_select_own on public.maintenance_requests
  for select to authenticated using ((select auth.uid()) = landlord_id);
create policy maintenance_insert_own on public.maintenance_requests
  for insert to authenticated with check (
    (select auth.uid()) = landlord_id and
    exists(select 1 from public.properties p where p.id=property_id and p.landlord_id=(select auth.uid())) and
    (room_id is null or exists(select 1 from public.rooms r where r.id=room_id and r.property_id=property_id and r.landlord_id=(select auth.uid())))
  );
create policy maintenance_update_own on public.maintenance_requests
  for update to authenticated using ((select auth.uid()) = landlord_id)
  with check (
    (select auth.uid()) = landlord_id and
    exists(select 1 from public.properties p where p.id=property_id and p.landlord_id=(select auth.uid())) and
    (room_id is null or exists(select 1 from public.rooms r where r.id=room_id and r.property_id=property_id and r.landlord_id=(select auth.uid())))
  );
create policy maintenance_delete_own on public.maintenance_requests
  for delete to authenticated using ((select auth.uid()) = landlord_id);
