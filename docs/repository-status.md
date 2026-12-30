# Repository Status

## Available in source
- Kotlin Android application using Jetpack Compose and Material 3.
- Gradle Android module and CI / release workflow definitions.
- Supabase Kotlin client configuration, authentication gate, connectivity handling, and landlord profile/RLS migration.
- Property and room repositories, ViewModels, and Compose routes.
- Tenant and tenancy repositories, ViewModels, and Compose routes.
- Rent generation, payment recording, payment reversal, balance calculation, and rent UI.
- Dashboard summary RPC, repository, ViewModel, dashboard UI, filters, and drill-down navigation.
- Supabase migrations and pgTAP test files for M1–M6.
- M6 security-deposit append-only ledger migration, RPC, tests, and backend design notes.

## Not yet verified or not yet available
- No successful Android build or APK installation has been recorded in this repository status.
- Unit, instrumentation, Maestro, and pgTAP suites have not been confirmed as passing.
- Supabase migrations have not been confirmed as applied to a live project.
- Authentication, RLS isolation, rent, payment concurrency, and deposit RPCs still require execution against a real local/hosted Supabase environment.
- The M6 security-deposit backend and tenancy-screen UI are present; the end-to-end workflow still requires Android and Supabase verification.
- Security deposits are not yet included in dashboard/reporting.
- Expenses, utility charges, receipts, exports, reminders, and document storage remain unimplemented.
- Signed release APK/AAB and Play Store readiness are not established.

## Release policy
Do not publish a versioned app release until Android build and automated tests succeed, migrations and security policies are verified, and the APK has been installed and exercised on an emulator or real device. Do not commit signing credentials or Supabase service-role keys.
