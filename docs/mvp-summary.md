# RentalManager — MVP Summary

## Overview

RentalManager is a landlord-facing Android application for managing properties, rooms, tenants, tenancies, rent, payments, deposits, utility charges, documents, maintenance, and outstanding balances.

Core workflow: **Property → Rooms → Tenant Registration → Room Assignment → Monthly Rent → Payments → Deposits → Dashboard**, with utility billing, receipts, reporting, documents, and maintenance supporting daily operations.

## Core milestones

1. **M1 — Foundation and secure access:** Android app shell, Supabase client configuration, authentication gate, connectivity handling, landlord profile schema, and RLS migration.
2. **M2 — Property setup:** property and room management with repositories, ViewModels, and Compose UI.
3. **M3 — Tenant and occupancy:** tenant records, room assignment, tenancy dates, agreed rent, overlap prevention, and tenancy history.
4. **M4 — Rent and payments:** monthly rent snapshots, proration, partial payments, payment history, audited reversals, and balance calculations.
5. **M5 — Dashboard:** expected, collected, outstanding and occupancy summaries, billing-month/property filters, and drill-down navigation.
6. **M6 — Security deposits:** append-only per-tenancy ledger for received deposits, deductions, and refunds, with reason validation, idempotency, landlord RLS, and balance protection.
7. **M7 — Property expenses:** property-level expense tracking with categories, dates, notes, add/edit/delete, landlord RLS, and per-property totals.
8. **M8 — Financial dashboard:** monthly expense totals, net rental income after expenses, and property-wise expense breakdown alongside rent collection metrics.
9. **M9 — Utility management:** property-level electricity/water meters, configurable unit rates, dated readings, automatic consumption and charge calculations, and reading history.
10. **M10 — Utility billing integration:** assign a utility reading to the matching tenancy, attach its charge to that month's rent record, and include the charge in payment balance and dashboard totals.
11. **M11 — Payment receipts:** generate PDF receipts from payment history with rent/utility totals, payment metadata, reversal status, and secure Android sharing.
12. **M12 — Monthly reporting and export:** export dashboard financial totals, property-wise expenses, and outstanding rent details to a shareable CSV file; correct dashboard outstanding calculations to include utility charges.
13. **M13 — Rent reminders and notifications:** schedule local Android notifications three days before an unpaid rent due date and one day after it becomes overdue; cancel pending reminders when a bill is fully paid; request notification permission on Android 13 and later.
14. **M14 — Private rental documents:** landlord-scoped private Supabase Storage and metadata policies, property-level and optional tenant/tenancy-linked upload/list/open/delete UI, supported document types and size limits.
15. **M15 — Maintenance requests:** landlord-scoped maintenance request records with property/room ownership checks, validation, creation, status/date/resolution updates, and deletion workflow.

## Core integrity rules

- Landlord-owned records are scoped by landlord_id and protected by RLS.
- A room cannot have overlapping tenancy periods.
- Tenancy history is preserved after move-out.
- Rent records are unique per tenancy and billing month.
- Payments and deposit transactions are append-only; corrections are represented by explicit reversal or deduction/refund transactions.
- Outstanding rent excludes reversed payments.
- Deposit balance equals received deposits minus deductions and refunds.

## Current implementation status

M1–M15 source code is present, including Android routes, repositories, ViewModels, database migrations, and tests where applicable. M14 and M15 have UI integration in the current implementation branch. M14 supports both property-only and tenant/tenancy-linked document uploads.

The latest PR #11 head commit (`317d8ad5a19d70523d969f5af34dbb3bd0db2ed3`) passed CI run #158, including repository validation, Kotlin local unit tests, debug APK build, Compose tests, and Maestro tests on an Android emulator. This confirms the CI checks on that exact commit; it does not establish complete manual device acceptance or live Supabase verification.

Database migrations and pgTAP tests still require execution against an isolated Supabase/PostgreSQL test backend. Authentication/RLS workflows, live Supabase connectivity, release-artifact inspection, and remaining runtime journeys require appropriate environment verification. No release-ready APK is claimed.

## Remaining product scope

- End-to-end verification of security deposits, property expenses, utility workflows, rent/payment workflows, and cross-landlord access controls.
- Runtime verification of PDF receipt inspection and sharing, CSV report export and sharing, reminder delivery/reboot recovery, private document operations, and maintenance requests.
- Database migration and pgTAP execution against an isolated test backend.
- Direct WhatsApp integration, Excel workbook export, and detailed transaction exports remain outside the implemented scope.

Tenant self-service and online payment gateway remain outside the initial MVP scope.