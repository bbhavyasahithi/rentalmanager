# Contributing

Thanks for helping improve RentalManager.

## Current project state

This repository contains a Kotlin Android application built with Jetpack Compose and a Supabase-backed data layer. Features in source include property and room management, tenants and tenancies, rent and payments, dashboard reporting, utility billing, receipts, reminders, private property documents, and maintenance requests.

Source presence is not proof of a release-ready product. Check the latest pull-request CI results and the repository status document before describing a feature as verified or an APK as release-ready.

## Workflow

1. Create a focused branch from `staging` for ongoing product work. Do not push directly to `main`.
2. Make a focused change and add or update relevant tests.
3. Run the available validation locally.
4. Open a pull request against `staging` with a clear summary and test evidence.
5. Wait for all required GitHub Actions checks to complete successfully and confirm the PR is mergeable before merging.

## Security

- Never commit `.env` files, signing keys, service-role keys, passwords, or real tenant/payment records.
- Use GitHub Actions secrets for release signing credentials once signing is configured.
- Keep Supabase Row Level Security enabled for all landlord-owned data.
- CI does not receive Supabase credentials or a pre-seeded authenticated account. Tests that require backend state must use deterministic test doubles or a separately provisioned isolated test backend.
