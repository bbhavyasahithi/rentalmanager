-- M6 hardens payment RPCs for databases that have already applied M4.
-- Keep this forward migration even though 0004 also contains the current
-- definitions: deployed databases do not rerun an already-applied migration.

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

    -- Recheck after acquiring the rent lock: a concurrent retry with this
    -- key may have committed while this request waited.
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

    -- All balance-changing operations lock the rent record before the
    -- payment row. This serializes reversals with payment amount checks.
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

    -- A retry after a lost response returns the original immutable reversal.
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
