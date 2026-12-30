# Repository Status

## Available in source

- Kotlin Android application using Jetpack Compose and Material 3.
- Gradle Android module and CI / release workflow definitions.
- Supabase Kotlin client configuration, authentication gate, connectivity handling, and landlord profile/RLS migration.
- Property and room repositories, ViewModels, and Compose routes, including validation and CRUD UI.
- Tenant and tenancy repositories, ViewModels, Compose routes, and database safeguards for room occupancy history.
- Rent generation, payment recording, payment reversal, balance calculation, and rent UI.
- Dashboard summary RPC, repository, ViewModel, dashboard UI, filters, drill-down navigation, and monthly expense/net-income summaries.
- Supabase migrations and pgTAP test files for M1–M15.
- M6 security-deposit append-only ledger migration, RPC, tests, repository, ViewModel, and tenancy-screen UI.
- M7 property expense migration, landlord-scoped RLS, pgTAP tests, repository, ViewModel, validation, and property-detail UI for add/edit/delete and expense totals.
- M9 utility meter and reading migration, landlord RLS, calculated consumption/charges, repository, ViewModel, validator tests, and property-detail UI for electricity/water.
- M10 utility billing ledger and RPC to assign a reading to a matching tenancy, attach the charge to the month's rent snapshot, include utility charges in payment balance limits and dashboard totals, and show billed/unbilled readings in property details.
- M11 PDF payment receipts generated on demand from payment history, including rent/utility summary, payment metadata and reversal status, shared securely through Android FileProvider.
- M12 monthly CSV report export from dashboard summary with financial totals, property expense breakdown, and outstanding rent rows; secure share-sheet access.
- M13 local Android rent reminders scheduled three days before unpaid bills are due and one day after the due date; notifications use a dedicated channel and Android 13+ runtime permission.
- M14 private Supabase Storage bucket for rental documents, landlord-scoped Storage and metadata RLS, property document upload/list/open/delete UI, PDF/JPG/PNG validation and 10 MB limit.
- M15 maintenance request schema with property/room ownership constraints, landlord-scoped RLS, DTO, Supabase repository, input validation, ViewModel, and Compose workflow for creating, updating, and deleting requests.

## Verification status and remaining gaps

- On PR #11 head `12f9fb9d913fe2e894bc236b7f859d1282b0bd14`, the latest reported CI run completed Kotlin local unit tests and built the debug APK successfully.
- The Android emulator step in that run remained marked in progress with no recent update. Therefore Compose instrumentation and Maestro results are not confirmed; do not describe the complete Android CI suite as passing.
- The Maestro smoke test is being made independent of Supabase credentials. Property/room CRUD has a deterministic Compose instrumentation test using a fake repository.
- Supabase migrations and pgTAP tests have passed in a previous PR #10 CI run against its clean test database; this does not prove live-project deployment or production data isolation.
- Authentication/session restoration, token refresh, logout, cross-landlord RLS isolation, payment concurrency, and complete rent/utility workflows still need end-to-end verification in an isolated backend/device environment.
- Security deposits are not yet included in dashboard/reporting.
- PDF receipts, monthly CSV reports, reminders, and private document operations are present in source but still need device/runtime verification. Detailed transaction exports and Excel workbook export remain unimplemented. Reminder reboot recovery and document upload/download/delete need runtime verification.
- Maintenance request tracking is implemented in source; its authenticated backend workflow and device behavior still need runtime verification.
- Signed release APK/AAB and Play Store readiness are not established.

## Release policy

Do not publish a versioned app release until Android build and automated tests succeed, migrations and security policies are verified, and the APK has been installed and exercised on an emulator or real device. Do not commit signing credentials or Supabase service-role keys.
