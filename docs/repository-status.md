# Repository Status

## Available
- Product requirements and MVP planning documentation.
- Provisional Evergreen / Soft Sage design direction.
- CI workflow for repository checks.
- Conditional Android debug build job, activated when Gradle source is present.
- Manual/tag-triggered Android release workflow.

## Not yet available
- Kotlin Android application source.
- Gradle wrapper and Android module.
- Supabase SQL migrations or deployed schema.
- Verified authentication, RLS, rent, and payment implementation.
- Debug or release APK.
- Signed Android App Bundle (AAB).

## Release policy
Do not publish a versioned app release until an Android build has succeeded and the APK has been installed and tested on a real device or emulator. Do not add signing credentials or service-role keys to the repository.
