# Rental Management Android App — MVP Summary

## Overview
RentalManager is a landlord-facing Android application for managing properties, rooms, tenants, tenancies, monthly rent, payments, and outstanding balances.

Core workflow: **Property → Rooms → Tenant Registration → Room Assignment → Monthly Rent → Payments → Outstanding Balance → Dashboard**.

## MVP milestones

1. **Foundation & secure access:** Kotlin/Jetpack Compose setup, navigation shell, Supabase connectivity, email/password authentication, session restoration, logout, landlord identity, and Row Level Security (RLS).
2. **Property setup:** Multiple properties, rooms, room details, and availability derived from active tenancy.
3. **Tenant & occupancy:** Tenant records, room assignment, tenancy start/end dates, agreed rent, move-out, and preserved history.
4. **Rent & payments:** Monthly rent records, partial payments, payment history, and outstanding balance calculations.
5. **Dashboard:** Properties, rooms, occupancy, expected/collected/outstanding rent, month and property filters, and tenants with unpaid or partially paid rent.

## Data model
- Landlord owns properties and associated business records.
- Property contains rooms.
- Tenant is separate from Tenancy.
- Tenancy connects a tenant to a room for a period and stores agreed rent.
- Rent Record belongs to a tenancy and billing period.
- Payment belongs to a rent record.

## Core integrity rules
- Enforce landlord ownership and RLS for all landlord-owned records.
- A room cannot have overlapping active tenancies.
- Preserve tenancy history after move-out.
- Prevent duplicate rent records for the same tenancy and billing period.
- Keep payments as separate records to preserve partial-payment history.
- Calculate outstanding balance from rent due minus valid payments.

## Planned stack
Kotlin, Jetpack Compose, Material 3, Supabase Auth, PostgreSQL, and Row Level Security.

## Explicitly postponed
Advanced analytics, tenant self-service, notifications, document storage, online payment gateways, multi-currency, and nonessential automation are outside the initial MVP.

## Current implementation status
This document describes the planned MVP. It is not evidence of a completed Android application, deployed backend, or tested APK.
