# Product Model

## Core relationship
A landlord owns properties. A property contains rooms. A tenant may have multiple tenancy records over time. Each tenancy assigns one tenant to one room for a defined period and stores the agreed monthly rent. Rent records are generated per tenancy and billing period. Payments are recorded against rent records.

## Entities
- **Profile:** authenticated landlord identity.
- **Property:** landlord-owned property with address and metadata.
- **Room:** unit inside a property; occupancy is derived from tenancy dates.
- **Tenant:** contact and identity information, owned by landlord.
- **Tenancy:** tenant-room relationship, start/end dates, agreed rent, deposit.
- **Rent record:** monthly obligation and due date.
- **Payment:** payment against a rent record.
- **Payment reversal:** immutable correction record with reason and actor.

## Ownership and integrity
Every landlord-owned business table carries landlord_id. RLS policies scope reads and writes to auth.uid(). Composite foreign keys prevent cross-landlord references. Database constraints prevent overlapping room tenancies and duplicate billing periods.

## Financial integrity
Payments are append-only in normal operation. Corrections use reversal records; original payment details remain available. Outstanding is rent due minus valid non-reversed payments. Reversed payments are excluded from collected totals but remain visible in history.

## Status derivation
- Paid: outstanding equals zero.
- Partially paid: positive balance with some payment.
- Unpaid: no payment and due date has not passed.
- Overdue: no payment and due date has passed.
- Partially paid · Overdue: partial payment with due date passed.

These are planned product rules; implementation and database tests are pending.
