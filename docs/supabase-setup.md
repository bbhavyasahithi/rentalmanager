# Supabase setup

RentalManager uses the stable Supabase Kotlin SDK and a public mobile-client key. The Android app must never contain a Supabase service-role key.

## 1. Create a Supabase project

Create a project in the Supabase dashboard. From the project's Connect/API settings, copy:

- Project URL
- Publishable key (or legacy anon key)

Do not use the service-role/secret key in Android, Gradle, GitHub Actions or this file.

## 2. Configure a local Android build

Create or edit the root-level `local.properties` file (it is ignored by Git):

```properties
SUPABASE_URL=https://YOUR_PROJECT_REF.supabase.co
SUPABASE_PUBLISHABLE_KEY=YOUR_PUBLISHABLE_KEY
```

The same values can be supplied as environment variables for a CI or local build:

- `SUPABASE_URL`
- `SUPABASE_PUBLISHABLE_KEY`

A build without these values remains buildable, but Supabase-dependent features must report that backend configuration is missing. Never treat an unconfigured client as connected.

## 3. Apply the initial database migration

Run `supabase/migrations/0001_profiles_rls.sql` in the Supabase SQL Editor, or apply it through the Supabase CLI migration workflow.

The migration creates a profile row keyed to `auth.users.id`, enables RLS, and grants authenticated users access only to the profile whose ID matches `auth.uid()`. Anonymous users receive no table privileges.

## 4. Verify owner isolation

Use two separate authenticated test accounts:

1. Sign in as landlord A and create/read/update the profile whose ID is A's auth user ID.
2. Sign in as landlord B and confirm B cannot select or update A's profile.
3. Make an anonymous request and confirm profile reads and writes are denied.
4. Attempt to insert a profile with a different user's ID and confirm the policy rejects it.

Do not use production landlord or tenant data for these checks.

## 5. Build

Open the project in Android Studio and sync Gradle. The project currently targets JDK 17 and Android SDK 36.

```bash
gradle --no-daemon :app:assembleDebug
```

## Current integration boundary

The client provider validates configuration and creates a single Supabase client with Auth and PostgREST modules. Live connectivity, credential flows, session restoration and database policy verification must still be exercised against a real configured Supabase project before M1 can be marked complete.


## Profile RLS verification

The migration grants only select/insert/update to authenticated users and no profile-table privileges to anonymous users. The pgTAP suite in `supabase/tests/0001_profiles_rls.test.sql` creates two synthetic Auth users and checks owner visibility, own-row updates, forged-owner insert rejection, cross-owner update isolation, and anonymous denial.

Run locally after starting Supabase and applying migrations:

```bash
supabase start
supabase db reset
supabase test db
```

The test suite is committed as repeatable coverage, but it has not yet been executed in this environment. Run it before marking SAH-15 complete. Hosted-project verification is still required for SAH-14's development-project acceptance criterion.
