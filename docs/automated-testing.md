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

## CI

GitHub Actions runs unit tests, launches an Android emulator for Compose UI tests, builds the debug APK, and uploads test reports and the APK as artifacts.

Maestro flow files are kept in `.maestro/`; a local Maestro CLI installation is required to run them. We will add a hosted Maestro Cloud job only if/when a cloud account and API credentials are configured.
