# A3 coverage gaps beyond the 167 canonical rows
These supplemental candidate IDs do not inflate the baseline count. No product tests ran.
| Candidate | Requirement / missing edge | Proposed verification | Owner/dependency |
|---|---|---|---|
| GAP-01 | Deposit ledger (PRD must-have but 061 unresolved) | Once approved: collect/refund/deduct with reasons, history retained, balances exact, no mixing with rent; reject invalid or duplicate transactions. | PO then backend |
| GAP-02 | Identity and duplicate display names | Create same display name in separate properties; assert stable ID and independent mutation; within-property uniqueness policy pending. | Backend/PO |
| GAP-03 | Room-count malicious/unintended pasted values | Reject or explicitly surface normalization for negative, mixed, huge, Unicode and truncation; assert no unintended write. | Android/PO |
| GAP-04 | Backup restore policy and verification | Add recovery objective, scheduled dry run, policy/permission verification after restore; record checksums. | Backend/PO |
| GAP-05 | Logout/switch and local privacy | Clear or isolate cache and never leak owner A after B auth; inspect app storage/logs with synthetic marker. | Android/backend |
| GAP-06 | Distinct payment retry and late response | Same key twice -> one write; distinct IDs with same value/date -> two valid writes when policy permits; ambiguous commit recovery. | Backend |
| GAP-07 | Cross-owner public views and function bypass | Use owner A token on every exposed view/RPC, through related rows and guessed IDs; verify grants and RLS with positive controls. | Backend |
| GAP-08 | Release version input and precise APK | Reject invalid free-text version before build; protected signer and exact SHA verified before install, test and distribution. | CI/release |
| GAP-09 | Should-haves (expenses, electricity, receipts, sharing, export) | No coverage claim; add explicit ledger, authorization, incorrect reading/expense, export/PII test cases if promoted. | PO/design |
| GAP-10 | Performance baseline | Set realistic property/room volumes and measured thresholds; distinguish slow network vs empty list. | PO/QA |
| GAP-11 | Due-date boundary around local midnight + DST/zone change | IST fixed default validated; future timezone change policy needs tests before rollout. | PO/backend |
