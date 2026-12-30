-- M18: widen dashboard monetary aggregates to avoid numeric(15,2) overflow.
-- Source transaction amounts remain constrained by their table columns; totals can exceed one source-row limit.
-- Reapply the dashboard function with the corrected combined-charge balance expression.
-- M8: extend the secure dashboard with monthly property expense totals.
create or replace function public.get_dashboard_summary(
    p_billing_month date,
    p_property_id uuid default null
) returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_landlord uuid := auth.uid();
    v_today date := (now() at time zone 'Asia/Kolkata')::date;
    v_result jsonb;
begin
    if v_landlord is null then
        raise exception 'Authentication required' using errcode = '42501';
    end if;
    if p_billing_month is null or p_billing_month <> date_trunc('month', p_billing_month)::date then
        raise exception 'Billing month must be the first day of a month' using errcode = '22023';
    end if;
    if p_property_id is not null and not exists (
        select 1 from public.properties p
        where p.id = p_property_id and p.landlord_id = v_landlord
    ) then
        raise exception 'Property not found' using errcode = 'P0002';
    end if;

    with scoped_properties as (
        select p.id, p.name from public.properties p
        where p.landlord_id = v_landlord and (p_property_id is null or p.id = p_property_id)
    ),
    scoped_rooms as (
        select r.id, r.property_id from public.rooms r
        join scoped_properties p on p.id = r.property_id
        where r.landlord_id = v_landlord
    ),
    room_status as (
        select r.id, exists (
            select 1 from public.tenancies t
            where t.room_id = r.id and t.landlord_id = v_landlord
              and t.start_date <= v_today and (t.end_date is null or t.end_date >= v_today)
        ) as occupied from scoped_rooms r
    ),
    rent_rows as (
        select rr.id as rent_record_id, rr.tenancy_id, rr.billing_month, rr.due_date, (rr.rent_due + rr.utility_due)::numeric(15,2) as rent_due,
            t.tenant_id, t.property_id, t.room_id, tn.full_name as tenant_name,
            p.name as property_name, rm.room_number,
            coalesce(pay.paid, 0)::numeric(15,2) as paid,
            greatest((rr.rent_due + rr.utility_due) - coalesce(pay.paid, 0), 0)::numeric(15,2) as outstanding
        from public.rent_records rr
        join public.tenancies t on t.id = rr.tenancy_id and t.landlord_id = v_landlord
        join public.tenants tn on tn.id = t.tenant_id and tn.landlord_id = v_landlord
        join scoped_properties p on p.id = t.property_id
        join public.rooms rm on rm.id = t.room_id and rm.landlord_id = v_landlord
        left join lateral (
            select sum(pm.amount) as paid from public.payments pm
            where pm.rent_record_id = rr.id and pm.landlord_id = v_landlord
              and not exists (select 1 from public.payment_reversals pr
                where pr.payment_id = pm.id and pr.landlord_id = v_landlord)
        ) pay on true
        where rr.landlord_id = v_landlord and rr.billing_month = p_billing_month
    ),
    rent_totals as (
        select coalesce(sum(rent_due),0)::numeric(15,2) as expected,
            coalesce(sum(paid),0)::numeric(15,2) as collected,
            coalesce(sum(outstanding),0)::numeric(15,2) as outstanding
        from rent_rows
    ),
    expense_rows as (
        select e.property_id, p.name as property_name, e.category, e.amount
        from public.property_expenses e
        join scoped_properties p on p.id = e.property_id
        where e.landlord_id = v_landlord
          and e.expense_date >= p_billing_month
          and e.expense_date < (p_billing_month + interval '1 month')::date
    ),
    expense_totals as (
        select coalesce(sum(amount),0)::numeric(15,2) as expenses from expense_rows
    ),
    expense_by_property as (
        select coalesce(jsonb_agg(jsonb_build_object(
            'propertyId', property_id, 'propertyName', property_name,
            'total', total, 'expenseCount', expense_count
        ) order by property_name), '[]'::jsonb) as items
        from (
            select property_id, property_name, sum(amount)::numeric(15,2) as total,
                count(*)::integer as expense_count
            from expense_rows group by property_id, property_name
        ) grouped_expenses
    ),
    outstanding_list as (
        select coalesce(jsonb_agg(jsonb_build_object(
            'rentRecordId', rent_record_id, 'tenancyId', tenancy_id,
            'tenantId', tenant_id, 'tenantName', tenant_name,
            'propertyId', property_id, 'propertyName', property_name,
            'roomId', room_id, 'roomNumber', room_number,
            'billingMonth', billing_month, 'dueDate', due_date,
            'rentDue', rent_due, 'paid', paid, 'outstanding', outstanding,
            'status', case
                when paid > 0 and due_date < v_today then 'Partially paid · Overdue'
                when paid > 0 then 'Partially paid'
                when due_date < v_today then 'Overdue'
                else 'Unpaid' end
        ) order by (due_date < v_today) desc, due_date asc, tenant_name asc, rent_record_id asc), '[]'::jsonb) as items
        from rent_rows where outstanding > 0.009
    )
    select jsonb_build_object(
        'propertyCount', (select count(*) from scoped_properties),
        'roomCount', (select count(*) from scoped_rooms),
        'occupiedRooms', (select count(*) from room_status where occupied),
        'vacantRooms', (select count(*) from room_status where not occupied),
        'expected', rent_totals.expected,
        'collected', rent_totals.collected,
        'outstanding', rent_totals.outstanding,
        'totalExpenses', expense_totals.expenses,
        'netIncome', (rent_totals.collected - expense_totals.expenses)::numeric(15,2),
        'expensesByProperty', expense_by_property.items,
        'outstandingItems', outstanding_list.items
    )
    into v_result
    from rent_totals cross join expense_totals cross join expense_by_property cross join outstanding_list;
    return v_result;
end;
$$;

revoke all on function public.get_dashboard_summary(date,uuid) from public, anon;
grant execute on function public.get_dashboard_summary(date,uuid) to authenticated;
