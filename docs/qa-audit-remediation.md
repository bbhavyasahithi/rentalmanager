# QA audit remediation log

## Baseline
- QA source: `qa/cloud-bootstrap`
- Integrated into `staging` by PR #1.
- The QA-18 foundation review targets the earlier source commit `be93c3449040b81ccaa6bf609a6d108c2a8736fc`; remediation is being applied against the later staging baseline.
- Static code changes are not runtime verification. No Android or PostgreSQL tests are claimed as passing here.

## Remediated in `work/qa-audit-fixes`

| Finding | Change | Verification status |
|---|---|---|
| F18-01 — account data may survive sign-out in Activity-scoped ViewModels | Feature ViewModels now use a session-owned ViewModelStore. The store is cleared on `NotAuthenticated` and `NetworkError`, cancelling ViewModel-scoped work before another account can enter the app. Activity SavedStateHandle factory/extras are delegated. | Source change made. Login A → sign-out → login B, delayed/offline refresh and rotation tests remain NOT RUN. |
| F18-02 — historical rent/payment attribution can be changed by reassigning a billed tenancy | Migration `0016_lock_billed_tenancy_identity.sql` rejects landlord, tenant, property or room identity changes once rent records exist. Rent terms and move-out dates remain editable for future billing; existing rent snapshots remain unchanged. | Migration and three pgTAP regression assertions added (NaN tenancy rent, NaN payment, positive-infinity payment). Database execution remains NOT RUN. |
| F18-07 — PostgreSQL numeric NaN can bypass ordinary positive-amount checks | Migration `0017_reject_nan_financial_amounts.sql` adds database checks for tenancy rent, rent snapshots and payments. The rent-payment RPC's balance comparison rejects NaN before insert. | Migration and two pgTAP regression assertions added. Database execution remains NOT RUN. |

## Still open
- F18-03: durable, typed create-request idempotency and payload verification.
- F18-04: inject a consistent Asia/Kolkata business clock/timezone.
- F18-05: complete and consistent paginated rent/payment reads.
- F18-06: dashboard aggregate numeric capacity.
- F18-07: run the new NaN/infinity pgTAP assertions against PostgreSQL; runtime verification is still pending.
- F18-08: exact-SHA CI/JUnit/pgTAP/Android evidence and release qualification.
- F18-09: independent-session concurrency tests with authenticated role claims.

## Release status
NO-GO until the runtime evidence and remaining P0/P1 findings are addressed. No live Supabase project was modified and no production migration was applied.
