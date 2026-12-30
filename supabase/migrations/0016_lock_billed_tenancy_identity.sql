-- F18-02: preserve the tenant/property/room identity behind generated rent history.
-- Financial snapshots are linked to a tenancy; changing that tenancy's identity
-- after billing would relabel old rent records and payments in dashboard joins.
create or replace function public.prevent_billed_tenancy_identity_change()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
    if (new.landlord_id, new.tenant_id, new.property_id, new.room_id)
        is distinct from
       (old.landlord_id, old.tenant_id, old.property_id, old.room_id)
       and exists (
           select 1
           from public.rent_records rr
           where rr.tenancy_id = old.id
             and rr.landlord_id = old.landlord_id
       ) then
        raise exception 'Cannot change tenancy identity after rent records have been generated'
            using errcode = '23514';
    end if;

    return new;
end;
$$;

drop trigger if exists tenancies_prevent_billed_identity_change on public.tenancies;
create trigger tenancies_prevent_billed_identity_change
before update of landlord_id, tenant_id, property_id, room_id
on public.tenancies
for each row
execute function public.prevent_billed_tenancy_identity_change();
