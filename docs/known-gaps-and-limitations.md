# Known Gaps and Limitations

## Verification gaps

1. The latest PR #11 head commit (`317d8ad5a19d70523d969f5af34dbb3bd0db2ed3`) passed CI run #158. The run completed repository validation, Kotlin local unit tests, debug APK build, Compose tests, and Maestro tests on an Android emulator. This is CI evidence, not complete manual device acceptance.
2. Supabase migration and pgTAP test files are present, but execution against an isolated Supabase/PostgreSQL test backend has not been confirmed for the current branch. Do not treat source test files as passing database tests.
3. Authentication/session restoration, token refresh, logout, and cross-landlord RLS isolation still require end-to-end verification against an appropriate test backend.
4. Payment concurrency hardening has a manual two-session test guide, but real concurrent database execution remains pending.
5. PDF receipt creation has instrumented PDF-generation coverage in CI. Visual PDF inspection and actual Android share-sheet delivery remain pending. CSV report export/sharing, reminder delivery/reboot recovery, private document operations, and maintenance workflows still need runtime verification on a device and isolated backend.
6. Security-deposit database ledger/RPC and tenancy-screen UI are implemented. Deposit balance is not yet shown in tenant/tenancy screens or dashboard.
7. Property-level expense tracking is implemented in source with add/edit/delete, categories, date/amount validation and property totals.
8. Dashboard integration is implemented in source: monthly expenses, net income (collected rent minus recorded expenses), and property-wise expense totals.
9. Electricity and water meter setup and dated readings are implemented in source with calculated consumption and charges. Meter-to-tenancy billing and inclusion in monthly rent/payment balances are implemented in source. Utility charge receipts and full end-to-end verification remain outstanding.
10. Payment PDF receipts and Android share-sheet delivery are implemented in source; instrumented PDF generation tests pass in CI, but visual inspection and actual sharing still need runtime verification. Direct WhatsApp integration is not implemented.
11. Monthly dashboard CSV export is implemented in source, including financial totals, property-wise expenses, and outstanding rent rows. CSV generation and sharing need runtime verification. Excel export and detailed transaction-level exports are not implemented.
12. Rent reminders are implemented as local Android alarms for three days before and one day after the due date. Reboot rescheduling and device delivery still need implementation/verification.
13. Private rental document upload/list/open/delete is implemented for PDF, JPG and PNG files up to 10 MB. The current Properties UI supports property-only and tenant/tenancy-linked uploads. Storage deletion was hardened so metadata is retained if file deletion fails. Runtime verification against an isolated backend and device remains outstanding.
14. Maintenance request creation, status updates, deletion, ViewModel state handling, and database constraints are implemented in source. Property/room loading error handling and authenticated runtime verification remain outstanding.

## Product and design gaps

15. Product requirements remain a provisional research draft and need landlord validation.
16. Design specimen board is not connected to live app data and has not passed a browser-render verification gate.
17. Final acceptance criteria and requirement traceability need continued normalization.

This repository contains a substantial Android and backend implementation, but it is not yet a verified release-ready application. Do not describe unexecuted database tests, unapplied migrations, or unbuilt release APKs as successful.