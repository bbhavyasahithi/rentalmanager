# Known Gaps and Limitations

## Verification gaps
1. Android source and Compose routes exist, but a successful Gradle build and device/emulator run have not been recorded.
2. Kotlin unit and instrumentation tests are present but have not been confirmed as passing.
3. Supabase migrations and pgTAP tests exist but have not been executed against a local or hosted database.
4. Authentication/session restoration, token refresh, logout, and cross-landlord RLS isolation require end-to-end verification.
5. Payment concurrency hardening has a manual two-session test guide, but real concurrent database execution remains pending.

## Feature gaps
6. Security-deposit database ledger/RPC and tenancy-screen UI are implemented; pgTAP and Android validator tests are authored but not yet confirmed passing.
7. Deposit balance is not yet shown in tenant/tenancy screens or dashboard.
8. Property-level expense tracking is implemented in source with add/edit/delete, categories, date/amount validation and property totals. Migration and pgTAP tests are authored but not executed.
9. M8 dashboard integration is implemented in source: monthly expenses, net income (collected rent minus recorded expenses), and property-wise expense totals. The forward migration and expanded pgTAP/DTO tests still need execution.
10. Electricity and water meter setup and dated readings are implemented in source with calculated consumption and charges. Meter-to-tenancy billing and inclusion in monthly rent/payment balances are implemented in source. Utility charge receipts and full end-to-end verification remain outstanding.
11. Payment PDF receipts and Android share-sheet delivery are implemented in source; receipt generation and sharing still need runtime verification. Direct WhatsApp integration is not implemented.
12. Monthly dashboard CSV export is implemented in source, including financial totals, property-wise expenses, and outstanding rent rows. CSV generation and sharing need runtime verification. Excel export and detailed transaction-level exports are not implemented.
13. Rent reminders are implemented as local Android alarms for three days before and one day after the due date. They synchronize when the Rent screen loads or payment balances refresh; reboot rescheduling and device delivery still need implementation/verification.
14. Private property document upload/list/open/delete is implemented in source for PDF, JPG and PNG files up to 10 MB. Metadata supports optional tenant and tenancy associations, but the current UI uploads at property level only; tenant/tenancy linking and runtime verification remain outstanding. Maintenance request tracking is not implemented.

## Product and design gaps
14. Product requirements remain a provisional research draft and need landlord validation.
15. Design specimen board is not connected to live app data and has not passed a browser-render verification gate.
16. Final acceptance criteria and requirement traceability need continued normalization.

This repository contains a substantial Android and backend implementation, but it is not yet a verified release-ready application. Do not describe unexecuted tests, unapplied migrations, or unbuilt APKs as successful.
