# RentalManager

**Manage properties. Track tenants. Stay on top of rent.**

RentalManager is a landlord-focused Android application built with Kotlin, Jetpack Compose, Material 3, and Supabase.

## Current project status

The repository contains implementation source for milestones M1–M15, including property and room management, tenants and tenancies, rent and payments, dashboard reporting, deposits, expenses, utility billing, PDF receipts, CSV reports, reminders, private property documents, and maintenance requests.

**Verification is still in progress.** On the current PR #11 head, Kotlin local unit tests and the debug APK build have passed. The Compose instrumentation and Maestro emulator step is still running, so the complete Android CI suite is not yet confirmed as passing. Database migrations and backend security also require environment-specific verification. This is not a release-ready app yet.

See [Repository status](docs/repository-status.md) and [Known gaps and limitations](docs/known-gaps-and-limitations.md) for the evidence and remaining work.

## Core workflows

- Manage properties and rooms.
- Register tenants and assign rooms through dated tenancies.
- Generate monthly rent records and record partial payments.
- Track payment history, reversals, and outstanding balances.
- Review occupancy, collection, expenses, and net income on the dashboard.
- Manage security deposits, utility meters/readings, and utility billing.
- Generate payment receipts and monthly CSV reports.
- Schedule local rent reminders.
- Upload and manage private property documents.
- Create and track maintenance requests.

## Technology

- Kotlin and Android
- Jetpack Compose and Material 3
- Supabase Auth, PostgreSQL, and private Storage
- Gradle / Android Gradle Plugin
- JDK 17 and Android SDK 36 in CI

## Repository guide

- [MVP summary](docs/mvp-summary.md)
- [Repository status](docs/repository-status.md)
- [Known gaps and limitations](docs/known-gaps-and-limitations.md)
- [Product requirements](docs/product-requirements.md)
- [Product model](docs/product-model.md)
- [Design system](docs/design-system.md)
- [User flows](docs/flows.md)
- [Contributing](CONTRIBUTING.md)

## Build

The CI workflow installs Gradle 8.13, JDK 17, and the Android SDK, then builds the debug APK with:

```bash
gradle :app:assembleDebug
```

**Gradle Wrapper scripts and wrapper JAR/properties are not currently present.** For local command-line builds, install a compatible Gradle distribution (8.13) and JDK 17, then run the command above. Android Studio can also import the project using a compatible local Gradle installation.

The CI debug APK is an unsigned development artifact. It is not a signed release APK/AAB.

## Security

- Never commit real tenant, property, or payment data.
- Never put a Supabase service-role key in the Android app.
- Keep Supabase configuration and signing credentials outside version control.
- Keep Row Level Security enabled for landlord-owned backend data.
- Use GitHub Actions secrets for signing credentials if release signing is introduced.

## Development workflow

- Work from focused branches based on `staging`.
- Do not push directly to `main`.
- Add or update tests for functional changes.
- Open pull requests against `staging`.
- Merge only after all required CI checks pass and GitHub reports the PR as cleanly mergeable.

## Release readiness

Before publishing, complete the Android emulator/device verification, verify migrations and RLS against an isolated backend, exercise critical authenticated workflows, and produce a signed release artifact. Source code being present does not mean a feature has passed runtime verification.
