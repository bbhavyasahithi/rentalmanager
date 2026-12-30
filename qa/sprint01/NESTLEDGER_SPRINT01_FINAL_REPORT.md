# NestLedger QA Sprint 01 — final engineering audit
**Date:** 30 December 2026 (IST)  
**Verdict:** QA audit and reproducible preparation complete. **Release NO-GO. App/backend verification BLOCKED.**  
**Source:** uploaded rentalmanager-main.zip, SHA-256 591f64ee39945f2cb53ea3072fa372ea378580c19f420a5d759c207f80b1622a; ZIP commit d95685740434aeea0af8e4072a25f34756e18d22. Read-only GitHub compare confirmed main identical this turn. No repository, design, deployment, production database or CI setting changes.

## Verification results
| Scope | Observed outcome |
|---|---|
| Checklist | All 16 deliverables addressed; blocked runtime/implementation/decision dependencies explicitly recorded. |
| Canonical inventory | 167 unique IDs. 0 PASS, 2 FAIL (operational gates), 150 BLOCKED, 15 NOT RUN. No product behavior verified through actual app/backend tests. |
| Priority | 132 P0: 2 FAIL, 128 BLOCKED, 2 NOT RUN; 35 P1: 22 BLOCKED, 13 NOT RUN. |
| Original readiness | 53 READY, 4 KNOWN_GAP, 86 BLOCKED_FEATURE, 10 DECISION_REQUIRED, 14 INFRA_REQUIRED (original classifications preserved). |
| Scope split | 115 design-independent, 37 mixed, 15 design-dependent; design-dependent rows deferred, mixed business outcomes retained. |
| Local automation | 21 asset checks passed: 4 specification-fixture tests (15 rent, 11 payment/status, 3 timestamp vectors, 1 dashboard dataset with 3 filtered periods) and 17 XML-gate unit tests. Snapshot/CSV checks also passed. Three controlled red checks correctly rejected empty report, missing report and one-paise fixture mutation. These are not product test passes. |
| Local static source | Archive CRC, hash, commit, 28 files verified; manifest parses, no network permission. 0 JVM source files, 2 Compose test methods and 1 Maestro flow. Limited secret-pattern scan 28 files / 0 matching paths; no history/APK scan or security certification. |
| GitHub exact-commit CI | [Run #46](https://github.com/bbhavyasahithi/rentalmanager/actions/runs/52565540947) failed. Raw job log lines 524–527: JUnit task NO-SOURCE, build successful with zero tests; 594–597 debug assemble successful; 689 hardware acceleration unavailable; 752 software CPU emulation unsupported; 1664 boot timeout; 1695 no artifacts uploaded. No Compose or Maestro execution; no test APK or tested APK bytes. |
| Existing product tests | Two Compose methods, one Maestro flow not executed; four new Android regression methods drafted, not compiled/run. |

**Interpretation:** FAIL for NL-QA-155 (runner hardware acceleration/boot preflight acceptance not met) and NL-QA-157 (nonempty unit-suite acceptance not met) is based on actual CI logs. It is not a claim that two product assertions failed. Every product scenario remains unverified.

## Highest-priority findings and fixes
| Priority | Issue and evidence | Fix and gate |
|---|---|---|
| P0 | Properties/rooms can disappear on tab switch/recreation/restart: MainActivity.kt 128–135, 203–208. Static, no device red run. | Shared durable repository, stable IDs; red 043/045/046 then green after fix; independently verify restart and upgrade. |
| P0 | Dashboard totals and vacancy are literals (MA 156–163, 387–393). | Derive from same owned datastore and active tenancy; test 044/128–134. |
| P0 | Auth, landlord-scoped storage/RLS, tenant/tenancy/rent/payment/reversal logic absent, no migrations. | Implement reviewed schema and normal-role adversarial contracts before accepting real PII/financial records. |
| P0 | CI zero unit tests and emulator boot failure (actual failed gates). | Runner with supported hardware acceleration, fail-fast preflight, nonempty required JUnit and device report validation. |
| P0 | Release workflow publishes unsigned APK without same-commit tested signed candidate; direct Bash version interpolation. | Validate input via env/strict version allowlist, protected signer, minimal publish permissions, exact digest and explicit approval, no public production release. |
| P1 | No persistent property/room IDs, input sanitization can silently change intent, no durable deletion/history semantics. | Stable identity, server/domain validation, approved archive policy and boundary tests. |
| P1 | Mutable dependency/action sources, Maestro curl pipe bash, filename-only secret check, no wrapper/lock, incomplete API matrix. | Pin tool/action versions and checksums, verify tracked history/artifact, physical device and supported API matrix. |

## Prioritized next engineering work (not implemented)
1. **CI/QA owner:** authorize an isolated supported runner or physical debug device; add hardware preflight, capture existing smoke tests and nonempty report XML. Do not rerun unchanged failed configuration. Obtain exact APK hash and log; no cost without approval.
2. **Android engineer:** fix persistent stable identity, shared data repository and lifecycle regressions. Compile/run the draft tests and original smoke tests; add reliable semantics locators after design signoff.
3. **Product owner:** close ten decisions NL-QA-059–068, including deposit MVP conflict, archive/overpayment, rounding tie, phone uniqueness, floor model and offline/concurrency. Clarify earliest backdate and form policies.
4. **Backend engineer:** implement schema, auth, ownership constraints, RLS, atomic/idempotent money writes and restore; run contracts with synthetic two-owner fixtures. Then dashboard calculations and independent ledger reconciliation.
5. **Design owner:** complete approved screen work independently; cover 15 deferred design cases and presentation portions of mixed tests. Do not count placeholder screens as functional tests.
6. **Release owner:** after all P0 gates verified, sign exact candidate, install/upgrade on supported devices, verify wrong-signer rejection and checksum, seek explicit final approval.

## Deliverables and limitations
The package contains source baseline, original QA docs, reconciled CSV, updated living checklist, source findings, contracts, fixture JSON, test runner, gate/mutation tests, uncompiled instrumentation regression draft, and evidence from actual local checks and read-only GitHub. It does not contain production code modifications, an APK, a live backend, a passing UI/device run or an approved release. Android draft selectors/compile compatibility cannot be guaranteed until executed. The original Library files are preserved as provenance; final checklist/inventory are new consolidated versions inside the package. No choice was made on unapproved product rules or design. No cloud cost incurred or new run triggered. The existing CI build is evidence of a build step only, not a verified distributed APK.

## Completion gates
Audit work is finished within the agreed read-only scope. Product readiness remains blocked by missing implementation and infrastructure. All 167 cases are accounted for; added candidates in contracts/additional-coverage.md are separate from baseline count. Do not start a new workstream or publish until owner authorizes the implementation/CI path. No mandatory test is silently removed or marked passed.
