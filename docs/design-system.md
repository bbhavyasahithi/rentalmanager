# RentalManager Design System — Revision r3

## Status
Provisional design refinement. Token definitions and component specimen source are included in the original design package. Browser rendering and native Compose validation were not completed; no visual render pass is claimed.

## Design principles
1. Operational clarity over decoration.
2. Keep property, room, tenant, and billing context attached to records.
3. Derived state is read-only.
4. Every money movement is traceable.
5. Errors are recoverable.
6. Access is enforced below the UI; visual filtering is not a substitute for RLS.

## Visual direction
Evergreen `#155C4E` on Soft Sage `#F4F7F5`, white surfaces, deep evergreen text, and low-noise borders. Use semantic success, warning, danger, and info colors only where meaningful.

## Typography and layout
- Android system sans / Roboto as provisional native baseline.
- Type scale: 12 caption, 14 body/label, 16 body-large/title-small, 20 title, 24 headline, 29 display (sp).
- 4dp spacing base: 4/8/12/16/24/32/40/48.
- Mobile content gutters: 16dp.
- Main action height: 48dp; form field height: 56dp.
- Keep system font scaling enabled and currency values readable.

## Component system
Use Material 3 primitives with semantic app tokens. Component anatomy, variants, and state contracts belong in the component reference documentation.

## Navigation
Four primary destinations: Dashboard, Properties, Tenants, and Rent. Use icon plus short label in the Android bottom NavigationBar until an icon-only pattern is explicitly approved.

## Accessibility
- Minimum 48dp interactive targets.
- Persistent labels; placeholders are supplementary.
- Errors adjacent to invalid fields and announced semantically.
- Status communicated with text as well as color.
- Support system font scaling and TalkBack semantics.
- Native focus order and contrast still require testing.

## Platform mapping
Material 3 / Jetpack Compose mappings are provisional until dependency versions are selected and native previews are run.
