# Landlord Property & Rental Management App
## Product Requirements Document (PRD)

**Version:** 0.1 — Initial Research Draft  
**Status:** Pending user review  
**Platform:** Android  
**Target user:** Individual landlord  
**Technology direction:** Kotlin, Jetpack Compose, Material 3, Supabase

---

# 1. Product Overview

## 1.1 Product Vision
Build a simple Android application that helps an individual landlord manage multiple rental properties, rooms, tenants, rent payments and property-related expenses from one place. The application is primarily for the landlord's personal use; it is not a public rental marketplace and does not initially require tenants to use an application.

## 1.2 Problem Statement
A landlord managing multiple buildings and rental rooms needs to maintain information about properties, rooms, current and previous tenants, monthly rental amounts, rent collection, pending payments, security deposits, utilities, and maintenance expenses. Manual records make it difficult to identify vacant rooms, remember outstanding payments, retrieve tenant information and understand monthly rental income. The app aims to centralise these activities.

## 1.3 Product Goals
1. Manage multiple properties.
2. Maintain structured room records.
3. Track tenant occupancy and rental history.
4. Record monthly rent payments and outstanding balances.
5. Track deposits and additional charges.
6. Monitor property expenses.
7. Provide a clear overview of rental income and pending collections.
8. Make important records easy to retrieve.

# 2. Initial User Research

## 2.1 Primary User
Individual landlord. Initial project discussion described a landlord managing approximately 2–4 properties, using an Android phone, and primarily needing a personal management tool. These are initial user-provided details, not formal interview findings.

## 2.2 Research Method and Limitations
Initial research included competitor app listing/feature-description review and discussion of landlord requirements. A detailed landlord interview and contextual observation have not yet been conducted. Requirements are provisional and should be validated.

## 2.3 Competitor References
- **RentOk — PG & Hostel Management:** property/room management, tenant registration, rent, deposits, electricity, complaints, maintenance, reports. Reference: https://play.google.com/store/apps/details?id=net.eazypg.eazypgmanager
- **MyRentMitra — Rent & PG Manager:** properties, rooms, tenants, monthly bills, partial payments, deposits, electricity, expenses, receipts. Reference: https://play.google.com/store/apps/details?id=com.myrentmitra.landlordapp
- **Rentory — Property Manager:** tenant/property records, rent dues, utilities, deposits, expenses, offline-first features, backup and reporting. Reference: https://play.google.com/store/apps/details?id=geekycats.rentory
- **RentGet — Rent Property Manager:** tenant records, rent payments, receipts, WhatsApp/SMS sharing, Excel export, backup. Reference: https://play.google.com/store/apps/details?id=com.itshiteshverma.renthouse

These are research references from the initial PRD, not claims of current feature verification.

## 2.4 Research Takeaways
Room occupancy and tenant assignment are fundamental. Rent tracking should support partial payments. Payment history should remain accessible after move-out. Backup/recovery matters for financial records. A simple landlord-focused interface is preferable to a complex PG platform.

# 3. Target Users and Roles

**Primary — Landlord:** manages properties, rooms, tenants, assignments, rent, payments, expenses, and reports.

**Secondary — Tenants:** not application users in the initial release. Communication may use existing channels such as WhatsApp or phone.

# 4. Proposed Functional Scope

## 4.1 Dashboard
Show property and room counts, occupied/vacant rooms, expected rent, collected rent, pending rent, upcoming dues, and recent payments.

## 4.2 Property Management
Add/edit multiple properties, store names and addresses, list properties, and open property-specific views.

## 4.3 Room Management
Add rooms under properties, store room names/numbers and optional floors, associate rent/deposit information, view current tenant and rental history. Occupancy should ultimately be derived from tenancy rather than maintained as a conflicting manual flag. Under-maintenance state may be considered separately.

## 4.4 Tenant Management
Create/edit tenant records, store name and contact information, assign rooms, record move-in, agreed rent and deposit, view payment history, record move-out, and preserve history.

## 4.5 Rent Management
Maintain agreed rent per tenancy, generate monthly rent records, define due dates, accept full/partial payments, calculate balances, track overdue rent and advances, and view history/receipts.

## 4.6 Security Deposits
Record deposit amount and date, track balance, record deductions and refunds, and preserve transaction history.

## 4.7 Electricity and Additional Charges
Potentially track meter readings, consumption, per-unit rate, electricity charge, water, maintenance, and custom charges. Applicability needs landlord validation.

## 4.8 Expense Management
Record property expenses with property, amount, date, description and category such as plumbing, electrical repairs, cleaning, painting, maintenance, utilities, or other.

## 4.9 Reports
Potential reports include monthly expected/collected/pending rent, property-wise income, monthly expenses, income versus expenses, occupancy, and tenant payment history.

## 4.10 Communication and Receipts
Potentially generate receipts, share through WhatsApp, and prepare rent reminders. Landlord remains in control of sending messages; automated messaging is not initial scope.

# 5. MVP Definition

| Feature | Priority |
|---|---|
| Landlord authentication | Must have |
| Multiple property management | Must have |
| Floor and room management | Must have |
| Tenant registration | Must have |
| Tenant-room assignment | Must have |
| Occupancy status | Must have |
| Monthly rent records | Must have |
| Full and partial payments | Must have |
| Pending balance calculation | Must have |
| Security deposit tracking | Must have |
| Dashboard | Must have |
| Property expenses | Should have |
| Electricity calculations | Should have |
| Payment receipts | Should have |
| WhatsApp sharing | Should have |
| Reports and exports | Should have |
| Agreement/document storage | Later |
| Maintenance request management | Later |
| Automated WhatsApp integration | Later |
| Online payment gateway | Out of scope initially |
| Tenant login/app | Out of scope |
| Public property listings | Out of scope |
| iOS app | Out of scope |

# 6. Core User Workflows

### Add a property
Landlord opens the app, selects Add Property, enters details, saves, and adds floors/rooms.

### Register a tenant
Landlord opens a vacant room, enters tenant details, agreed rent and deposit, assigns the tenant, and the room's occupancy is reflected from the tenancy.

### Record monthly rent
Landlord opens tenant/room details, records amount received, date and method, saves, and the remaining balance is recalculated with a payment-history entry.

### Tenant move-out
Landlord records move-out date, reviews outstanding amounts, records deposit deductions/refunds as applicable, ends the tenancy, and preserves history.

# 7. Technical Architecture

| Layer | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose |
| Design system | Material 3 |
| Navigation | Navigation Compose |
| State | ViewModel + StateFlow |
| Async | Kotlin Coroutines |
| Backend | Supabase |
| Database | PostgreSQL |
| Authentication | Supabase Auth |
| Storage | Supabase Storage |
| Build | Gradle |

Android architecture: UI → ViewModels → Repository layer → Supabase data access. Supabase is the source of truth. Offline caching/synchronisation can be evaluated separately.

## Security
- Authenticated landlord access.
- PostgreSQL Row Level Security.
- Never embed service-role/secret keys in the Android app.
- Protect tenant contact and financial records.
- Secure document storage and backup/recovery strategy.

# 8. High-Level Data Entities

| Entity | Purpose |
|---|---|
| Landlord | Authenticated owner |
| Property | Building/property |
| Floor | Optional floor |
| Room | Rental room |
| Tenant | Tenant details |
| Tenancy | Tenant-room assignment and rental period |
| Rent Record | Monthly obligation |
| Payment | Payment against rent |
| Deposit | Security deposit transactions |
| Utility Charge | Electricity and additional charges |
| Expense | Property expenditure |

A separate Tenancy entity preserves historical assignments when rooms are re-let.

# 9. Non-Functional Requirements

- Simple interface for a non-technical landlord.
- Minimal navigation and clear paid/pending/overdue indicators.
- Financial records must be traceable and not silently lost.
- Calculations must be consistent.
- Data persists across app restarts.
- Dashboard and lists should load efficiently.
- Authenticated access, database-level controls, secure storage and backup.
- Important records should be exportable.

# 10. Out of Scope
Public rental marketplace, tenant-facing app, iOS app, multi-landlord subscriptions, property discovery, online rent collection, staff/employee management, PG attendance, food/hostel operations, and complex accounting integrations.

# 11. Open Questions and Assumptions

| Question | Why it matters |
|---|---|
| Are properties owned or managed for others? | Ownership model |
| How many rooms per building? | Scale and navigation |
| Can rooms be shared by multiple tenants/families? | Occupancy model |
| Are rents fixed or tenant-specific? | Billing rules |
| What are rent due dates? | Due/overdue logic |
| Are electricity meters individual or shared? | Utility calculations |
| Which payment methods are used? | Payment fields |
| Are advances and deposit refunds required? | Financial workflows |
| What tools are currently used? | Existing pain points |
| Is multi-device access required? | Backup and access |
| Is offline use required? | Caching and sync |

# 12. Success Criteria
The landlord can register properties and rooms, identify occupancy, register tenants and assign rooms, record payments accurately, identify outstanding balances, view payment history, and manage deposits/expenses as they are included in the validated MVP.

# 13. Next Steps
1. Validate requirements with the landlord.
2. Finalise MVP scope.
3. Create user flows and screen requirements.
4. Design PostgreSQL schema.
5. Prepare technical architecture.
6. Create Android project structure.
7. Implement the MVP in prioritised phases.

**Document status:** Initial research and proposed requirements. Awaiting landlord-specific validation and product-owner approval.
