# Payment concurrency verification

This is a manual two-session integration check for the payment RPCs. It is
intended for a disposable local Supabase database after all migrations,
including `0006_payment_concurrency_hardening.sql`, have been applied.

Do not run this procedure against production data.

## Preconditions

Create one authenticated test landlord and one rent record owned by that
landlord. Use a rent record with a rent due of 10,000.00 and no payments or
reversals. Replace the UUID placeholders below with real test fixture IDs:

- `LANDLORD_UUID`: authenticated landlord
- `RENT_RECORD_UUID`: rent record
- `PAYMENT_A_KEY` and `PAYMENT_B_KEY`: two different UUIDs

Open two independent SQL sessions connected to the same local database. In
both sessions set the JWT subject to the test landlord before calling an RPC:

```sql
set request.jwt.claim.sub = 'LANDLORD_UUID';
```

## Check 1: two simultaneous partial payments cannot over-collect

In Session A, run:

```sql
begin;
select public.record_rent_payment(
  'RENT_RECORD_UUID', 7000.00, current_date,
  'PAYMENT_A_KEY', 'cash', 'concurrency-test-A'
);
-- Keep this transaction open. The rent row remains locked.
```

While Session A is still open, run in Session B:

```sql
select public.record_rent_payment(
  'RENT_RECORD_UUID', 7000.00, current_date,
  'PAYMENT_B_KEY', 'cash', 'concurrency-test-B'
);
```

Session B should wait for Session A's rent-row lock. Now commit Session A:

```sql
commit;
```

Session B should then fail with SQLSTATE `22023` because only 3,000.00
remains. Verify that exactly one payment was stored and that the total valid
payments do not exceed the rent due:

```sql
select count(*) as payment_count, sum(p.amount) as paid_total
from public.payments p
where p.rent_record_id = 'RENT_RECORD_UUID'
  and not exists (
    select 1 from public.payment_reversals pr where pr.payment_id = p.id
  );
```

Expected: one payment and a total of 7,000.00.

## Check 2: reversal and a new payment serialize on the same rent row

Reset the fixture in the disposable database so the rent record has a
10,000.00 due and one unreversed payment of 6,000.00.

In Session A, begin a transaction and reverse that payment:

```sql
begin;
select public.reverse_rent_payment('EXISTING_PAYMENT_UUID', 'concurrency test');
-- Keep the transaction open; the rent row remains locked.
```

While Session A is open, Session B attempts a new payment of 7,000.00 against
the same rent record. It should wait. Commit Session A. Session B should then
succeed because the reversed 6,000.00 payment no longer reduces the balance.
The resulting valid paid total should be 7,000.00, not 13,000.00.

Repeat the scenario but roll back Session A instead of committing. Session B
should then fail with SQLSTATE `22023`, because the original 6,000.00 payment
still counts and only 4,000.00 remains.

## Check 3: idempotent retry

Call `record_rent_payment` twice with the same landlord, rent record,
idempotency UUID and identical payment details. Both calls should return the
same payment ID and only one payment row should exist.

Then reuse that idempotency UUID with a different amount or different payment
metadata. The RPC should reject the request with SQLSTATE `23505`.

## What this procedure proves

These checks exercise real independent database sessions. A single-session
pgTAP test can verify validation and retry behavior, but it cannot establish
that lock waits and transaction interleavings behave as expected. Record the
database version, command output, and result before marking concurrency
verification complete.
