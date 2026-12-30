# NestLedger — A1: Baseline reconciliation
**Evidence captured:** 2026-12-30 12:32 IST  
**Status:** COMPLETE (static inventory and source identity only; no product or test execution pass).

## 1. Immutable source identity
- Project source: `rentalmanager-main.zip`; supplied workspace copy SHA-256: `591f64ee39945f2cb53ea3072fa372ea378580c19f420a5d759c207f80b1622a`.
- Archive comment / commit marker: `d95685740434aeea0af8e4072a25f34756e18d22`. ZIP CRC verification: no bad entries.
- Fresh read of GitHub compare API (read-only): `bbhavyasahithi/rentalmanager`, base = supplied marker, head = `main`; response status **identical**, ahead 0, behind 0, total commits 0, changed files 0.
- Compare evidence: https://github.com/bbhavyasahithi/rentalmanager/compare/d95685740434aeea0af8e4072a25f34756e18d22...main
- All **28** archive files matched extracted audit source byte-for-byte, and no extra regular files were found in that extraction. Git blob IDs computed below. The prior QA blueprint documented 28/28 remote blob matches; this turn revalidated the archive/local bytes plus current remote branch equality, not a second remote per-file blob audit.
- The commit comparison is point-in-time evidence. Re-check before later testing, especially if the independent design workstream lands changes.

## 2. Actual source inventory
| Area | Source evidence |
|---|---|
| Launcher | app/src/main/AndroidManifest.xml declares exported launcher MainActivity, app backup disabled |
| App entry and state | MainActivity.kt: 62–137 (Activity, models, app shell); 140–200 (dashboard); 203–399 (property and room state/screens); 400–496 (edit, delete and add dialogs); 499 onwards (placeholder screen) |
| Production Kotlin files | MainActivity.kt, Color.kt, Theme.kt: one implementation file and two theme files |
| Dependencies | build.gradle.kts; app/build.gradle.kts; settings.gradle.kts. AGP 8.13.0, Kotlin 2.3.0, Java/JVM 17, compile/target SDK 36, min SDK 26, Compose BOM 2025.12.00, Material 3, lifecycle runtime 2.10.0 |
| Tests | JUnit 4.13.2 dependency; no app/src/test source files in archive. Android instrumentation: AndroidJUnitRunner, AndroidX junit 1.2.1, runner 1.6.2, Compose UI test JUnit 4 |
| Backend boundary | No backend directory, SQL/migrations, database library, networking dependency or INTERNET permission in the supplied source inventory. Detailed functionality classification belongs to A2. |
| Automation | .github/workflows/ci.yml (repository, unit, APK, instrumentation and Maestro tasks); .github/workflows/android-release.yml (release); .maestro/property-room-smoke.yaml |
| Build reproducibility | No Gradle wrapper file in archive; workflows install Gradle 8.13. No build or device execution attempted in A1. |

## 3. Existing executable test definitions (source inspection only)
| Definition | Evidence | Runtime status this turn |
|---|---|---|
| Compose instrumentation #1 | RentalManagerSmokeTest.kt:23 — landlordCanCreatePropertyAndAddRoom | NOT RUN |
| Compose instrumentation #2 | RentalManagerSmokeTest.kt:48 — landlordCanEditAndDeletePropertyAndRoom | NOT RUN |
| Maestro black-box flow | .maestro/property-room-smoke.yaml — create property, add room | NOT RUN |
| JVM test suite | No test source under app/src/test; declared task: testDebugUnitTest | NO SOURCE IN ZIP; NOT RUN |
| Backend integration/security tests | No backend-specific executable test definitions in the archive | NOT RUN / BLOCKED by absent implementation |

No product assertions were executed; the three executable definitions are not 167 automated scenarios. The test inventory is a catalogue, not runtime evidence.

## 4. Reconciliation with earlier QA artifacts
Current Library self-prompt read fully (whitespace-normalized comparison identical to local revision, before updating A1). Current Library inventory compared field-for-field with all 167 local CSV rows; its generated row index and local UTF-8 BOM were normalized. IDs NL-QA-001 through NL-QA-167 are contiguous and unique. Zero field differences.

| Existing artifact | Bytes | SHA-256 (retained local copy) |
|---|---:|---|
| NESTLEDGER_QA_BLUEPRINT.md | 17118 | `8cb720e7cbd86611e08aff3750ed15eb6c8382f0961627a1f346c92c44829688` |
| NESTLEDGER_TEST_INVENTORY.csv | 56139 | `5a2060201d36f98034fb7d39e437a816bb3efc5a8468fdd368628ffde0d062e1` |
| NESTLEDGER_CLOUD_PROBE.yml | 4003 | `9e3bc69012acfc34f2f7a9b61764e3a04b0ca98d71698b8c0d1a0900c3a145e1` |

Blueprint and cloud probe were read from Library in the preceding turn; no new edits are known. The inventory was reread this turn. Their content continues to be a starting plan, not proof of cloud/device execution.

| Catalogue readiness (not pass status) | Count |
|---|---:|
| READY | 53 |
| KNOWN_GAP | 4 |
| BLOCKED_FEATURE | 86 |
| DECISION_REQUIRED | 10 |
| INFRA_REQUIRED | 14 |
| Total | 167 |

Priority: 132 P0 / 35 P1. Execution: 167 NOT_RUN, 0 PASS, 0 FAIL (no test run). Readiness remains as previously authored; A3 will reclassify each row by design dependency and actual readiness.

## 5. Full file manifest (Git blob SHA-1 calculated from archive bytes)
| Path | Bytes | Git blob SHA-1 |
|---|---:|---|
| .github/workflows/android-release.yml | 2296 | `26416af6444397ed7b79e9cbfe4aaa67ad1d0770` |
| .github/workflows/ci.yml | 3301 | `e7b09c0bc1ff41019aaaa3048ea7577ace40228c` |
| .gitignore | 283 | `07c7f15b5ff691445f5ee7c2e60f17b2203a4753` |
| .maestro/property-room-smoke.yaml | 662 | `f6160193b6f90d9d87cd15236f19fd146803ca29` |
| CONTRIBUTING.md | 848 | `1bae0661070eb2e26b25cdfd2439137ac79792f7` |
| README.md | 3130 | `2b6fd641ae80d5b00edda7e172700e6a43b03a51` |
| app/build.gradle.kts | 2099 | `4891d2a120467f36062b5f88a4036f238e871241` |
| app/proguard-rules.pro | 90 | `59130d2b02fc78afddbe8f04e365a60aaebad3da` |
| app/src/androidTest/java/com/rental/app/RentalManagerSmokeTest.kt | 3971 | `632541b906f605f5040d2974f724703cb4623992` |
| app/src/main/AndroidManifest.xml | 640 | `3cc887cd6991e197f0734d5c75e8dae71ff296eb` |
| app/src/main/java/com/rental/app/MainActivity.kt | 24387 | `7c14078eca6eea0fc04629141797ed9cd5b247d2` |
| app/src/main/java/com/rental/app/ui/theme/Color.kt | 277 | `2906f066d412e520712a1b953b02d7aea81148c4` |
| app/src/main/java/com/rental/app/ui/theme/Theme.kt | 683 | `1dd48112b294056a48885868350b2510ddeb53cb` |
| app/src/main/res/values/strings.xml | 115 | `2af9a5709a1e49fecae959c7077341525359d85e` |
| app/src/main/res/values/styles.xml | 530 | `99b6f3b671677d740544d93bfb668d6857c9c82c` |
| build.gradle.kts | 216 | `e85b8522e712b2936e40ee6389c19b6f1c853917` |
| docs/automated-testing.md | 1713 | `4deec72cb67d170adf0406f2ec511ee412e539b2` |
| docs/decisions-and-open-questions.md | 2211 | `ecff8935d4a6de18c7f53f63ac19a7786237dd90` |
| docs/design-system.md | 2032 | `7f6a581f2477c9b989de95523f48ecaec996ea8e` |
| docs/flows.md | 926 | `277e1807a1f6504636899f62f6b646cf3fd0950a` |
| docs/known-gaps-and-limitations.md | 1234 | `66a510fa2fa7d1ac6d06ae2a574b391a6d14addc` |
| docs/mvp-summary.md | 2299 | `7e62ba0c994343dba3ffb13cc352d17b568e4ca9` |
| docs/product-model.md | 1801 | `cd680b1a43edf7eff4003bebca212a4869242f5a` |
| docs/product-requirements.md | 10887 | `c9e5ba8bb25d1e690b14f136255836d0773e0d20` |
| docs/repository-status.md | 814 | `5c0fdf232bfec33f459cf372b4aa5d1b02fd0461` |
| docs/source-manifest.md | 1097 | `24b7aefccf74b24f96cbab0195472985f6e4408a` |
| gradle.properties | 125 | `d83de416a609cb341b7ec9fcf74bd8ba19e1652d` |
| settings.gradle.kts | 333 | `c28534ddd614a2c1b15099fc5babb4e36615ae9d` |

## 6. Safeguard and handoff
- **STATIC FINDING:** Declaring a JUnit dependency and invoking a Gradle task does not establish that tests exist; explicitly require nonzero executed test cases before interpreting CI as a release signal.
- Record this commit and archive hash with every future result; compare remote main before execution and preserve original baseline for regression testing.
- A1 is complete. Next: A2 — feature-by-feature implementation classification. No source, backend, workflow or design changes; no build/test run, no production access, no push/merge/deployment.
