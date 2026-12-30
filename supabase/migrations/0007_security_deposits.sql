-- M6: append-only security-deposit ledger per tenancy.
-- Amounts are stored as positive values; transaction_type determines their effect.
create table if not exists public.security_deposit_transactions (
    id uuid primary key default gen_random_uuid(),
    landlord_id uuid not null references auth.users(id) on delete restrict,
    tenancy_id uuid not null,
    transaction_type text not null check (transaction_type in ('received', 'deduction', 'refund')),
    amount numeric(12,2) not null check (amount > 0),
    transaction_date date not null,
    reason text,
    idempotency_key uuid not null,
    created_at timestamptz not null default now(),
    constraint security_deposit_transactions_id_landlord_unique unique (id, landlord_id),
    constraint security_deposit_transactions_idempotency_unique unique (landlord_id, idempotency_key),
    constraint security_deposit_transactions_tenancy_owner_fk foreign key (tenancy_id, landlord_id)
        references public.tenancies (id, landlord_id) on update restrict on delete restrict,
    constraint security_deposit_reason_nonblank check (reason is null or char_length(btrim(reason)) > 0)
);

create index if not exists security_deposit_transactions_landlord_tenancy_date_idx
    on public.security_deposit_transactions (landlord_id, tenancy_id, transaction_date, created_at);

alter table public.security_deposit_transactions enable row level security;
revoke all on table public.security_deposit_transactions from anon, authenticated;
grant select on table public.security_deposit_transactions to authenticated;

drop policy if exists security_deposit_transactions_select_own on public.security_deposit_transactions;
create policy security_deposit_transactions_select_own
on public.security_deposit_transactions for select to authenticated
using ((select auth.uid()) = landlord_id);

-- All writes go through this function so the balance check is serialized
-- against other deposit transactions for the same tenancy.
create or replace function public.record_security_deposit_transaction(
    p_tenancy_id uuid,
    p_transaction_type text,
    p_amount numeric,
    p_transaction_date date,
    p_reason text,
    p_idempotency_key uuid
) returns public.security_deposit_transactions
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_landlord uuid := auth.uid();
    v_tenancy public.tenancies%rowtype;
    v_existing public.security_deposit_transactions%rowtype;
    v_balance numeric(12,2);
    v_reason text := nullif(btrim(p_reason), '');
    v_result public.security_deposit_transactions%rowtype;
begin
    if v_landlord is null then
        raise exception 'Authentication required' using errcode = '42501';
    end if;
    if p_transaction_type is null or p_transaction_type not in ('received', 'deduction', 'refund') then
        raise exception 'Unsupported deposit transaction type' using errcode = '22023';
    end if;
    if p_amount is null or p_amount <= 0 or p_amount <> round(p_amount, 2) then
        raise exception 'Deposit amount must be positive with at most two decimal places' using errcode = '22023';
    end if;
    if p_transaction_date is null or p_transaction_date > (now() at time zone 'Asia/Kolkata')::date then
        raise exception 'Deposit transaction date cannot be in the future' using errcode = '22023';
    end if;
    if p_idempotency_key is null then
        raise exception 'Idempotency key is required' using errcode = '22023';
    end if;
    if p_transaction_type in ('deduction', 'refund') and v_reason is null then
        raise exception 'A reason is required for a deduction or refund' using errcode = '22023';
    end if;

    select * into v_tenancy
    from public.tenancies
    where id = p_tenancy_id and landlord_id = v_landlord
    for update;
    if not found then
        raise exception 'Tenancy not found' using errcode = 'P0002';
    end if;

    -- Recheck after acquiring the tenancy lock to make concurrent retries safe.
    select * into v_existing
    from public.security_deposit_transactions
    where landlord_id = v_landlord and idempotency_key = p_idempotency_key;
    if found then
        if v_existing.tenancy_id <> p_tenancy_id
            or v_existing.transaction_type <> p_transaction_type
            or v_existing.amount <> p_amount
            or v_existing.transaction_date <> p_transaction_date
            or v_existing.reason is distinct from v_reason then
            raise exception 'Idempotency key was already used for a different deposit transaction' using errcode = '23505';
        end if;
        return v_existing;
    end if;

    select coalesce(sum(
        case when transaction_type = 'received' then amount else -amount end
    ), 0) into v_balance
    from public.security_deposit_transactions
    where tenancy_id = p_tenancy_id and landlord_id = v_landlord;

    if p_transaction_type in ('deduction', 'refund') and p_amount > v_balance then
        raise exception 'Deposit transaction exceeds the available deposit balance' using errcode = '22023';
    end if;

    insert into public.security_deposit_transactions
        (landlord_id, tenancy_id, transaction_type, amount, transaction_date, reason, idempotency_key)
    values
        (v_landlord, p_tenancy_id, p_transaction_type, p_amount, p_transaction_date, v_reason, p_idempotency_key)
    returning * into v_result;
    return v_result;
end;
$$;

revoke all on function public.record_security_deposit_transaction(uuid,text,numeric,date,text,uuid) from public, anon;
grant execute on function public.record_security_deposit_transaction(uuid,text,numeric,date,text,uuid) to authenticated;
