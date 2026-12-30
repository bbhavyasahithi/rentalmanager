# Known Gaps and Limitations

## Verification gaps
1. Android source and Compose routes exist, but a successful Gradle build and device/emulator run have not been recorded.
2. Kotlin unit and instrumentation tests are present but have not been confirmed as passing.
3. Supabase migrations and pgTAP tests exist but have not been executed against a local or hosted database.
4. Authentication/session restoration, token refresh, logout, and cross-landlord RLS isolation require end-to-end verification.
5. Payment concurrency hardening has a manual two-session test guide, but real concurrent database execution remains pending.

## Feature gaps
6. Security-deposit database ledger and RPC are implemented in migration 0007, with pgTAP coverage authored; the Android UI and end-to-end deposit workflow are not yet implemented.
7. Deposit balance is not yet shown in tenant/tenancy screens or dashboard.
8. Property expense tracking and income-versus-expense reporting are not implemented.
9. Electricity meter readings, water charges, and other utility billing are not implemented.
10. Payment/deposit receipts, PDF generation, and WhatsApp sharing are not implemented.
11. Reports and CSV/Excel export are not implemented.
12. Rent reminders and notifications are not implemented.
13. Agreement/document storage and maintenance request tracking are not implemented.

## Product and design gaps
14. Product requirements remain a provisional research draft and need landlord validation.
15. Design specimen board is not connected to live app data and has not passed a browser-render verification gate.
16. Final acceptance criteria and requirement traceability need continued normalization.

This repository contains a substantial Android and backend implementation, but it is not yet a verified release-ready application. Do not describe unexecuted tests, unapplied migrations, or unbuilt APKs as successful.
