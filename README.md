# Android Dynamic Island

A native Android Dynamic Island application built with **Kotlin** and **Jetpack Compose**. The island appears as a pill-shaped overlay near the top of the screen and expands into interactive views for music, calls, charging, volume, screen recording, voice recording, notifications, and timers.

This is a real, installable Android application — not a concept or static demo. It includes a centralized event-management architecture, a floating overlay service, automated CI builds, and a complete companion UI.

## Features

| Feature | Description |
|---|---|
| **Music playback** | Detects active media sessions; shows artwork, title, artist, progress, and play/pause/next/prev controls |
| **Calls** | Incoming call and ongoing call state with caller info, duration, and decline button |
| **Charging** | Real battery/charger state via `BatteryManager` broadcasts (charging, disconnected, full, low) |
| **Volume** | System volume level indicator via `AudioManager` |
| **Screen recording** | App-owned recording session indicator with duration |
| **Voice recording** | Microphone recording indicator with elapsed time (requires `RECORD_AUDIO`) |
| **Notifications** | Notification listener integration (requires user-granted notification access) |
| **Timers** | Countdown timer and stopwatch with progress and completion |

## Companion UI

The app includes a full companion interface:

1. **Dashboard** — current island event and alert-category status
2. **Preview** — simulate events to see the island respond
3. **Feature management** — test each feature and grant required permissions
4. **System Alerts** — organized alert categories (Battery, Media, Calls, Notifications, Recording, Timers, System events)
5. **Permissions** — grant overlay, notification access, microphone, and phone state
6. **Settings** — show/hide island and toggle animations
7. **About** — version and known limitations

## Technical Architecture

- **EventManager** — centralized, prioritized event queue. All features publish `IslandEvent`s; the island displays the highest-priority active event and resumes the next one when an event ends (e.g., music resumes after a call).
- **IslandService** — foreground service with `TYPE_APPLICATION_OVERLAY` window, rendering the island via Jetpack Compose.
- **Feature managers** — `ChargingManager`, `VolumeManager`, `CallManager`, `MusicManager`, `ScreenRecordManager`, `VoiceRecordManager`, `NotificationListener`, `TimerManager`.
- **IslandOverlay** — Compose UI with collapsed pill and expanded card states, spring-based transitions.
- **IslandFeatureController** — shared manager instances between the overlay service and companion UI.

## Minimum and Supported Android Versions

- **minSdk**: 26 (Android 8.0)
- **targetSdk**: 35 (Android 15)
- **Compile SDK**: 35

## Installation

### From the debug APK

1. Download `app-debug.apk` from the [GitHub Actions artifacts](../../actions) or build locally.
2. Transfer the APK to your device and open it to install.
3. Grant **Display over other apps** permission when prompted.
4. Launch the app and tap **Start island** (or enable from Settings).

### Build from source

```bash
# Requires Android SDK, Gradle, JDK 17+
export ANDROID_HOME=$HOME/android-sdk
./gradlew :app:assembleDebug
```

The debug APK is output to `app/build/outputs/apk/debug/app-debug.apk`.

## Permission Setup

| Permission | Why it's needed | How to grant |
|---|---|---|
| Display over other apps | Required for the floating island overlay | Settings → Apps → Special app access → Display over other apps |
| Notification access | Read notifications for the island | Settings → Notifications → Special app access → Notification access |
| Microphone | Voice recording indicator | App prompts at runtime |
| Phone state | Call detection | App prompts at runtime |

No permission is granted silently — each is requested with a clear explanation.

## GitHub Actions

CI runs on every push to `main`, pull request, and manual dispatch:

1. Checks out the repository
2. Sets up JDK 17 and the Android SDK
3. Accepts Android SDK licenses
4. Builds the debug APK (`./gradlew :app:assembleDebug`)
5. Runs unit tests (`:app:testDebugUnitTest`)
6. Runs lint (`:app:lintDebug`)
7. Uploads the APK as a downloadable workflow artifact

## Known Limitations

- Android does not expose third-party call, media-session, or recording state to arbitrary apps. Only this app's own sessions are reported (e.g., voice recording started in this app).
- System-wide screen recording by other apps or the quick-settings tile cannot be detected; only app-owned recording is shown.
- Notification access must be explicitly granted by the user in Settings.
- Overlay permission must be granted to show the island outside the app.
- Volume-change callbacks require API 28+; on older devices volume updates are best-effort.

## Roadmap

- Real MediaSessionController music binding (currently a stub)
- App-owned screen recording via MediaProjection
- Stopwatch lap times
- Island position and size customization
