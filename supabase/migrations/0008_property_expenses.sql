-- M7: landlord-owned property expenses.
create table if not exists public.property_expenses (
 id uuid primary key default gen_random_uuid(),
 landlord_id uuid not null references auth.users(id) on delete restrict,
 property_id uuid not null,
 category text not null check (category in ('maintenance','repairs','utilities','taxes','insurance','cleaning','other')),
 description text not null check (char_length(btrim(description)) > 0),
 amount numeric(12,3) not null check (amount > 0 and amount = round(amount,2)),
 expense_date date not null check (expense_date <= (now() at time zone 'Asia/Kolkata')::date),
 notes text,
 created_at timestamptz not null default now(),
 updated_at timestamptz not null default now(),
 constraint property_expenses_property_owner_fk foreign key (property_id,landlord_id)
  references public.properties(id,landlord_id) on update restrict on delete restrict
);
create index if not exists property_expenses_owner_property_date_idx
 on public.property_expenses(landlord_id,property_id,expense_date desc,created_at desc);
drop trigger if exists property_expenses_set_updated_at on public.property_expenses;
create trigger property_expenses_set_updated_at before update on public.property_expenses
 for each row execute function public.set_updated_at();
alter table public.property_expenses enable row level security;
revoke all on table public.property_expenses from anon,authenticated;
grant select,insert,update,delete on table public.property_expenses to authenticated;
drop policy if exists property_expenses_select_own on public.property_expenses;
create policy property_expenses_select_own on public.property_expenses for select to authenticated
 using ((select auth.uid())=landlord_id);
drop policy if exists property_expenses_insert_own on public.property_expenses;
create policy property_expenses_insert_own on public.property_expenses for insert to authenticated
 with check ((select auth.uid())=landlord_id and exists(select 1 from public.properties p where p.id=property_id and p.landlord_id=(select auth.uid())));
drop policy if exists property_expenses_update_own on public.property_expenses;
create policy property_expenses_update_own on public.property_expenses for update to authenticated
 using ((select auth.uid())=landlord_id)
 with check ((select auth.uid())=landlord_id and exists(select 1 from public.properties p where p.id=property_id and p.landlord_id=(select auth.uid())));
drop policy if exists property_expenses_delete_own on public.property_expenses;
create policy property_expenses_delete_own on public.property_expenses for delete to authenticated
 using ((select auth.uid())=landlord_id);
