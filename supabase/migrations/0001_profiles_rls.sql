-- M1: landlord identity and the initial owner-only access boundary.
-- Apply through the Supabase SQL editor or Supabase CLI migration workflow.

create table if not exists public.profiles (
    id uuid primary key references auth.users (id) on delete cascade,
    full_name text,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

alter table public.profiles enable row level security;

revoke all on table public.profiles from anon, authenticated;
grant select, insert, update on table public.profiles to authenticated;

drop policy if exists "Landlords can read their own profile" on public.profiles;
create policy "Landlords can read their own profile"
    on public.profiles
    for select
    to authenticated
    using ((select auth.uid()) = id);

drop policy if exists "Landlords can create their own profile" on public.profiles;
create policy "Landlords can create their own profile"
    on public.profiles
    for insert
    to authenticated
    with check ((select auth.uid()) = id);

drop policy if exists "Landlords can update their own profile" on public.profiles;
create policy "Landlords can update their own profile"
    on public.profiles
    for update
    to authenticated
    using ((select auth.uid()) = id)
    with check ((select auth.uid()) = id);

create or replace function public.set_updated_at()
returns trigger
language plpgsql
as $$
begin
    new.updated_at = now();
    return new;
end;
$$;

drop trigger if exists profiles_set_updated_at on public.profiles;
create trigger profiles_set_updated_at
    before update on public.profiles
    for each row execute function public.set_updated_at();

-- Create a profile automatically for every newly registered landlord.
-- SECURITY DEFINER is limited to this trigger operation; callers cannot invoke
-- it as an RPC and the function has a fixed search_path.
create or replace function public.handle_new_landlord_profile()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
    insert into public.profiles (id, full_name)
    values (
        new.id,
        nullif(trim(new.raw_user_meta_data ->> 'full_name'), '')
    )
    on conflict (id) do nothing;
    return new;
end;
$$;

drop trigger if exists on_auth_user_created_profile on auth.users;
create trigger on_auth_user_created_profile
    after insert on auth.users
    for each row execute function public.handle_new_landlord_profile();

revoke all on function public.handle_new_landlord_profile() from public, anon, authenticated;
