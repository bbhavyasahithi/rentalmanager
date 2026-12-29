# Contributing

Thanks for helping improve RentalManager.

## Current project state

The repository currently contains product and design handoff material. Android application source and Supabase implementation have not yet been added. Please do not describe an APK or production backend as available until the relevant build and tests pass.

## Workflow

1. Create a branch from `main`.
2. Make a focused change.
3. Run the available validation locally.
4. Open a pull request with a clear summary and test evidence.
5. Wait for GitHub Actions checks before merging.

## Security

- Never commit `.env` files, signing keys, service-role keys, passwords, or real tenant/payment records.
- Use GitHub Actions secrets for release signing credentials once signing is configured.
- Keep Supabase Row Level Security enabled for all landlord-owned data.
