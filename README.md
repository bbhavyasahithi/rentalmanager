<div align="center">

# RentalManager

### Manage properties. Track tenants. Stay on top of rent.

A landlord-focused Android rental management project.

![Android](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Language-Kotlin-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4)
![Backend](https://img.shields.io/badge/Backend-Supabase-3ECF8E?logo=supabase&logoColor=white)
![Status](https://img.shields.io/badge/Status-Design%20%26%20Planning-orange)

</div>

---

## About

RentalManager is planned as a simple Android app for landlords to manage properties, rooms, tenants, tenancies, monthly rent, payments, and outstanding balances in one place.

**Current status:** Product requirements and design handoff documentation are available. The Kotlin Android application and Supabase implementation have not yet been added to this repository. No working APK is currently available.

## Product modules

| Module | Purpose |
|---|---|
| Dashboard | Occupancy and rent overview |
| Properties & Rooms | Organise properties and room records |
| Tenants | Maintain tenant information |
| Tenancies | Track move-in, move-out, and rental history |
| Rent | Review monthly rent records |
| Payments | Record payments and preserve payment history |

## Design direction

The provisional visual language is **Evergreen / Soft Sage**: calm, clean, and focused on operational clarity.

| Token | Colour |
|---|---|
| Evergreen | `#155C4E` |
| Soft background | `#F4F7F5` |
| Surface | `#FFFFFF` |

## Planned technology

- Kotlin
- Jetpack Compose
- Material 3
- Supabase Auth
- Supabase PostgreSQL and Row Level Security

## Documentation

- [Product requirements (PRD)](docs/product-requirements.md)
- [MVP summary](docs/mvp-summary.md)
- [Design system](docs/design-system.md)
- [Known gaps and limitations](docs/known-gaps-and-limitations.md)
- [Repository status](docs/repository-status.md)
- [Source manifest](docs/source-manifest.md)
- [Contribution guidelines](CONTRIBUTING.md)

## CI/CD

GitHub Actions workflows are included:

- [CI workflow](.github/workflows/ci.yml) — repository checks on pushes and pull requests; Android debug build activates when the Gradle project is present.
- [Android release workflow](.github/workflows/android-release.yml) — manual/tag-based release build and GitHub Release publishing, once Android source is added.

See the [Actions tab](../../actions) for workflow runs.

## Security

- Never commit `.env` files, signing keys, passwords, or real tenant/payment records.
- Never embed a Supabase service-role key in the Android application.
- Use a publishable/anon key with correctly configured Row Level Security.
- Keep local configuration and signing materials out of version control.

## Roadmap

- [x] Initial product requirements and MVP scope documented
- [x] Provisional design direction and component references prepared
- [x] CI and Android release workflow definitions added
- [ ] Complete design asset and handoff upload
- [ ] Android Kotlin/Gradle implementation
- [ ] Supabase schema, migrations, and RLS policies
- [ ] End-to-end testing with separate landlord accounts
- [ ] Build and test APK on device
- [ ] Prepare Play Store release

---

<div align="center">

**RentalManager** · A practical digital rental register for landlords.

</div>
