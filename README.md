# ChevyWear

Standalone **Wear OS 7** (`minSdk = 36`, `compileSdk = 37`, `targetSdk = 37`) watch app built with Wear Compose Material 3, Glance Wear Widgets (Remote Compose), WorkManager, and Watch Face Complications for controlling a Chevrolet / OnStar-connected vehicle through a self-hosted OnStar HTTP API server.

## Features

- **Controls**: Remote Start / Cancel Start, Lock / Unlock, and Horn + Lights / Stop Alert with 1-tap confirmation dialogs for Start and Unlock and a perimeter progress indicator while OnStar polls the vehicle.
- **Vehicle Status**: On-demand diagnostics showing fuel level & range, oil life, 2×2 tire pressure grid (PSI), and odometer.
- **Backend Settings**: Runtime-editable server URL and Bearer token persisted in DataStore, plus live `/health` + `/api/vehicles` connection test.
- **Wear OS 7 Glance Widget**: Quick **Start** (opens 1-tap confirmation dialog) and background **Lock** (expedited WorkManager) with zero background polling.
- **Watch Face Complications**:
  - **Start Silverado** (zero background polling; taps straight to the 1-tap Start confirmation dialog).
  - **Silverado Fuel** (optional fuel level complication).

## Configuration

Add your self-hosted OnStar backend URL and Bearer token to gitignored `local.properties` (or enter them directly on the watch's **Backend** settings page):

```properties
chevy.baseUrl=https://your-onstar-server.example.com
chevy.apiKey=your-bearer-token
```

`local.properties` is excluded in `.gitignore` and never committed.

## Build & Test

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```
