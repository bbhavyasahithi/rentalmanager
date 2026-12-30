# RentalManager — MVP Summary

## Overview
RentalManager is a landlord-facing Android application for managing properties, rooms, tenants, tenancies, rent, payments, deposits, and outstanding balances.

Core workflow: **Property → Rooms → Tenant Registration → Room Assignment → Monthly Rent → Payments → Deposits → Dashboard**.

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

## Core integrity rules
- Landlord-owned records are scoped by landlord_id and protected by RLS.
- A room cannot have overlapping tenancy periods.
- Tenancy history is preserved after move-out.
- Rent records are unique per tenancy and billing month.
- Payments and deposit transactions are append-only; corrections are represented by explicit reversal or deduction/refund transactions.
- Outstanding rent excludes reversed payments.
- Deposit balance equals received deposits minus deductions and refunds.

## Current implementation status
M1–M5 source code is present, including Android routes, repositories, ViewModels, database migrations, and tests. M6 has its database migration, secure RPC, pgTAP test file, repository, ViewModel, tenancy-screen UI, and input-validation tests. M7 has its property-expense migration, RLS policies, pgTAP test file, Android repository, ViewModel, validation tests, and property-detail UI.

Source presence is not test evidence. Android builds, automated test suites, database migrations, RLS isolation, and real backend workflows still require execution and verification. No release-ready APK is claimed.

## Remaining product scope
- End-to-end verification of M6 security deposits and M7 property expenses.
- End-to-end verification of the M8 monthly income-versus-expense dashboard and M9–M10 utility workflows.
- End-to-end verification of utility billing and payment balance integration.
- Runtime verification of PDF receipt creation, CSV report export and sharing; direct WhatsApp integration, Excel workbook export, detailed transaction exports, reminder delivery/reboot recovery, and document storage.
- Agreement/document storage and maintenance tracking.

Tenant self-service and online payment gateway remain outside the initial MVP scope.
