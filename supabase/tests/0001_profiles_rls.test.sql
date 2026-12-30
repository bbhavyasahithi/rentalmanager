-- Profile RLS integration tests.
-- Run with: supabase test db
-- Each test run is wrapped in a transaction and rolled back by Supabase CLI.
begin;
select plan(14);

-- Two synthetic auth identities. The migration trigger must create both profiles.
insert into auth.users (
    id, aud, role, email, encrypted_password, email_confirmed_at, created_at, updated_at
) values
(
    '11111111-1111-4111-8111-111111111111',
    'authenticated', 'authenticated', 'rls-landlord-a@example.test', '',
    now(), now(), now()
),
(
    '22222222-2222-4222-8222-222222222222',
    'authenticated', 'authenticated', 'rls-landlord-b@example.test', '',
    now(), now(), now()
);

select is(
    (select count(*)::integer from public.profiles),
    2,
    'auth user creation creates a profile for each landlord'
);

-- Landlord A sees exactly their own profile.
set local role authenticated;
set local request.jwt.claim.sub = '11111111-1111-4111-8111-111111111111';
select is(
    (select count(*)::integer from public.profiles),
    1,
    'landlord A sees exactly one profile'
);
select is(
    (select count(*)::integer from public.profiles where id = '22222222-2222-4222-8222-222222222222'),
    0,
    'landlord A cannot read landlord B profile'
);
select results_eq(
    $$$update public.profiles
      set full_name = 'Landlord A Updated'
      where id = '11111111-1111-4111-8111-111111111111'
      returning id$$$,
    ARRAY['11111111-1111-4111-8111-111111111111'::uuid],
    'landlord A can update their own profile'
);
select throws_ok(
    $$insert into public.profiles (id, full_name)
      values ('22222222-2222-4222-8222-222222222222', 'Forged owner')$$,
    '42501',
    'landlord A cannot insert a profile for landlord B'
);
select throws_ok(
    $$update public.profiles
      set created_at = now() + interval '1 day'
      where id = '11111111-1111-4111-8111-111111111111'$$,
    '42501',
    'landlord A cannot modify the system-managed created_at field'
);
select is_empty(
    $$update public.profiles
      set full_name = 'Tampered'
      where id = '22222222-2222-4222-8222-222222222222'
      returning id$$,
    'landlord A cannot update landlord B profile'
);
select throws_ok(
    $$delete from public.profiles
      where id = '22222222-2222-4222-8222-222222222222'$$,
    '42501',
    'landlord A cannot delete landlord B profile'
);

-- Landlord B can access their own row independently.
set local request.jwt.claim.sub = '22222222-2222-4222-8222-222222222222';
select is(
    (select count(*)::integer from public.profiles),
    1,
    'landlord B sees exactly their own profile'
);
select results_eq(
    $$update public.profiles
      set full_name = 'Landlord B Updated'
      where id = '22222222-2222-4222-8222-222222222222'
      returning id$$,
    ARRAY['22222222-2222-4222-8222-222222222222'::uuid],
    'landlord B can update their own profile'
);

-- Anonymous role has no table privileges or visible rows.
reset role;
set local role anon;
select is(
    (select count(*)::integer from public.profiles),
    0,
    'anonymous users cannot read profiles'
);
select throws_ok(
    $$insert into public.profiles (id, full_name)
      values ('33333333-3333-4333-8333-333333333333', 'Anonymous')$$,
    '42501',
    'anonymous users cannot insert profiles'
);
select throws_ok(
    $$update public.profiles set full_name = 'Anonymous tampering'$$,
    '42501',
    'anonymous users cannot update profiles'
);
select throws_ok(
    $$delete from public.profiles$$,
    '42501',
    'anonymous users cannot delete profiles'
);

select * from finish();
rollback;
