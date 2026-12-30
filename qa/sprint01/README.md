# NestLedger QA Sprint 01
Start with NESTLEDGER_SPRINT01_FINAL_REPORT.md. This package is a completed QA audit and test preparation deliverable, not production software.
- NESTLEDGER_QA_SELF_PROMPT_FINAL.md: updated 16-item living checklist. Original prior checklist/documents in baseline/.
- inventory-reconciled.csv: all 167 cases with original evidence/status, new scope, blocker tags, owners and current evidence.
- contracts/: property lifecycle, money, dashboard, adversarial backend, decisions and release contracts; supplemental coverage gap list.
- tests/: read-only archive checks, specification fixture tests, report gate, deliberate negative checks, uncompiled Android regression draft.
- evidence/: command logs, environment, read-only GitHub compare/jobs/artifacts/selected raw log excerpts, prior and final check results.
- baseline/: immutable supplied source archive and previously created planning docs.
- SHA256SUMS: file integrity checks for package contents.

## Reproduce without any network or credentials
From unpacked root, Python 3.12+ with standard library/tzdata and Bash:
```sh
sha256sum -c SHA256SUMS        # validate before regenerating logs
bash tests/run_local.sh
bash tests/mutation_check.sh
```
The scripts overwrite local evidence/inventory outputs on rerun (timestamps/temp paths may differ); manifest reflects the delivered bytes before rerun. Original ZIP and source unchanged. Red tests are expected to exit 1 internally; overall script success proves that the validator caught each red, not that an app passed.

## Future authorized Android run
Extract baseline/rentalmanager-main.zip to a separate clean test directory and verify commit/version, or use an authorized exact-commit clone. JDK 17, Gradle 8.13, Android SDK platform 36/build tools 36 and a supported accelerated API 35 emulator or isolated device. Before allocating resources, verify acceleration/device availability; this baseline's GitHub runner failed to boot.
```sh
gradle --no-daemon :app:testDebugUnitTest
gradle --no-daemon :app:assembleDebug :app:assembleDebugAndroidTest
gradle --no-daemon :app:connectedDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
maestro test .maestro
```
Baseline JUnit has no test source; an exit 0 is not a pass. Add reviewed business test sources first. After approval copy tests/android/NestLedgerIntegrityRegressionTest.kt into Android test tree on separate test branch; compile and run. Requires actual selectors reviewed after design changes. Collect per-test XML, runner log, commit and APK digest. Example parser usage: `python3 tests/report_gate.py --required reviewed-test-ids.txt path/to/report.xml` (manifest one classname#method per line; owner reviews required cases, CI supplies fresh exact-artifact reports). Do not use synthetic fixture XML in release. The Python tooling cannot prove signed provenance. Existing cloud probe remains a draft, not installed. Backend tests await implemented isolated API/schema; see contracts/backend.md.

## Delivery status
All checklist deliverables addressed, with the product blocked. No repository changes or new remote job. 0 product PASS, 2 operational gates FAIL, 150 BLOCKED, 15 NOT RUN. Full QA engineering audit release verdict NO-GO.
