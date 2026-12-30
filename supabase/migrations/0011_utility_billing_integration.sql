-- M10: attach utility readings to a tenancy's monthly rent snapshot.
alter table public.utility_readings add constraint utility_readings_id_owner_unique unique(id,landlord_id);
alter table public.rent_records
 add column if not exists utility_due numeric(12,2) not null default 0 check(utility_due >= 0);
create table if not exists public.utility_charges (
 id uuid primary key default gen_random_uuid(),
 landlord_id uuid not null references auth.users(id) on delete restrict,
 reading_id uuid not null,
 tenancy_id uuid not null,
 rent_record_id uuid not null,
 amount numeric(12,2) not null check(amount >= 0),
 created_at timestamptz not null default now(),
 constraint utility_charges_reading_unique unique(reading_id),
 constraint utility_charges_reading_owner_fk foreign key(reading_id,landlord_id)
  references public.utility_readings(id,landlord_id) on update restrict on delete restrict,
 constraint utility_charges_tenancy_owner_fk foreign key(tenancy_id,landlord_id)
  references public.tenancies(id,landlord_id) on update restrict on delete restrict,
 constraint utility_charges_rent_owner_fk foreign key(rent_record_id,landlord_id)
  references public.rent_records(id,landlord_id) on update restrict on delete restrict
);
create index if not exists utility_charges_owner_rent_idx on public.utility_charges(landlord_id,rent_record_id);
alter table public.utility_charges enable row level security;
revoke all on table public.utility_charges from anon,authenticated;
grant select on table public.utility_charges to authenticated;
drop policy if exists utility_charges_owner_select on public.utility_charges;
create policy utility_charges_owner_select on public.utility_charges for select to authenticated using((select auth.uid())=landlord_id);

create or replace function public.bill_utility_reading(
 p_reading_id uuid,
 p_tenancy_id uuid,
 p_billing_month date
) returns public.utility_charges
language plpgsql security definer set search_path = ''
as $$
declare
 v_owner uuid := auth.uid();
 v_reading public.utility_readings%rowtype;
 v_meter public.utility_meters%rowtype;
 v_tenancy public.tenancies%rowtype;
 v_rent public.rent_records%rowtype;
 v_existing public.utility_charges%rowtype;
 v_result public.utility_charges%rowtype;
begin
 if v_owner is null then raise exception 'Authentication required' using errcode='42501'; end if;
 if p_billing_month is null or p_billing_month <> date_trunc('month',p_billing_month)::date then
  raise exception 'Billing month must be the first day of a month' using errcode='22023';
 end if;
 select * into v_reading from public.utility_readings where id=p_reading_id and landlord_id=v_owner for update;
 if not found then raise exception 'Utility reading not found' using errcode='P0002'; end if;
 select * into v_meter from public.utility_meters where id=v_reading.meter_id and landlord_id=v_owner;
 if not found then raise exception 'Utility meter not found' using errcode='P0002'; end if;
 select * into v_tenancy from public.tenancies where id=p_tenancy_id and landlord_id=v_owner
  and property_id=v_meter.property_id
  and (v_meter.room_id is null or room_id=v_meter.room_id)
  and start_date <= v_reading.reading_date
  and (end_date is null or end_date >= v_reading.reading_date);
 if not found then raise exception 'Tenancy does not match the meter property/room and reading date' using errcode='22023'; end if;
 if p_billing_month <> date_trunc('month',v_reading.reading_date)::date then
  raise exception 'Reading can only be billed in its reading month' using errcode='22023';
 end if;
 select * into v_existing from public.utility_charges where reading_id=p_reading_id and landlord_id=v_owner;
 if found then
  if v_existing.tenancy_id <> p_tenancy_id or v_existing.rent_record_id is null then
   raise exception 'Reading has already been billed to another tenancy' using errcode='23505';
  end if;
  return v_existing;
 end if;
 perform public.generate_monthly_rent_records(p_billing_month);
 select * into v_rent from public.rent_records where tenancy_id=p_tenancy_id and billing_month=p_billing_month and landlord_id=v_owner for update;
 if not found then raise exception 'Rent record for this tenancy and month was not generated' using errcode='P0002'; end if;
 insert into public.utility_charges(landlord_id,reading_id,tenancy_id,rent_record_id,amount)
 values(v_owner,p_reading_id,p_tenancy_id,v_rent.id,v_reading.total_charge)
 returning * into v_result;
 update public.rent_records set utility_due=utility_due+v_reading.total_charge where id=v_rent.id and landlord_id=v_owner;
 return v_result;
end;
$$;
revoke all on function public.bill_utility_reading(uuid,uuid,date) from public,anon;
grant execute on function public.bill_utility_reading(uuid,uuid,date) to authenticated;

-- Payment cap now includes utility charges attached to the rent snapshot.
create or replace function public.record_rent_payment(
 p_rent_record_id uuid,p_amount numeric,p_payment_date date,p_idempotency_key uuid,
 p_method text default null,p_reference text default null
) returns public.payments language plpgsql security definer set search_path=''
as $$
declare
 v_landlord uuid:=auth.uid(); v_rent public.rent_records%rowtype;
 v_existing public.payments%rowtype; v_paid numeric(12,2); v_result public.payments%rowtype;
begin
 if v_landlord is null then raise exception 'Authentication required' using errcode='42501'; end if;
 if p_amount is null or p_amount<=0 or p_amount<>round(p_amount,2) then raise exception 'Payment amount must be positive with at most two decimal places' using errcode='22023'; end if;
 if p_payment_date is null or p_payment_date>(now() at time zone 'Asia/Kolkata')::date then raise exception 'Payment date cannot be in the future' using errcode='22023'; end if;
 if p_idempotency_key is null then raise exception 'Idempotency key is required' using errcode='22023'; end if;
 select * into v_existing from public.payments where landlord_id=v_landlord and idempotency_key=p_idempotency_key;
 if found then
  if v_existing.rent_record_id<>p_rent_record_id or v_existing.amount<>p_amount or v_existing.payment_date<>p_payment_date
   or v_existing.method is distinct from nullif(btrim(p_method),'') or v_existing.reference is distinct from nullif(btrim(p_reference),'') then
   raise exception 'Idempotency key was already used for a different payment' using errcode='23505';
  end if; return v_existing;
 end if;
 select * into v_rent from public.rent_records where id=p_rent_record_id and landlord_id=v_landlord for update;
 if not found then raise exception 'Rent record not found' using errcode='P0002'; end if;
 select * into v_existing from public.payments where landlord_id=v_landlord and idempotency_key=p_idempotency_key;
 if found then
  if v_existing.rent_record_id<>p_rent_record_id or v_existing.amount<>p_amount or v_existing.payment_date<>p_payment_date
   or v_existing.method is distinct from nullif(btrim(p_method),'') or v_existing.reference is distinct from nullif(btrim(p_reference),'') then
   raise exception 'Idempotency key was already used for a different payment' using errcode='23505';
  end if; return v_existing;
 end if;
 select coalesce(sum(p.amount),0) into v_paid from public.payments p
 where p.rent_record_id=p_rent_record_id and p.landlord_id=v_landlord
 and not exists(select 1 from public.payment_reversals pr where pr.payment_id=p.id and pr.landlord_id=v_landlord);
 if p_amount>v_rent.rent_due+v_rent.utility_due-v_paid then
  raise exception 'Payment exceeds remaining rent and utility balance' using errcode='22023';
 end if;
 insert into public.payments(landlord_id,rent_record_id,amount,payment_date,idempotency_key,method,reference)
 values(v_landlord,p_rent_record_id,p_amount,p_payment_date,p_idempotency_key,nullif(btrim(p_method),''),nullif(btrim(p_reference),''))
 on conflict(landlord_id,idempotency_key) do nothing returning * into v_result;
 if not found then
  select * into v_existing from public.payments where landlord_id=v_landlord and idempotency_key=p_idempotency_key;
  if v_existing.rent_record_id<>p_rent_record_id or v_existing.amount<>p_amount or v_existing.payment_date<>p_payment_date
   or v_existing.method is distinct from nullif(btrim(p_method),'') or v_existing.reference is distinct from nullif(btrim(p_reference),'') then
   raise exception 'Idempotency key was already used for a different payment' using errcode='23505';
  end if; return v_existing;
 end if;
 return v_result;
end;
$$;
revoke all on function public.record_rent_payment(uuid,numeric,date,uuid,text,text) from public,anon;
grant execute on function public.record_rent_payment(uuid,numeric,date,uuid,text,text) to authenticated;
