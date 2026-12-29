# Decisions and Open Questions

## Current product decisions
- Android landlord-facing MVP.
- Kotlin, Jetpack Compose, Material 3, Supabase Auth and PostgreSQL.
- Main navigation: Dashboard, Properties, Tenants, Rent.
- Rooms are managed within property details; payments within rent details.
- INR currency with two decimal places; Asia/Kolkata default timezone.
- Room availability is derived from active tenancy, not manually toggled.
- Calendar-month billing with proration for partial first/final months.
- Rent changes apply from the next calendar month; existing generated records remain unchanged.
- Payment correction uses an immutable reversal with a reason.
- No late fees or manual overdue status.

## Billing rules
- Full calendar month rent equals agreed monthly rent.
- Proration = monthly rent / actual days in month × eligible inclusive tenancy days, rounded to two decimals.
- Full-month due date is the 5th.
- Partial first month due date is move-in date if after the 5th, otherwise the 5th.
- Partial final month due date is move-out date if after the 5th, otherwise the 5th.
- When start and end occur in the same month, apply the later applicable boundary candidate and 5th rule.
- Payment date is today or earlier by landlord-local date; payment entry timestamp is stored separately.

## Dashboard definitions
- Expected: rent records generated for the selected billing month.
- Collected: valid, non-reversed payments against those rent records.
- Outstanding: expected less valid payments.
- Occupancy: active current tenancies, excluding future scheduled tenancies.
- Filters: billing month and optional property.

## Open questions
1. Can one tenant hold overlapping active tenancies in different rooms?
2. What should happen to a tenancy if a room or property is archived?
3. Should deposits be part of MVP or a later milestone?
4. What is the final rule for payment reversals and actor attribution at database level?
5. What should happen if a landlord changes timezone after payments exist?
6. Should tenant phone numbers be unique per landlord?

## Implementation status
These are specification decisions, not evidence of deployed SQL, tested RPCs, or completed Android screens.
