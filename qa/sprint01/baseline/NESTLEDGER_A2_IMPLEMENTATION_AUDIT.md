# NestLedger — A2: Implementation and feature-gap classification

**Status:** COMPLETE (source classification only, not a runtime pass).  
**Source:** rentalmanager-main.zip, commit d95685740434aeea0af8e4072a25f34756e18d22, archive SHA-256 591f64ee39945f2cb53ea3072fa372ea378580c19f420a5d759c207f80b1622a. On this review the read-only GitHub comparison again returned identical (ahead/behind 0) against bbhavyasahithi/rentalmanager main. A1 established file-level ZIP/local equivalence.  
**Review date:** 30 December 2026.  
**Scope:** functionality, data, architecture and testability; no design or production changes.

## 1. Classification rules

- **SOURCE-PRESENT** — concrete code path in the supplied archive. Compilation, execution and correctness remain unverified.
- **PARTIAL** — some meaningful source behavior exists, but required end-to-end data/logic is missing.
- **PLACEHOLDER** — label, hardcoded output or generic screen exists; operational logic does not.
- **MISSING** — required code or data contract implementation is absent from the supplied archive.
- **DECISION REQUIRED** — behavior or scope has an unresolved product decision. May coexist with MISSING.
- **DEFERRED / OUT OF SCOPE** — explicitly later/not part of initial product; not a defect for the initial MVP.
- **Execution status:** NOT RUN on all rows. No actual Android, backend or production test was run in A2. A source-present item is not a PASS.

Paths in the matrix: **MainActivity** = app/src/main/java/com/rental/app/MainActivity.kt. **PRD** = docs/product-requirements.md. **MVP** = docs/mvp-summary.md. **Decisions** = docs/decisions-and-open-questions.md. **Model** = docs/product-model.md. **Flows** = docs/flows.md. All line ranges refer to the frozen source, not a design artifact.

## 2. PRD must-have features (all 11 rows, PRD §5 lines 91–101)

| ID | Exact PRD feature | Implementation status | Actual source evidence / gap | Testability / dependency |
|---|---|---|---|---|
| M01 | Landlord authentication | MISSING | MainActivity:62–70,93–137 enters app directly; no auth flow, identity/session model, network client or INTERNET permission. | Auth and session integration tests blocked pending implementation. |
| M02 | Multiple property management | PARTIAL | MainActivity:86–89,203–283,286–305,401–405,445–496 — create/read/edit/delete in an in-memory list, property name/address and room count; no persistent store, owner scope, stable IDs or safe archive policy. | Existing Compose/Maestro definitions exercise local CRUD; persistence and ownership assertions require real data layer. |
| M03 | Floor and room management | PARTIAL | MainActivity:82–89,309–374,377–397,408–442 — nested room list, create/edit/delete name, count; no floor entity, stable room ID, tenant history, durable storage or safe room archival. | Local room CRUD and validation can be exercised on Android. Floor/history/persistence blocked. Floor metadata needs a decision. |
| M04 | Tenant registration | MISSING | MainActivity:75–80,128–135,499–513: Tenants destination is generic placeholder; no tenant/contact entity or CRUD. | Tenant CRUD/identity/privacy tests blocked. Placeholder display only is not tenant functionality. |
| M05 | Tenant-room assignment | MISSING | MainActivity:82–89,377–397: room model has only name; no relationship, move-in/out, agreed rent or tenancy history. | Tenancy constraint, history and assignment tests blocked. |
| M06 | Occupancy status | PLACEHOLDER | MainActivity:157,389,392 — occupied count is literal 0, every room shows literal No tenant assigned and Vacant. No date derivation or active-tenancy data. | Occupancy derivation tests blocked, except red evidence for hardcoded source-state gap. |
| M07 | Monthly rent records | MISSING | MainActivity:75–80,128–135,499–513: Rent is a generic placeholder; no rent record entity, billing month/proration or due-date calculation. | Billing unit and DB tests blocked on implementation; contract fixtures possible for documented rules. |
| M08 | Full and partial payments | MISSING | No payment entity, amount/date inputs, payment methods, history, reversals, or transactional service. Rent tab is placeholder. | Money accuracy, retry/idempotency and concurrency tests blocked. |
| M09 | Pending balance calculation | PLACEHOLDER | MainActivity:162–163 renders literal ₹0 for collected and outstanding; no calculated balance from rent records and valid payments. | Calculation and reconciliation tests blocked; static evidence cannot prove runtime failure. |
| M10 | Security deposit tracking | MISSING | No deposit entity, balance, deduction/refund methods or history. PRD §4.6 and §5 mark it must-have; Decisions:34 asks if deposits belong in MVP. | DECISION REQUIRED for scope, then deposit contract/ledger tests. Do not silently drop requirement or implement unapproved rules. |
| M11 | Dashboard | PLACEHOLDER | MainActivity:140–185 contains dashboard shell; all four summary values hardcoded at 156–163. No expected rent, live counts, property/month filters, unpaid records or drill-down. | Data-driven dashboard tests blocked until read model; design-specific rendering deferred. |

**Reconciliation:** 11 must-have rows = 2 PARTIAL + 3 PLACEHOLDER + 6 MISSING; 0 fully implemented as documented; 0 runtime verified. M10 also requires a scope decision. This is a feature-group count, not a percentage of code or test coverage.

## 3. Concrete behaviors that are present in source

These sub-capabilities refine M02/M03 and foundation; they are not separate completed MVP feature groups.

| ID | Source-present behavior | Evidence | Limit |
|---|---|---|---|
| S01 | Android launcher and Compose app shell | MainActivity:62–80,93–137; AndroidManifest.xml | No authenticated precondition; actual build/run unverified. |
| S02 | Four bottom destinations and selected-tab state | MainActivity:75–80,94,114–135 | Only dashboard and property composables; Tenants/Rent placeholder. |
| S03 | Property list, details selection and empty/list state | MainActivity:203–265,286–305 | State scoped to PropertiesScreen, not durable. |
| S04 | Create property and initial numbered rooms | MainActivity:274–280,445–496 | Initial room count 1–100, text trimmed; no backend transaction. |
| S05 | Property edit/delete with confirmation | MainActivity:267–272,356–358,401–405,414–416 | Mutates/removes in-memory object; no history or referential protection. |
| S06 | Room list, count and empty state | MainActivity:309–353 | Room data only name; floor, history, occupancy missing. |
| S07 | Room create/edit/delete | MainActivity:359–373,408–442 | Direct list mutations, no ID or relationship constraints. |
| S08 | Basic required-field and initial-count validation | MainActivity:401–410,419–440,449–453,475–490 | UI confirmation enabling, not durable/domain validation. No duplicate/maximum length rules or API boundary validation. Exact validation edge cases belong to B1. |
| S09 | Local theme and resource scaffold | MainActivity:65–68; ui/theme/Color.kt; ui/theme/Theme.kt; res/values | Design is owned by the other chat; no appearance evaluation performed. |

## 4. Remaining functional scope from PRD §4 and §5

| PRD priority | Feature | Classification / evidence |
|---|---|---|
| Should have | Property expenses | MISSING: no expense entity, amount/category/date, CRUD, reports. |
| Should have | Electricity calculations | MISSING / DECISION REQUIRED: no meter data, tariffs or bill implementation; PRD §4.7 applicability needs validation. |
| Should have | Payment receipts | MISSING: no payments, receipt generation or export. |
| Should have | WhatsApp sharing | MISSING: no send/share integration; PRD §4.10 landlord-controlled sharing only. Automated WhatsApp is later. |
| Should have | Reports and exports | MISSING: no report calculation, export or data retrieval. Dashboard literal cards are not reports. |
| Later | Agreement/document storage | DEFERRED; no implementation. |
| Later | Maintenance request management | DEFERRED; no implementation. |
| Later | Automated WhatsApp integration | DEFERRED; no implementation. |
| Out of scope initially | Online payment gateway | OUT OF SCOPE; not an initial defect. |
| Out of scope | Tenant login/app | OUT OF SCOPE; landlord-only initial product. |
| Out of scope | Public property listings | OUT OF SCOPE. |
| Out of scope | iOS app | OUT OF SCOPE. |

Other postponed items in MVP: advanced analytics, tenant self-service, notifications, document storage, online gateways, multi-currency and nonessential automation. Not part of initial QA implementation claims. PRD §10 also excludes marketplace/discovery, multi-landlord subscriptions, staff/employee, PG attendance, food/hostel and complex accounting integrations; owner isolation within a landlord application is still required.

## 5. Data, backend, security and non-functional foundations

Absence claims are limited to the supplied 28-file snapshot. Inspection of the production Kotlin imports/definitions, app Gradle dependencies, Android manifest and full file listing returned no implementation of these backend components. No connection to an external production database was attempted.

| Capability | Source status | Evidence / expected contract |
|---|---|---|
| Landlord/Profile entity and authenticated owner identity | MISSING | Model:7,16–17; MVP milestone 1. No profile/owner ID model in code. |
| Property / Room domain identity and repository | PARTIAL LOCAL MODELS | MainActivity:82–89,204,277–278,369. Only mutable names/address and nested list; no stable keys or persisted entity. |
| Floor entity | MISSING / DECISION REQUIRED | PRD:64,160,93 — floor optional/required ambiguity; no field/model. |
| Tenant and Tenancy entities | MISSING | Model:10–11; MVP 18–21; no Kotlin domain types, tables, associations. |
| Rent record / Payment / Payment reversal | MISSING | Model:12–14,19–27; no types, stored records, or calculation. |
| Deposit / Utility Charge / Expense entity | MISSING | PRD:166–168; scope decisions above. |
| Durable persistence/restart recovery | MISSING | MainActivity:204 uses remember in the conditional tab, not storage; AndroidManifest:4 disables Android automatic backup, and no app-owned durable storage is implemented. PRD:178 requires restart persistence. |
| Shared app state and ViewModel/StateFlow/Repository layering | MISSING as specified | PRD:136–145; no ViewModel, StateFlow, repository, NavController or service. Compose remember state only; lifecycle runtime dependency alone does not implement architecture. |
| Supabase/Postgres connectivity and schema migrations | MISSING | README:32,69; no SQL files, Supabase SDK or networking dependency, no INTERNET permission in the supplied manifest. A deployed external instance cannot be inferred from absence in repo. |
| RLS and landlord ownership/tenant isolation | MISSING | Model:16–17; no schema, policies, auth or composite foreign keys. Must test both owner success and cross-owner denial after implementation. |
| Overlap prevention, duplicate billing and referential/atomic integrity | MISSING | Model:17; MVP:24–30. No relational constraints, transaction boundary or idempotency implementation. |
| INR decimal rounding, date/timezone and rent proration | MISSING | Decisions:8–22. No money/date logic; exact rounding ties and limits need decisions. |
| Rent change effective next month, immutable correction and overdue state | MISSING | Decisions:11–13,15–22; Model:19–27. No rate history, reversal ledger or status derivation. |
| Dashboard expected/collected/outstanding/occupancy and filters | PLACEHOLDER | Decisions:24–29 versus MainActivity:156–163. |
| Secure backup/restore and export | MISSING | PRD:152,178–181; no app backup/recovery/export beyond manifest setting that disables automatic backup. |
| Offline/cache/sync/network recovery | MISSING / DECISION REQUIRED | PRD:145,199–200. Local process state is not an offline cache. No actual network boundary. |
| Data privacy and security posture | UNVERIFIED / MISSING enforcement | README warns against service keys; no auth or backend to prove RLS. Secret/dependency/artifact review reserved for B4. |
| Performance, resilience and accessibility | UNVERIFIED | PRD:172–181 and existing QA inventory. No product-runtime test results. Visual-specific checks deferred to approved designs. |
| APK qualification and CI | SOURCE-PRESENT workflows, UNVERIFIED | CI/release YAML exists, release file named unsigned; no executed build/test/new release evidence in A2. Infrastructure probe A4, release gates B4. |

## 6. Five MVP milestones, explicit dependency sequence

1. **Foundation / secure access — PARTIAL:** Android shell source present; auth, owner scope, connectivity, migrations and RLS missing.
2. **Property setup — PARTIAL:** local property and room CRUD present; data persistence, floors and derived availability absent.
3. **Tenant / occupancy — MISSING operational functionality:** placeholder tab and literal room vacancy are not tenancy logic.
4. **Rent / payments — MISSING operational functionality:** no billing, payments, correction ledger or balance calculations; literal dashboard values.
5. **Dashboard — PLACEHOLDER:** no read model/filters/drill-down. Should consume verified data, not invent totals.

This sequence is an engineering dependency recommendation, not a production implementation authorization or an instruction to the separate design chat.

## 7. Priority findings and safeguards (static, no runtime pass/fail)

- **P0 / loss of property data:** state is created inside PropertiesScreen (MainActivity:204) and only composed for selectedTab 1 (128–135). This indicates tab change/recreation/process loss risk; Android reproduction is still NOT RUN. B1 will investigate and specify red tests. Do not use a ViewModel alone as proof of durable storage.
- **P0 / false financial display:** hardcoded property/occupancy/collected/outstanding values (MainActivity:156–163) and literal Vacant (389–392). They can misrepresent actual data. Require repository-backed money/count fixtures with explicit loading/error/empty states before functional acceptance; the redesign chat controls the presentation.
- **P0 / ownership and financial integrity missing:** no schema/auth/RLS or transactional payment boundary. Backend contract tests must remain blocked until isolated implementation exists.
- **P0 / scope ambiguity:** deposits are PRD must-have while Decisions:34 asks whether to defer. Floor metadata, archive behavior, simultaneous tenancy, reversal actor, timezone changes and duplicate phones remain unresolved; additional money limits, rounding tie and overpayments also need decisions as noted in the existing blueprint.
- **P1 / stale documentation:** docs/repository-status.md:11–12 and known-gaps-and-limitations.md:14–16 claim no Android implementation, but Kotlin source and app module exist. docs/automated-testing.md:29 suggests a missing Gradle wrapper. README:82 mentions Play Store, superseded by user's APK-only policy in QA blueprint. Retain original docs as evidence; do not rewrite them during A2.

## 8. Evidence and exit gate

- PRD §5 table reconciled exactly: 11 must-have, 5 should-have, 3 later, 4 out-of-scope rows. Remaining capability rows are sub-capabilities/architecture, not additional independent MVP totals.
- Existing source tests: two Compose methods and one Maestro flow (A1); they cover local property/room smoke behavior, not backend/persistence. All tests remain NOT RUN.
- Reproducible static evidence: ZIP hash above; full MainActivity and planning docs inspected with numbered lines; checked actual production file listing, Gradle dependencies and manifest; no SQL/Gradle wrapper paths; searched actual source/dependency/manifest for backend/persistence/auth indicators; read-only compare against main identical.
- **No production source, repo, database, workflow or design changes.** No new test execution and no missing feature qualified as passing. 
- A2 complete for the frozen source. Next: **A3 — reconcile all 167 existing inventory rows** against these statuses, distinguish design-independent contracts from design-dependent execution, preserve IDs and previous test status, identify gaps and duplicates.
