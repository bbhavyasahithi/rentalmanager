# Repository Status

## Available in source
- Kotlin Android application using Jetpack Compose and Material 3.
- Gradle Android module and CI / release workflow definitions.
- Supabase Kotlin client configuration, authentication gate, connectivity handling, and landlord profile/RLS migration.
- Property and room repositories, ViewModels, and Compose routes.
- Tenant and tenancy repositories, ViewModels, and Compose routes.
- Rent generation, payment recording, payment reversal, balance calculation, and rent UI.
- Dashboard summary RPC, repository, ViewModel, dashboard UI, filters, drill-down navigation, and monthly expense/net-income summaries.
- Supabase migrations and pgTAP test files for M1–M12.
- M6 security-deposit append-only ledger migration, RPC, tests, repository, ViewModel, and tenancy-screen UI.
- M7 property expense migration, landlord-scoped RLS, pgTAP tests, repository, ViewModel, validation, and property-detail UI for add/edit/delete and expense totals.
- M9 utility meter and reading migration, landlord RLS, calculated consumption/charges, repository, ViewModel, validator tests, and property-detail UI for electricity/water.
- M10 utility billing ledger and RPC to assign a reading to a matching tenancy, attach the charge to the month's rent snapshot, include utility charges in payment balance limits and dashboard totals, and show billed/unbilled readings in property details.
- M11 PDF payment receipts generated on demand from payment history, including rent/utility summary, payment metadata and reversal status, shared securely through Android FileProvider.
- M12 monthly CSV report export from dashboard summary with financial totals, property expense breakdown, and outstanding rent rows; secure share-sheet access.
- M13 local Android rent reminders scheduled three days before unpaid bills are due and one day after the due date; notifications use a dedicated channel and Android 13+ runtime permission.
- M14 private Supabase Storage bucket for rental documents, landlord-scoped Storage and metadata RLS, property document upload/list/open/delete UI, PDF/JPG/PNG validation and 10 MB limit.
- M15 maintenance request schema with property/room ownership constraints, landlord-scoped RLS, request DTO, Supabase repository, and input validation with unit tests authored.

## Not yet verified or not yet available
- M15 currently provides the maintenance data model, repository and validation foundation; a Compose maintenance workflow, ViewModel, status/history UI, and maintenance expense conversion are still outstanding.
- No successful Android build or APK installation has been recorded in this repository status.
- Unit, instrumentation, Maestro, and pgTAP suites have not been confirmed as passing.
- Supabase migrations have not been confirmed as applied to a live project.
- Authentication, RLS isolation, rent, payment concurrency, and deposit RPCs still require execution against a real local/hosted Supabase environment.
- The M6 security-deposit backend and tenancy-screen UI are present; the end-to-end workflow still requires Android and Supabase verification.
- Security deposits are not yet included in dashboard/reporting.
- PDF payment receipts, monthly CSV reports, local rent reminders, and property-level private document storage are present in source. Detailed transaction exports and Excel workbook export remain unimplemented. Reminder reboot recovery and document upload/download/delete still need runtime verification. Reminder alarms need the Rent screen to refresh after reboot or app-data restore; delivery still needs device verification.
- M8 monthly financial dashboard totals and property-wise expense breakdown are present in source; execution and end-to-end verification remain pending.
- Signed release APK/AAB and Play Store readiness are not established.

## Release policy
Do not publish a versioned app release until Android build and automated tests succeed, migrations and security policies are verified, and the APK has been installed and exercised on an emulator or real device. Do not commit signing credentials or Supabase service-role keys.
