# Security Deposit Feature (M6)

## Ledger model
Security deposits are tracked per tenancy, not per tenant, so a tenant who moves rooms or returns later has a separate deposit history for each tenancy. The ledger is append-only and stores positive transaction amounts with one of three types:

- `received`: increases the available deposit balance.
- `deduction`: decreases the balance and requires a reason.
- `refund`: decreases the balance and requires a reason.

The current balance is the sum of received transactions minus deductions and refunds. Original transactions are never edited or deleted.

## Backend safeguards
- RLS scopes ledger reads to the authenticated landlord.
- Direct inserts, updates and deletes are not granted to the mobile role.
- The `record_security_deposit_transaction` RPC validates ownership, positive two-decimal amounts, non-future dates, required reasons, and available balance.
- The RPC locks the tenancy row before checking balance, serializing concurrent deductions/refunds.
- An idempotency key makes retries safe; reusing a key with changed details is rejected.

## Verification
The pgTAP suite is `supabase/tests/0007_security_deposits.test.sql`. It covers receipt, deduction, refund, balance, over-refund, required reason, future dates, cross-landlord access, direct-write denial and idempotent retries.

The migration and tests are committed as source only. They have not been run against a local or hosted Supabase database, and this feature does not yet have an Android screen.
