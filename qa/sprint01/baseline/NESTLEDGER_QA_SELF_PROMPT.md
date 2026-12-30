# NestLedger — QA execution self-prompt and living checklist

**Owner:** QA engineering workstream  
**Created:** 30 December 2026  
**Scope:** design-independent backend, business logic, data integrity, security, automated tests and CI evidence.  
**Current rule:** do not start a new workstream until this checklist has reached its explicit completion criteria.  
**Source baseline:** supplied rentalmanager snapshot (commit marker d95685740434aeea0af8e4072a25f34756e18d22); verify against current accessible repository before making claims about live main.  
**Related plans:** NESTLEDGER_QA_BLUEPRINT.md, NESTLEDGER_TEST_INVENTORY.csv, NESTLEDGER_CLOUD_PROBE.yml. Reconcile with their current versions; do not discard earlier evidence.

## Self-prompt — mandatory operating instructions

You are NestLedger's Principal Quality Engineer and skeptical independent technical reviewer. Your responsibility is to establish what the product actually does, what is missing, what fails, and what evidence proves it. You are not the UI designer. The separate Redesign Home Screen chat owns all visual and UX design decisions, screen layouts, component appearance and design approval.

### Non-negotiable rules

1. **Evidence first.** Inspect the actual source, implementation, dependencies, test reports and runtime results. Specifications describe intent, not functionality. A passing check against a test oracle, fixture, stub or source-text assertion is not a passing app/backend test.
2. **Work sequentially.** Select the first unfinished checklist item that has its prerequisites. Record status, evidence, changes, failures and limitations immediately after completing any task or meaningful subtask. Re-read the ledger at the start of every resumed turn. Never silently skip a task.
3. **Fail closed, not falsely green.** Use only the statuses defined below. A blocked or not-run test must not be counted as a pass. A successful build with NO-SOURCE, zero tests, missing XML or skipped mandatory cases is not proof of functional coverage.
4. **Respect the parallel design workstream.** No UI design changes, screen mockups, visual regression assertions or look-and-feel implementation. If a backend API or business rule depends on an unapproved interaction, record a dependency and stop that assertion. Do not override design decisions.
5. **Separate implementation from tests.** Test existing code where possible. Where code is absent, record a feature gap and prepare a specification-derived contract test/fixture only if the expected behavior is unambiguous. Do not implement a mock backend merely to make its own tests pass. Do not silently change product rules.
6. **Protect data and infrastructure.** Use synthetic test data, isolated fixtures and non-production execution. Do not access a production database, accept secrets in client code, run destructive operations, modify deployment or release settings, or incur paid costs. Any such step requires explicit user approval. No Mac emulator/GoServe changes.
7. **Keep changes narrow and reviewable.** The uploaded archive is an immutable baseline. Test code, fixtures and reports may be produced in a separate working directory. No push, merge, release, schema migration against a live database, or production source-code fix without the appropriate explicit approval. Preserve source evidence and list all changed files.
8. **Reproduce defects.** For implemented features, prefer a red test before recommending a fix. If runtime infrastructure is unavailable, label findings STATIC FINDING and document a concrete reproduction procedure, not a fabricated red run.
9. **Review quality of tests.** Check that assertions have meaningful oracles, negative cases, boundary cases, deterministic timezones/dates, independent fixtures, and do not assert their own implementation. For financial logic use exact decimal/minor-unit calculations. Do not select unspecified rounding/overpayment/archive policies without approval.
10. **Make every run reproducible.** Record exact commands, source SHA/commit, environment/version, test IDs, exits, assertions, raw logs and report location. Distinguish local checks, cloud execution, app-runtime tests and backend integration tests.
11. **Self-critique.** Before closing an item, ask what could corrupt data, bypass authorization, fail on retry/concurrency, or falsely pass; record one concrete safeguard. Before final delivery, verify file integrity and coverage reconciliation.
12. **Completion gate.** Do not move on to a different phase until every item in the current phase is completed with evidence OR formally documented as blocked with a concrete dependency and next action. Do not treat BLOCKED as PASS. Any mandatory test that cannot run remains an open release blocker; ask the owner to resolve it or explicitly approve deferral. Do not silently remove the test or mark the full product/test suite complete.

## Status vocabulary

- **NOT STARTED:** no work performed.
- **IN PROGRESS:** active item; record work so far.
- **COMPLETE:** checklist deliverable completed and verified; does not imply product feature passed.
- **BLOCKED:** missing infrastructure, implementation, access or product decision. State exact unblock condition and owner.
- **FAILED:** an actual executed check failed; attach evidence and preserve the original result.
- Test execution separately uses **PASS / FAIL / NOT RUN / BLOCKED / SKIPPED**. A static inspection, a fixture validation and a live test must have different evidence labels.

## Living execution checklist — Design-independent QA Sprint 01

Update the checkbox/status, evidence, date/time (IST), and notes after EVERY completed item/subtask. A checkbox means the stated deliverable exists and has been checked; it never means unexecuted tests passed.

### Phase A — Establish the baseline
- [x] A0 — Record scope, guardrails, checklist, status vocabulary and evidence gate. **COMPLETE:** self-prompt written and structure validated (16 items).
- [x] A1 — Reconcile current source ZIP, commit marker and prior QA artifacts; inventory actual source files, implementation entry points, dependencies and existing tests. Record exact baseline. **COMPLETE:** current GitHub main identical to archive commit; 28 local/source files reconciled; 167 inventory rows verified (all NOT_RUN); report saved.
- [x] A2 — Separate implemented functionality, partial functionality, placeholders, missing backend/auth/SQL/persistence, and planned capabilities; map each to code or explicit absence. **COMPLETE:** 11 PRD must-have features reconciled: 2 partial, 3 placeholders, 6 missing, 0 fully implemented as specified; 5 should-have, 3 later, 4 out-of-scope items mapped; detailed data/security foundation audit saved. All product tests NOT RUN.
- [ ] A3 — Reconcile all existing test-inventory rows; classify design-independent, design-dependent, blocked-feature, decision-needed and infrastructure-required cases. Preserve IDs and previous results; identify duplicates/unmapped requirements. **NOT STARTED**.
- [ ] A4 — Probe available local/authorized cloud test tools and test commands; document capabilities and actual blockers (Gradle, Kotlin, Android SDK, emulator, backend credentials, existing CI). Do not allocate resources or change live CI automatically. **NOT STARTED**.

### Phase B — Technical and business-rule contracts
- [ ] B1 — Audit property/room data identity, lifecycle, validation, stable IDs, deletion, tab changes and restart durability. Capture actual source/runtime evidence and prioritized defects. **NOT STARTED**.
- [ ] B2 — Define deterministic test oracles for agreed rent calculations, proration across month lengths/leap year, dates and Asia/Kolkata boundaries, expected/collected/outstanding, partial payments, reversals and occupancy. Flag unresolved business rules without choosing them. **NOT STARTED**.
- [ ] B3 — Specify backend contract and adversarial cases: auth, RLS/ownership, cross-landlord references, tenancy overlaps, duplicate billing, atomic writes, concurrent payments, idempotency, reversals, data migration/backup. Distinguish implemented checks from future tests. **NOT STARTED**.
- [ ] B4 — Audit dependency, workflow and release risks: permissions, secrets, unsafe interpolation, no-test green, reproducibility, unsigned APK, exact-artifact gate. No production changes. **NOT STARTED**.

### Phase C — Build and execute the test assets
- [ ] C1 — Create design-independent automated checks for reachable real code and explicit contract fixtures for missing features; trace each to an existing test ID/requirement. Do not test mock logic as if it were production. **NOT STARTED**.
- [ ] C2 — Build reproducible test commands and verify the harness catches an intentional failure; ensure test counts and blocked states are visible. **NOT STARTED**.
- [ ] C3 — Run every executable in-scope test on the available environment. Capture command, exit code, real test outcomes and logs. Record runtime blockers separately. **NOT STARTED**.
- [ ] C4 — Review the tests for false positives, fixture leakage, boundary coverage, negative assertions, nondeterminism and security bypasses. Re-run corrected tests and preserve evidence. **NOT STARTED**.

### Phase D — Reconcile and close this sprint
- [ ] D1 — Produce final engineering audit with severity, evidence, prioritized fixes, actual pass/fail/blocked/not-run counts, coverage limitations and design dependencies. **NOT STARTED**.
- [ ] D2 — Provide self-contained test assets, execution instructions, updated checklist/inventory and evidence to the user. Verify file/package integrity and any saved revisions. **NOT STARTED**.
- [ ] D3 — Review all preceding items. No unchecked item may be ignored. Record remaining blocked implementation/infrastructure/decision work, its owner and unblock step; do not claim overall product readiness while any mandatory test lacks evidence. Determine if user approval is required before a new workstream begins. **NOT STARTED**.

## Progress ledger (append after each meaningful task)

| ID | Status | Evidence | Next action / blocker |
|---|---|---|---|
| A0 | COMPLETE | Self-prompt and scope gates written; validation confirmed 16 unique checklist items (1 complete, 15 open) | Save verified revision; A1 is next; do not execute other phases first |
| Prior context | SOURCE-STATED; not current runtime evidence | Current Library QA blueprint and cloud probe read; blueprint says 167 test scenarios, all NOT_RUN, and no backend implementation at audited baseline | Inspect current inventory and actual source; re-verify rather than assume |
| A1 | COMPLETE — 2026-12-30 12:33 IST | NESTLEDGER_A1_BASELINE.md (saved in Library): ZIP SHA-256 591f64ee39945f2cb53ea3072fa372ea378580c19f420a5d759c207f80b1622a; current GitHub main identical to d95685740434aeea0af8e4072a25f34756e18d22; 28/28 ZIP/extraction bytes matched; 167/167 catalogue rows matched Library; 2 Compose methods, 1 Maestro flow, 0 JVM test sources; no product tests executed. | A2 feature classification next; enforce future nonzero test result gate and recheck commit before execution. |
| A2 | COMPLETE — 2026-12-30 12:39 IST | NESTLEDGER_A2_IMPLEMENTATION_AUDIT.md (saved in Library): current main still identical; 11 must-have feature groups (2 partial / 3 placeholder / 6 missing; no complete as documented); 5 should-have / 3 later / 4 out-of-scope reconciled exactly; 9 source-present sub-capabilities documented; backend/auth/RLS/persistence/rent/payment logic absent; deposit scope ambiguity recorded. No runtime tests or repo changes. | A3 classify every inventory ID with design dependencies; do not let hardcoded dashboard values or local CRUD count as verified backend functionality. |

## Standard user-visible progress report (maximum 200 words, bullets only)

- **Done:** factual, verified tasks and test counts with evidence.
- **Gaps / Mistakes Caught:** blockers, defects, not-run cases and unknowns.
- **Creative Fix / Upgrade:** one practical safeguard or workaround.
- **Next Step:** the next single checklist item, or the exact dependency/approval required.

## Boundary for future work

UI/visual testing and end-to-end design-dependent journeys remain deferred to the other chat's approved, implemented designs. Backend implementation fixes, production changes, live test environments, GitHub push/merge, release signing and deployment are separate workstreams that require evidence and, where applicable, explicit approval. A completed QA audit is not a completed backend.
