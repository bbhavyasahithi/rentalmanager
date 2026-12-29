# RentalManager

**Manage properties. Track tenants. Stay on top of rent.**

RentalManager is an Android app concept for landlords to manage properties, rooms, tenants, tenancies, rent records, and payments from one place.

> **Project status:** Product requirements and design documentation are prepared. Android implementation and backend integration are still in progress.

## Product modules

- **Dashboard** — occupancy and rent overview.
- **Properties & Rooms** — organize properties and room availability.
- **Tenants** — maintain tenant records.
- **Tenancies** — track move-in, move-out, and rental history.
- **Rent** — generate and review monthly rent records.
- **Payments** — record payments and preserve correction history.

## Design direction

The visual direction is **Evergreen / Soft Sage**, using a calm, clean interface with a green-led palette.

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

## Design resources

- [Component library](design-system/component-library-board.html)
- [Design system](design-system/design-system.md)
- [Product requirements](Landlord%20Property%20%26%20Rental%20Management%20App%20%E2%80%94%20PRD%20v0.1.md)
- [MVP summary](rental_management_mvp_summary.md)
- [Project overview](index.html)

## Repository contents

This repository currently contains product and design handoff materials, including component references, design tokens, product flows, screen inventories, and QA documentation. It does not yet contain a verified, buildable Android app or a release APK.

## Roadmap

- [x] Product requirements and MVP scope documented
- [x] Initial design system and component references prepared
- [ ] Android app implementation
- [ ] Supabase schema, migrations, and RLS policies
- [ ] End-to-end testing with two landlord accounts
- [ ] APK build and device testing
- [ ] Play Store release preparation

## Security notes

Production credentials must not be committed to this repository. Supabase service-role keys must never be embedded in the Android application. Use a publishable/anon key with correctly configured Row Level Security.

---

Built as a practical rental-management project.
