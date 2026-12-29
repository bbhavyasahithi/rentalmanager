-- M4: immutable rent snapshots, partial payments and audited reversals.
-- MVP assumes landlord-local dates are Asia/Kolkata until profiles stores a timezone.
create table if not exists public.rent_records (
    id uuid primary key default gen_random_uuid(),
    landlord_id uuid not null references auth.users(id) on delete restrict,
    tenancy_id uuid not null,
    billing_month date not null check (billing_month = date_trunc('month', billing_month)::date),
    period_start date not null,
    period_end date not null,
    rent_due numeric(12,2) not null check (rent_due > 0),
    due_date date not null,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    constraint rent_records_id_landlord_unique unique (id, landlord_id),
    constraint rent_records_period_valid check (period_end >= period_start),
    constraint rent_records_tenancy_owner_fk foreign key (tenancy_id, landlord_id)
        references public.tenancies (id, landlord_id) on update restrict on delete restrict,
    constraint rent_records_tenancy_month_unique unique (tenancy_id, billing_month)
);

create index if not exists rent_records_landlord_month_due_idx
    on public.rent_records (landlord_id, billing_month, due_date);

drop trigger if exists rent_records_set_updated_at on public.rent_records;
create trigger rent_records_set_updated_at before update on public.rent_records
for each row execute function public.set_updated_at();

create table if not exists public.payments (
    id uuid primary key default gen_random_uuid(),
    landlord_id uuid not null references auth.users(id) on delete restrict,
    rent_record_id uuid not null,
    amount numeric(12,2) not null check (amount > 0),
    payment_date date not null,
    idempotency_key uuid not null,
    method text,
    reference text,
    created_at timestamptz not null default now(),
    constraint payments_id_landlord_unique unique (id, landlord_id),
    constraint payments_idempotency_unique unique (landlord_id, idempotency_key),
    constraint payments_rent_record_owner_fk foreign key (rent_record_id, landlord_id)
        references public.rent_records (id, landlord_id) on update restrict on delete restrict,
    constraint payments_method_nonblank check (method is null or char_length(btrim(method)) > 0),
    constraint payments_reference_nonblank check (reference is null or char_length(btrim(reference)) > 0)
);

create index if not exists payments_landlord_record_date_idx
    on public.payments (landlord_id, rent_record_id, payment_date desc);

create table if not exists public.payment_reversals (
    id uuid primary key default gen_random_uuid(),
    landlord_id uuid not null references auth.users(id) on delete restrict,
    payment_id uuid not null,
    reason text not null check (char_length(btrim(reason)) > 0),
    reversed_at timestamptz not null default now(),
    constraint payment_reversals_payment_unique unique (payment_id),
    constraint payment_reversals_payment_owner_fk foreign key (payment_id, landlord_id)
        references public.payments (id, landlord_id) on update restrict on delete restrict
);

create index if not exists payment_reversals_landlord_payment_idx
    on public.payment_reversals (landlord_id, payment_id);

alter table public.rent_records enable row level security;
alter table public.payments enable row level security;
alter table public.payment_reversals enable row level security;

revoke all on table public.rent_records, public.payments, public.payment_reversals from anon, authenticated;
grant select on table public.rent_records to authenticated;
grant select on table public.payments to authenticated;
grant select on table public.payment_reversals to authenticated;

drop policy if exists rent_records_select_own on public.rent_records;
create policy rent_records_select_own on public.rent_records for select to authenticated
using ((select auth.uid()) = landlord_id);
drop policy if exists rent_records_insert_own on public.rent_records;
drop policy if exists rent_records_update_own on public.rent_records;

drop policy if exists payments_select_own on public.payments;
create policy payments_select_own on public.payments for select to authenticated
using ((select auth.uid()) = landlord_id);
drop policy if exists payments_insert_own on public.payments;
create policy payments_insert_own on public.payments for insert to authenticated
with check (
    (select auth.uid()) = landlord_id
    and exists (select 1 from public.rent_records r where r.id = rent_record_id and r.landlord_id = (select auth.uid()))
);

drop policy if exists payment_reversals_select_own on public.payment_reversals;
create policy payment_reversals_select_own on public.payment_reversals for select to authenticated
using ((select auth.uid()) = landlord_id);
drop policy if exists payment_reversals_insert_own on public.payment_reversals;
create policy payment_reversals_insert_own on public.payment_reversals for insert to authenticated
with check (
    (select auth.uid()) = landlord_id
    and exists (select 1 from public.payments p where p.id = payment_id and p.landlord_id = (select auth.uid()))
);

-- A payment and its idempotency key are committed in one transaction. The
-- rent row lock serializes concurrent partial payments for the same bill.
create or replace function public.record_rent_payment(
    p_rent_record_id uuid,
    p_amount numeric,
    p_payment_date date,
    p_idempotency_key uuid,
    p_method text default null,
    p_reference text default null
) returns public.payments
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_landlord uuid := auth.uid();
    v_rent public.rent_records%rowtype;
    v_existing public.payments%rowtype;
    v_paid numeric(12,2);
    v_result public.payments%rowtype;
begin
    if v_landlord is null then raise exception 'Authentication required' using errcode = '42501'; end if;
    if p_amount is null or p_amount <= 0 then raise exception 'Payment amount must be positive' using errcode = '22023'; end if;
    if p_amount <> round(p_amount, 2) then
        raise exception 'Payment amount cannot have more than two decimal places' using errcode = '22023';
    end if;
    if p_payment_date is null or p_payment_date > (now() at time zone 'Asia/Kolkata')::date then
        raise exception 'Payment date cannot be in the future' using errcode = '22023';
    end if;
    if p_idempotency_key is null then raise exception 'Idempotency key is required' using errcode = '22023'; end if;

    select * into v_existing from public.payments
    where landlord_id = v_landlord and idempotency_key = p_idempotency_key;
    if found then
        if v_existing.rent_record_id <> p_rent_record_id or v_existing.amount <> p_amount
            or v_existing.payment_date <> p_payment_date
            or v_existing.method is distinct from nullif(btrim(p_method), '')
            or v_existing.reference is distinct from nullif(btrim(p_reference), '') then
            raise exception 'Idempotency key was already used for a different payment' using errcode = '23505';
        end if;
        return v_existing;
    end if;

    select * into v_rent from public.rent_records
    where id = p_rent_record_id and landlord_id = v_landlord
    for update;
    if not found then raise exception 'Rent record not found' using errcode = 'P0002'; end if;

    -- Another request using the same key may have committed while this call
    -- waited for the rent-row lock. Recheck before balance validation so an
    -- identical concurrent retry returns the committed payment, not an
    -- erroneous overpayment response.
    select * into v_existing from public.payments
    where landlord_id = v_landlord and idempotency_key = p_idempotency_key;
    if found then
        if v_existing.rent_record_id <> p_rent_record_id or v_existing.amount <> p_amount
            or v_existing.payment_date <> p_payment_date
            or v_existing.method is distinct from nullif(btrim(p_method), '')
            or v_existing.reference is distinct from nullif(btrim(p_reference), '') then
            raise exception 'Idempotency key was already used for a different payment' using errcode = '23505';
        end if;
        return v_existing;
    end if;

    select coalesce(sum(p.amount), 0) into v_paid
    from public.payments p
    where p.rent_record_id = p_rent_record_id and p.landlord_id = v_landlord
      and not exists (
          select 1 from public.payment_reversals pr
          where pr.payment_id = p.id and pr.landlord_id = v_landlord
      );
    if p_amount > v_rent.rent_due - v_paid then
        raise exception 'Payment exceeds remaining rent balance' using errcode = '22023';
    end if;

    insert into public.payments (landlord_id, rent_record_id, amount, payment_date, idempotency_key, method, reference)
    values (v_landlord, p_rent_record_id, p_amount, p_payment_date, p_idempotency_key, nullif(btrim(p_method), ''), nullif(btrim(p_reference), ''))
    on conflict (landlord_id, idempotency_key) do nothing
    returning * into v_result;

    if not found then
        select * into v_existing from public.payments
        where landlord_id = v_landlord and idempotency_key = p_idempotency_key;
        if v_existing.rent_record_id <> p_rent_record_id or v_existing.amount <> p_amount
            or v_existing.payment_date <> p_payment_date
            or v_existing.method is distinct from nullif(btrim(p_method), '')
            or v_existing.reference is distinct from nullif(btrim(p_reference), '') then
            raise exception 'Idempotency key was already used for a different payment' using errcode = '23505';
        end if;
        return v_existing;
    end if;
    return v_result;
end;
$$;

create or replace function public.reverse_rent_payment(
    p_payment_id uuid,
    p_reason text
) returns public.payment_reversals
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_landlord uuid := auth.uid();
    v_rent_record_id uuid;
    v_rent public.rent_records%rowtype;
    v_payment public.payments%rowtype;
    v_existing public.payment_reversals%rowtype;
    v_result public.payment_reversals%rowtype;
begin
    if v_landlord is null then raise exception 'Authentication required' using errcode = '42501'; end if;
    if p_reason is null or char_length(btrim(p_reason)) = 0 then
        raise exception 'A reversal reason is required' using errcode = '22023';
    end if;

    -- Keep the same lock order as record_rent_payment: rent record first,
    -- then payment. This serializes a reversal with balance-changing payments
    -- for the same bill and avoids a payment/rent lock-order deadlock.
    select rent_record_id into v_rent_record_id
    from public.payments
    where id = p_payment_id and landlord_id = v_landlord;
    if not found then raise exception 'Payment not found' using errcode = 'P0002'; end if;

    select * into v_rent from public.rent_records
    where id = v_rent_record_id and landlord_id = v_landlord
    for update;
    if not found then raise exception 'Rent record not found' using errcode = 'P0002'; end if;

    select * into v_payment from public.payments
    where id = p_payment_id and landlord_id = v_landlord
    for update;
    if not found then raise exception 'Payment not found' using errcode = 'P0002'; end if;

    -- A retry after a lost response returns the already committed reversal.
    select * into v_existing from public.payment_reversals
    where payment_id = p_payment_id and landlord_id = v_landlord;
    if found then return v_existing; end if;

    insert into public.payment_reversals (landlord_id, payment_id, reason)
    values (v_landlord, p_payment_id, btrim(p_reason))
    returning * into v_result;
    return v_result;
end;
$$;

revoke all on function public.record_rent_payment(uuid,numeric,date,uuid,text,text) from public, anon;
revoke all on function public.reverse_rent_payment(uuid,text) from public, anon;
grant execute on function public.record_rent_payment(uuid,numeric,date,uuid,text,text) to authenticated;
grant execute on function public.reverse_rent_payment(uuid,text) to authenticated;

-- Generate missing calendar-month rent snapshots for the signed-in landlord.
-- Returns the number of newly inserted records; repeated calls are harmless.
create or replace function public.generate_monthly_rent_records(
    p_billing_month date
) returns integer
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_landlord uuid := auth.uid();
    v_month_start date;
    v_month_end date;
    v_inserted integer := 0;
begin
    if v_landlord is null then
        raise exception 'Authentication required' using errcode = '42501';
    end if;
    if p_billing_month is null or p_billing_month <> date_trunc('month', p_billing_month)::date then
        raise exception 'Billing month must be the first day of a month' using errcode = '22023';
    end if;
    v_month_start := p_billing_month;
    v_month_end := (p_billing_month + interval '1 month - 1 day')::date;

    with eligible as (
        select
            t.id as tenancy_id,
            t.landlord_id,
            greatest(t.start_date, v_month_start) as period_start,
            least(coalesce(t.end_date, v_month_end), v_month_end) as period_end,
            t.monthly_rent,
            (v_month_end - v_month_start + 1)::numeric as month_days,
            (least(coalesce(t.end_date, v_month_end), v_month_end)
                - greatest(t.start_date, v_month_start) + 1)::numeric as eligible_days,
            (t.start_date > v_month_start) as partial_first,
            (t.end_date is not null and t.end_date < v_month_end) as partial_final,
            t.start_date,
            t.end_date
        from public.tenancies t
        where t.landlord_id = v_landlord
          and t.start_date <= v_month_end
          and (t.end_date is null or t.end_date >= v_month_start)
    ),
    prepared as (
        select
            tenancy_id, landlord_id, period_start, period_end,
            round(monthly_rent * eligible_days / month_days, 2) as rent_due,
            case
                when partial_first and partial_final then
                    greatest(
                        5,
                        case when extract(day from start_date) > 5 then extract(day from start_date)::integer else 5 end,
                        case when extract(day from end_date) > 5 then extract(day from end_date)::integer else 5 end
                    )
                when partial_first then
                    greatest(5, case when extract(day from start_date) > 5 then extract(day from start_date)::integer else 5 end)
                when partial_final then
                    greatest(5, case when extract(day from end_date) > 5 then extract(day from end_date)::integer else 5 end)
                else 5
            end as due_day
        from eligible
    ),
    inserted as (
        insert into public.rent_records
            (landlord_id, tenancy_id, billing_month, period_start, period_end, rent_due, due_date)
        select landlord_id, tenancy_id, v_month_start, period_start, period_end,
               rent_due, make_date(extract(year from v_month_start)::integer,
                                  extract(month from v_month_start)::integer, due_day)
        from prepared
        where rent_due > 0
        on conflict (tenancy_id, billing_month) do nothing
        returning id
    )
    select count(*)::integer into v_inserted from inserted;
    return v_inserted;
end;
$$;

revoke all on function public.generate_monthly_rent_records(date) from public, anon;
grant execute on function public.generate_monthly_rent_records(date) to authenticated;
