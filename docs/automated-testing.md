# Android automated testing

RentalManager uses a layered testing strategy:

- **JUnit** for pure Kotlin business-rule tests.
- **Jetpack Compose UI testing** for screen and interaction assertions.
- **Maestro** for black-box, end-to-end user journeys.
- **GitHub Actions** to run the test suite on pushes and pull requests.

## Current automated coverage

The first instrumented smoke test covers the currently implemented journey:

1. Launch the app and verify the dashboard.
2. Open Properties.
3. Create a property.
4. Open its details.
5. Verify its initial room.
6. Add another room.
7. Verify the room count and vacant state.

The app currently stores property and room data in process memory. These tests do not prove persistence across app restarts or backend correctness.

## Run Compose UI tests locally

Open the project in Android Studio, start an API 35+ emulator, then run:

```powershell
.gradlew.bat :app:connectedDebugAndroidTest
```

## Run Maestro locally

Install Maestro using the official installation guide: https://maestro.mobile.dev/getting-started/installing-maestro

Start an Android emulator, build and install the debug app, then run:

```powershell
gradle :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
maestro test .maestro
```

The debug application ID is `com.rental.app.debug`.

## Supabase database tests

The repository includes a local Supabase configuration in `supabase/config.toml`. Docker is required to run the database suite locally.

```bash
supabase start -x studio,imgproxy,edge-runtime,logflare,vector
supabase db reset --local
supabase test db --local
```

The reset applies every migration to a clean local Supabase database. The pgTAP suite then runs every `*.test.sql` file under `supabase/tests/`, including row-level security, payment, dashboard, document-storage and financial constraint regressions. These commands use local containers only; they do not connect to or modify a hosted Supabase project.

## CI

GitHub Actions runs the Supabase migration and pgTAP suite in a dedicated job, alongside Android unit tests, emulator-based Compose UI tests, the debug APK build and Maestro journeys. The pgTAP console output, Android test reports and debug APK are uploaded as artifacts for 14 days.

Maestro flow files are kept in `.maestro/`; a local Maestro CLI installation is required to run them. We do not require Maestro Cloud credentials.
