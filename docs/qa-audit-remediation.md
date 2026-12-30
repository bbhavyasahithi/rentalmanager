# QA audit remediation log

## Baseline
- QA source: `qa/cloud-bootstrap`
- Integrated into `staging` by PR #1.
- The QA-18 foundation review targets the earlier source commit `be93c3449040b81ccaa6bf609a6d108c2a8736fc`; remediation is being applied against the later staging baseline.
- Static code changes are not runtime verification. No Android or PostgreSQL tests are claimed as passing here.

## Remediated in `work/qa-audit-fixes` and follow-up branches

| Finding | Change | Verification status |
|---|---|---|
| F18-01 — account data may survive sign-out in Activity-scoped ViewModels | Feature ViewModels now use a session-owned ViewModelStore. The store is cleared on `NotAuthenticated` and `NetworkError`, cancelling ViewModel-scoped work before another account can enter the app. Activity SavedStateHandle factory/extras are delegated. | Source change made. Login A → sign-out → login B, delayed/offline refresh and rotation tests remain NOT RUN. |
| F18-02 — historical rent/payment attribution can be changed by reassigning a billed tenancy | Migration `0016_lock_billed_tenancy_identity.sql` rejects landlord, tenant, property or room identity changes once rent records exist. Rent terms and move-out dates remain editable for future billing; existing rent snapshots remain unchanged. | Migration and three pgTAP regression assertions added. Database execution remains NOT RUN. |
| F18-07 — PostgreSQL numeric NaN can bypass ordinary positive-amount checks | Migration `0017_reject_nan_financial_amounts.sql` adds database checks for tenancy rent, rent snapshots and payments. | Migration and NaN/infinity regression assertions added. Database execution remains NOT RUN. |

## Follow-up remediation
- F18-03 (partially remediated): typed request keys and payload verification prevent delimiter collisions and mismatched request-ID reuse. Request IDs are still not durable across process death; persisted request journal and process-restart regression remain required.
- F18-04 (source remediation): introduced `BusinessClock` with an explicit `Asia/Kolkata` zone. Rent month defaults, future-payment-date validation, reminder alarm timestamps, and receipt-generation timestamps now use the business zone rather than the phone's configured timezone. Fixed-clock boundary tests cover the India date/month rollover and 9 AM reminder instant. Runtime execution remains NOT RUN.
- F18-05 (source remediation): rent records, payments and payment reversals are fetched in deterministic ID order using 500-row PostgREST ranges until a short page is returned, avoiding silent truncation at the server response cap. Runtime pagination tests with more than one page and concurrent-write behavior remain NOT RUN.
- F18-06 (source remediation): dashboard monetary totals and derived rent/expense balances now use `numeric(15,2)` instead of `numeric(12,2)`, allowing aggregate totals to exceed the maximum of an individual source row. Added a pgTAP regression with two 6-billion expense rows plus existing expenses (12,000,001,250 total). DTOs remain `Double`; the widened range stays within the approximate cent-resolution envelope of IEEE-754 doubles, but exact decimal serialization and runtime database execution remain outstanding.
- F18-07: run the new NaN/infinity pgTAP assertions against PostgreSQL; runtime verification is still pending.
- F18-08 (CI implementation): GitHub Actions now targets `staging` and `main` for pushes and pull requests, and runs a separate isolated Supabase job that starts the local stack, resets from every migration, executes the full pgTAP suite and uploads its log. The setup action and CLI are pinned to v3 / 3.0.1; CLI v3's local-by-default behavior avoids linking to hosted projects. Successful workflow execution and exact-SHA Android/pgTAP evidence remain required before release qualification.
- F18-09: independent-session concurrency tests with authenticated role claims.

## Release status
NO-GO until the runtime evidence and remaining P0/P1 findings are addressed. No live Supabase project was modified and no production migration was applied.
