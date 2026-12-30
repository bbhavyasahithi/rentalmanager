# NestLedger — APK-only quality engineering blueprint
**Baseline:** GitHub main `d95685740434aeea0af8e4072a25f34756e18d22` · 30 December 2026  
**Decision:** direct Android APK distribution only. No Google Play publishing, no app bundle, no production billing activation. This plan supersedes the Play/AAB recommendations in the earlier RELEASE_AUDIT and README_PROPOSAL.

## 1. Verified baseline, not marketing status
The supplied source archive's 28 tracked files match the live GitHub commit's Git blob IDs (28/28). No repository modifications have been performed during this audit. No new build or device test has been executed.

| Item | Evidence | Consequence |
|---|---|---|
| Android app | Kotlin/Jetpack Compose/Material 3; compile and target SDK 36; min SDK 26; JDK 17; AGP/Gradle 8.13 generation | Native testing, no browser substitute |
| UI implementation | MainActivity.kt contains local property and room CRUD and four bottom navigation destinations; dashboard uses example/hardcoded values, tenants and rent are placeholders | Not yet the documented rental management product |
| Persistence | Property list is Compose remember state inside PropertiesScreen; no durable repository/database or stable entity identity implementation | Navigation and restart can discard records |
| Backend | Supabase is planned in docs, not implemented; manifest has no INTERNET permission | Auth, SQL/RLS, tenant isolation and online sync cannot be tested as implemented features |
| Unit tests | JUnit dependency but no app/src/test test source; CI reports NO-SOURCE | Green Gradle task is not successful testing |
| Instrumentation | Two test methods; some text selectors ambiguous and list index positional | Must stabilize and run on real Android runtime |
| Maestro | One current property-room smoke flow | Not full journey coverage |
| CI | Latest inspected CI #46, run 52565540947, job 162643690946 failed during emulator startup; no test report | Build work exists; emulator hardware capability is blocker, no assertion results |
| Release | Existing release workflow produces unsigned APK, publishes via tag/manual without verified test gate; version input interpolation needs safe validation | No release until addressed |
| Reproducibility | No Gradle wrapper committed; floating tool installers and runner alias | Pin toolchain and verify dependency integrity |
| GitHub controls | main is unprotected on inspected baseline; no GitHub Releases listed | Review and required checks need repository owner/admin approval where supported |

The CI log explicitly reported hardware acceleration unavailable, then attempted `-accel off`. Emulator rejected software emulation and timed out. Unit and UI tests did not establish release readiness. See [failed run](https://github.com/bbhavyasahithi/rentalmanager/actions/runs/52565540947/job/162643690946).

## 2. Test inventory
Companion file: **NESTLEDGER_TEST_INVENTORY.csv**. It is a traceable test catalogue, not a record of execution. Each row specifies identity, area, scenario, priority, preferred layer, readiness, preconditions, actions, expected oracle, source reference and execution/evidence columns.

| Readiness | Count | Definition |
|---|---:|---|
| READY | 53 | Can be designed/executed against current implemented surfaces; ready does NOT imply automated or passed. Exploratory UX cases may require observational criteria refinement. |
| KNOWN_GAP | 4 | Static source indicates functional defect; confirm red on Android before fix. |
| BLOCKED_FEATURE | 86 | Requires feature/backend implementation. |
| DECISION_REQUIRED | 10 | Product behavior must be agreed before deterministic assertions. |
| INFRA_REQUIRED | 14 | Depends on actual device, release signing, upgrade artifacts, environment or release controls. |
| Total | 167 | All NOT_RUN. 132 P0, 35 P1. |

Areas: launch/navigation 6; property CRUD 10; validation 12; room CRUD 14; data integrity/lifecycle 5; quality/accessibility 11; scope/decisions 10; auth 10; tenancy 15; billing 19; payments 15; dashboard 8; security 13; network/offline 6; release 13.

A scenario may yield multiple automated tests, so scenario count is not a coverage percentage. No invented pass rates. Reports must separate observed runtime failures, static findings, blocked tests, and not-run tests. Never mark blocked scope as passing.

## 3. Strategy: three complementary layers
- **JUnit (fast, no emulator):** pure Kotlin money/date calculations, validation, room availability, rent/status transitions, repository behavior. Inject clock and timezone, use fixed fixtures, integer minor units or BigDecimal with explicitly agreed rounding.
- **Compose instrumentation (Android):** assert semantics and screen/state interactions, lifecycle, navigation, persistence, error recovery, permission and accessibility behavior. Use stable semantic tags, scoped selectors, idempotent fixture creation, no positional selection of duplicate text. Run current tests first to establish baseline and record failures without claiming they were regressions.
- **Maestro (black-box):** full user journeys over an actually installed APK. Use synthetic accounts and self-contained test fixture data. Separate property/room flow, auth, occupancy, rental billing, payment, correction, filters, offline behavior when implemented.
- **Backend integration/security (when implemented):** isolated test Supabase project or ephemeral local stack in CI, schema migrations, RLS denial and tenant isolation, cross-entity constraints, idempotency and concurrency, no real tenant records. No production service-role key in client APK.
- **Device and exploratory QA:** screenshots, logcat, crash/ANR monitoring, permissions, rotations, small displays, font scaling, keyboard, interruptions, actual physical handset and clean-install/upgrade test. Device crawler/agent complements, never replaces deterministic assertions.
- **APK release qualification:** test exact signed candidate bytes, same applicationId/cert and increasing versionCode for upgrade, data preservation, verify signature and SHA-256, inspect manifest/permissions, dependency/secrets scan, private evidence.

## 4. Cloud-first bootstrap (no Mac or GoServe changes)
The local NestLedger emulator and mobile MCP were stopped; local Mac had ~10.4 GB swap in use on 8 GB RAM. Keep them stopped for now. Existing GoServe AVD must not be altered.

### First PR: cloud infrastructure proof
Candidate file `NESTLEDGER_CLOUD_PROBE.yml` intended repository path `.github/workflows/qa-cloud-probe.yml`. Branch `qa/cloud-bootstrap` from audited main. No signing credentials, production data, releases, or deployment. Workflow runs isolated, read-only token, fixed ubuntu-24.04, JDK 17, Gradle 8.13, and API 34 x86_64 Google APIs. Uses KVM preflight plus official runner permission procedure; if absent or inaccessible, fail early. It builds a debug APK, installs and launches it, checks boot/API/launch process, saves available screenshots/logs/activity state/hash. It does not prove UI correctness or test suite pass. Candidate YAML and shell syntax validated locally only; live runner/action behavior unverified. Review floating action tags and pin reviewed revisions before treating it as a production gate. 

Acceptance:
1. Runner provides /dev/kvm with access and emulator -accel-check succeeds.
2. APK builds, SHA-256 recorded, Android boot and API 34 verifiable.
3. Debug app installs, launches, process visible after 5 s; screenshots/logcat retrievable.
4. A failed step remains red. Evidence uploaded even on failure when available. No release.
5. Inspect successful cloud run and artifact, then run existing instrumented tests separately and preserve red evidence.

If Linux fails, try another verified runner with hardware acceleration (including macOS only if compatible architecture/image/runner verified), or Firebase Test Lab on approved quota. Do not increase timeout blindly, force software CPU emulation, or use the laptop. If free quotas exhausted, stop; no paid VM/device allocation without explicit approval.

### Free resource plan
- Public GitHub repository standard hosted runners currently documented as free, subject to repository/account eligibility, policy and limits; standard Linux runner specification documented as 4 vCPU, 16 GB RAM, 14 GB SSD. Confirm runner and billing settings at execution; no claim that KVM is guaranteed. Limit probe 25 minutes; cancel superseded workflows; 7-day evidence.
- Firebase Test Lab Spark: official published no-cost quota 10 virtual and 5 physical device tests per day per project, cumulative across execution interfaces, subject to access/availability. Spark Test Lab service is scheduled to end 30 September 2027 per Firebase communication; evaluate successor before depending on it. No Blaze upgrade without owner approval.
- Existing or borrowed Android phone: no cloud device fee, outside Mac emulator load; optional for final real-device acceptance. Use test data only.
- AI-guided testing in ChatGPT: inspect code, create tests, trigger workflows via authorized connector, retrieve evidence when available and diagnose failures. A remote interactive mobile MCP is a separate capability; currently not connected and cannot click the stopped emulator. Do not make a publicly unauthenticated tunnel or bring GoServe device into scope.

## 5. First functional backlog (red-first)
| Priority | Work | Required evidence |
|---|---|---|
| P0 | Gradle wrapper, test tasks split into build/lint/unit/Android/Maestro, dependency/tool pins and nonempty XML checks | Reproducible CI plus explicit failure for zero expected tests. Candidate probe first. |
| P0 | Stable selector tags and deterministic fixture isolation | Existing two instrumentation tests and one Maestro smoke executed with outcomes; no positional duplicate-text assumptions. |
| P0 | Verify property creation → tab switch → return (NL-QA-043), dashboard count (044), activity recreation (045), process stop/relaunch (046) | Failing test/evidence before fixes; green after moving state to durable storage/repository. A ViewModel alone cannot prove process-death persistence. |
| P0 | Property/room input validation, duplicate rules, safe deletion/archiving, stable IDs | Positive/negative boundary tests and restart persistence. |
| P0 | Implement approved auth, tenant/tenancy, billing, payment and dashboard slices | Unit, integration, UI and journey tests per story; do not treat documentation as working code. |
| P0 | Schema, security and migration controls | Cross-landlord denial, adversarial input, concurrency, no data leakage, idempotency, upgrade. |
| P0 | Signed release pipeline | Exact APK signature/hash, install/upgrade and final journey evidence; blocked automatic release until gate implemented. |
| P1 | Responsive layout, accessibility, exploratory coverage, README redesign | Actual screenshots from synthetic running app, honest badges, no speculative features. |

## 6. Behavioral oracles and product decisions
Existing specification: monthly INR, Asia/Kolkata; inclusive proration based on actual days in month; round to two decimals; due on fifth or later relevant move boundary; full-month amount unchanged; next-month rate changes only; immutable payment correction through reversal; occupancy derived from active tenancy; no room overlaps or duplicate tenancy-month bill. Examples: 31-day month, INR 31,000, move in on day 16 → 16 eligible days → INR 16,000; due 16th. Full 28/29/30/31-day months must equal agreed rent. Use dates, not floating-point milliseconds, for inclusive day counting. Verify leap-year February, same-month move-in/out, month/year transitions, local midnight, future payment rejection, partial/complete/reversed payment, exact reconciliation.

Resolve before assertions or implementation (product owner):
1. Same tenant allowed active multi-room tenancies?
2. Archive occupied room/property: refuse, transfer, or explicit close?
3. Deposits MVP or later?
4. Reversal actor attribution and rules for reversal of reversals?
5. Landlord timezone change effects on historical records?
6. Tenant phone duplicate policy?
7. Is floor metadata required and how represented?
8. Overpayment/advance rules?
9. Exact rounding tie policy, upper/lower currency limits?
10. Offline and multi-device scope, synchronization/conflict policy?

Do not silently choose business rules in tests.

## 7. Device matrix and release evidence
| Frequency | Device/environment | Purpose |
|---|---|---|
| Every PR | Hosted Linux JVM/build/lint | Fast feedback and release-independent checks |
| Android feature PR | Hosted API 34 emulator | Primary UI and journey regression; API 34 is user's already-prepared baseline |
| Release candidate | API 26 (min), 34, 35/36 (target behavior) as available | Compatibility and permission/API behavior |
| Release candidate | At least one actual Android handset with test data; two screen sizes where feasible | Real-world install, storage, keyboard, interruptions, font scaling and responsiveness |

Per run capture commit, APK SHA-256, applicationId, version, OS/API/device, suite revision, timestamp, environment, test count and outcomes, XML, logcat and screenshots for failures. Verify nonempty required suite XML, tests > 0, failures/errors = 0, and expected IDs; skipped or missing P0 scenarios explicitly block release. Use controlled retries for infrastructure flake only, preserve first attempt; do not retry assertion failures into green. Limit report access, redact secrets/personally identifiable data. Publish evidence reports, not production personal records.

## 8. APK-only release gates
- No AAB or Play Store.
- Release workflow must not publish automatically from arbitrary tags/manual dispatch before verified required checks; restrict release inputs and pass user inputs via environment, validate version syntax, never interpolate them into a shell program. Owner approval for releasing externally.
- Generate/obtain a dedicated signing key with user's approval outside repo. Encrypt backups and keep recovery info private. GitHub secrets/environment isolation; never log or include signing material. Certificate must remain stable across APK updates. Debug APK is not distribution APK.
- Build signed release candidate once from reviewed SHA; verify with apksigner; record certificate fingerprint and file SHA-256. Test same signed candidate bytes end-to-end (instrumentation normally debug; black-box signed APK tests required). Upgrade from preceding version when available; first release cannot claim upgrade tested without an actual predecessor; require migration/rehearsal evidence and document exception for initial version.
- Zero unresolved release-blocking issues; all in-scope P0 journeys have green evidence; approved decisions and scope, no hidden placeholder advertised as finished. Require explicit owner acceptance for any noncritical known limitations.
- Check secret/dependency risk, manifest and network security, access isolation, schema migration, crash/ANR and data loss, installation from trusted private download channel. Verify app supports intended Android versions.
- Only after approval: attach the exact tested signed APK and checksum/release notes to the intended distribution channel (e.g. private GitHub release if appropriate; public repository release assets are public). Public distribution requires separate explicit decision.

## 9. Implementation stages
1. Reconcile repository and inventory (this document).
2. Author diagnostic PR; run cloud boot probe; inspect evidence. No Mac usage.
3. Implement Gradle wrapper and test harness; execute real baseline; run deterministic red-first lifecycle tests; fix persistence.
4. Implement missing feature slices per product decisions with unit/DB/Compose/Maestro tests. Report each slice's evidence and blocked journeys.
5. Refine CI: separate jobs and nonempty test report gates; admin/owner branch protection; security checks, runner costs/quota review.
6. Signed candidate plus device matrix, exploratory agent session if capable, all end-to-end journeys. Owner release acceptance.
7. Creative README: product/architecture visual, actual screenshots taken with synthetic data, honest CI badge after default-branch runs, clear APK-only installation/signature instructions, scope/status, developer quick start and testing docs. No fake screenshot of missing features. Existing README_PROPOSAL is a starting draft and needs APK-only correction.

## 10. Official references
- GitHub hosted runner specs and labels: https://docs.github.com/en/actions/reference/runners/github-hosted-runners
- Emulator runner KVM permission/setup: https://github.com/ReactiveCircus/android-emulator-runner
- Firebase Test Lab quotas: https://firebase.google.com/docs/test-lab/usage-quotas-pricing
- Firebase Test Lab Spark sunset: https://firebase.google.com/docs/test-lab
- Existing CI evidence: https://github.com/bbhavyasahithi/rentalmanager/actions/runs/52565540947/job/162643690946
- Current source: https://github.com/bbhavyasahithi/rentalmanager/tree/d95685740434aeea0af8e4072a25f34756e18d22
