# RentalManager

**Manage properties. Track tenants. Stay on top of rent.**

A landlord-focused Android rental management app built with Kotlin and Jetpack Compose.

![Android](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Language-Kotlin-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4)
![Supabase](https://img.shields.io/badge/Backend-Supabase-3ECF8E?logo=supabase&logoColor=white)

## Project status

The first Android application scaffold is now in the repository: Kotlin, Jetpack Compose, Material 3, app theme, launcher activity, and initial navigation/dashboard placeholders.

**Build status:** The source has been committed, but the first CI build has not yet been verified. No APK should be treated as tested until the GitHub Actions build succeeds. The current release workflow produces an **unsigned** APK; signing and device testing are separate steps.

## What the app is for

RentalManager helps landlords organise:
- Properties and rooms
- Tenant records and tenancies
- Monthly rent records
- Payments and outstanding balances
- A dashboard for occupancy and rent overview

## Technology

- Kotlin 2.3.0
- Android Gradle Plugin 8.13.0
- Jetpack Compose + Material 3
- Supabase Auth and PostgreSQL (planned; not connected yet)

## Design direction

Evergreen / Soft Sage, with a calm, clean interface and clear operational information.

| Token | Colour |
|---|---|
| Evergreen | `#155C4E` |
| Soft background | `#F4F7F5` |
| Surface | `#FFFFFF` |

## Repository guide

- [Product requirements](docs/product-requirements.md)
- [MVP summary](docs/mvp-summary.md)
- [Product model](docs/product-model.md)
- [Design system](docs/design-system.md)
- [User flows](docs/flows.md)
- [Known gaps](docs/known-gaps-and-limitations.md)
- [Repository status](docs/repository-status.md)

## Build

GitHub Actions installs Gradle 8.13, JDK 17, and Android SDK 36, then runs:

```bash
gradle :app:assembleDebug
```

For local development, open this repository in a compatible Android Studio version. A Gradle Wrapper has not yet been added, so local command-line builds currently require a compatible Gradle installation.

## Security

- Never commit real tenant, property, or payment data.
- Never put a Supabase service-role key in the Android app.
- Supabase configuration and signing credentials must remain outside version control.
- Supabase integration and Row Level Security are not implemented yet.

## Roadmap

- [x] Product requirements and MVP documentation
- [x] Initial Kotlin/Compose project scaffold
- [x] Evergreen / Soft Sage Material 3 theme
- [x] CI and release workflow configured for Android builds
- [ ] Verify first CI build
- [ ] Add real navigation destinations and feature screens
- [ ] Implement Supabase schema, Auth, and RLS
- [ ] Implement property, room, tenant, tenancy, rent, and payment flows
- [ ] Test APK on a physical Android device
- [ ] Complete Play Store preparation and release

---

*Built as a practical digital rental register for landlords.*
