# Konek — Connection Quality Checker for Wi-Fi and Mobile Data


Konek is a production Android application built with **Kotlin**, **Jetpack Compose**, **Room**, **OkHttp**, and **Rive** that tells students in plain terms whether their current Wi-Fi or prepaid mobile data connection is **Good**, **Fair**, or **Poor** for a specific activity before they start an online quiz, video class, or LMS submission.

---

---

## How Konek Satisfies Communication Requirements (R1–R4)

| ID | Requirement | Measurable Target | Implementation in Konek |
|---|---|---|---|
| **R1** | Fast check result | `<= 6 seconds` in 10/10 runs | `LatencyProbe.kt` runs up to 10 lightweight `GET` requests (`300 ms` apart) inside `withTimeoutOrNull(6000L)` against `https://connectivitycheck.gstatic.com/generate_204` (fallback `https://clients3.google.com/generate_204`). Emits live `ProbeStep(completedRequests, totalRequests, lastRttMs, rttHistory)` after each request to drive the real-time RTT sparkline while excluding Request #1 warm-up RTT from final median latency (ms) and RFC 3550 consecutive-delta jitter (ms). |
| **R2** | Minimal mobile data usage | `<= 20 KB` per check | Reuses one `OkHttpClient` `ConnectionPool(2, 60s)` returning empty `HTTP 204` responses (`Cache-Control: no-store`, `followRedirects(false)`). Measures UID Rx/Tx deltas via `TrafficStats.getUidRxBytes` / `TrafficStats.getUidTxBytes`. Pre-check `NetworkReader` blocks probing (`0 KB` sent) when offline or when Wi-Fi lacks validated internet. |
| **R3** | Vertical handoff detection & Switch Log | Recorded within `2 seconds` in >= 9/10 trials | `NetworkSwitchMonitor.kt` registers `ConnectivityManager.registerDefaultNetworkCallback` to detect `Wi-Fi ↔ Mobile data` handoffs, capture old/new IPv4 addresses (`linkProperties.linkAddresses`) and gap seconds, and persist `SwitchLogEntity` entries (`Check interrupted` / `Seamless`). Active `LatencyProbe` runs watch `probeInterrupt` and abort immediately (`ProbeOutcome.Interrupted`) so mixed-network metrics are never scored. |
| **R4** | Zero-data Hot & Cold signal meter | Updates `<= 3s`, `0` mobile data | `HotColdTracker.kt` polls live Wi-Fi RSSI / cellular RSRP every `1.0s` without sending network packets, mapping `-100 dBm .. -40 dBm` to `1..10` thermal segments, continuous `normalizedSignalLevel` (`0f..100f`), live `SignalTrend` (`STRONGER`, `WEAKER`, `STEADY`), `isNewPeak` haptic pulses, and `COLD` (`< -78 dBm`), `WARM` (`-78..-66 dBm`), and `HOT` (`>= -65 dBm`) states. |

---

## Architecture & Production Features (MVVM + Room v2 + Jetpack Compose + Rive)

- **UI Layer (`ui/`)**:
  - **Screens**: `OnboardingScreen.kt` (3-step pager + runtime permission launcher for `READ_PHONE_STATE` and `ACCESS_FINE_LOCATION`), `CheckScreen.kt` (Idle, Checking with live **RTT bar sparkline**, Result with circular score arc gauge & 5-activity breakdown, `NoInternet`, `NoConnection`, `Switched`, and `SaveSpotBottomSheet`), `MySpotsScreen.kt`, `HotAndColdScreen.kt`, `DetailsScreen.kt`, and `SwitchLogScreen.kt`.
  - **ViewModel (`KonekViewModel.kt`)**: Manages the `CheckState` finite state machine (`Idle`, `Checking`, `Result`, `NoInternet`, `NoConnection`, `Switched`, `Error`), persists last real check metrics and onboarding state in `SharedPreferences`, and coordinates live 1.0s radio polling in Hot & Cold mode.
  - **Production UX Polish**: Tabular numerals (`fontFeatureSettings = "tnum"`) across all live telemetry readouts, tactile haptic feedback (`LocalHapticFeedback`) on interactions and signal peaks, clean production empty states (*"No saved spots yet"*, *"No checks yet"*, *"No network switches yet"*, *"No active signal"*), inline one-tap permission grant chips on `DetailsScreen`, and an **App & Data** settings card (*Permissions*, *Replay onboarding*, *Clear saved spots*, *Clear switch log*).
- **Domain Layer (`domain/`)**:
  - `Models.kt`: Domain models (`ActivityType`, `ConnectionGrade`, `ProbeMetrics`, `NetworkSnapshot`, `CheckEvaluation`, `ThermalLevel`, `SignalTrend`, `HotColdState`, `SavedSpotEntity`, `SwitchLogEntity`, `RoomNetworkAdvice`) and relative date/time formatters (`formatRelativeTimestamp`, `formatDayGroup`, `startOfTodayEpochMs`).
  - `ScoringEngine.kt`: Evaluates 5 student activities (*Messaging*, *Online quiz*, *Video call*, *Mobile games*, *Submit a file (estimate)*) and computes a calibrated `0..100` score (e.g., `48 ms, 9 ms jitter, 0/10 failed, -58 dBm` → **82**; `420 ms, 160 ms jitter, 2/10 failed, -82 dBm` → **34**) with Taglish guidance banners.
  - `HotColdTracker.kt`: Stateful zero-data signal strength tracker computing segments, peak dBm, `SignalTrend`, `isNewPeak`, and `normalizedSignalLevel`.
- **Network Layer (`network/`)**:
  - `NetworkReader.kt`: Reads active transport, validated internet capability, Wi-Fi RSSI/band/link speed/standard/SSID, cellular network type/RSRP, IPv4 address, and `hasLocationPermission()` / `hasPhonePermission()`.
  - `LatencyProbe.kt` & `NetworkSwitchMonitor.kt`: Shared OkHttp connection-pooled HTTP 204 probing with `ProbeStep` progress emission and real-time vertical handoff detection.
- **Data Layer (`data/`, Room Database v2)**:
  - `KonekDatabase.kt` (`@Database(version = 2)`, `.fallbackToDestructiveMigration()`): Starts with a clean, empty production SQLite database (`konek.db`) with zero pre-populated fake rows.
  - `SpotDao.kt`, `SwitchLogDao.kt`, `KonekRepository.kt`: Supports upserting spots keyed by `(buildingName, spotName, networkType)`, ranking spots per building for any selected `ActivityType`, computing dynamic `RoomNetworkAdvice` whenever a room has both Wi-Fi and Mobile data measurements, counting today's switches via `observeCountSince(startOfTodayEpochMs())`, and clearing saved spots or switch logs.

---


Koni is powered by the official **Rive Android runtime** (`app.rive:rive-android:9.12.0` initialized via `androidx.startup.InitializationProvider` in `AndroidManifest.xml`) paired with a 60fps Jetpack Compose vector animation fallback in `KoniAvatar.kt`:

- **Contract (`KoniRiveContract` in `KoniAvatar.kt`)**:
  - **Raw Resource**: `app/src/main/res/raw/koni.riv` (`RAW_RESOURCE_NAME = "koni"`)
  - **Artboard**: `Koni` (`ARTBOARD_NAME = "Koni"`)
  - **State Machine**: `KoniStateMachine` (`STATE_MACHINE_NAME = "KoniStateMachine"`)
  - **Inputs**:
    - `mood` (`Number 0..7`: `0`=Wave, `1`=Checking, `2`=Good, `3`=Fair, `4`=Poor, `5`=NoInternet, `6`=Switched, `7`=HotCold)
    - `signalLevel` (`Number 0..100`: continuous normalized signal strength from `HotColdTracker`)
    - `probeProgress` (`Number 0..100`: live HTTPS probe progress during Checking)
    - `tap` (`Trigger`: fired with haptic feedback when the user taps Koni)
- **Bundled Rive Binary & Source Files**:
  - `app/src/main/res/raw/koni.riv` (`9.1 KB`, compiled & signed Rive runtime binary, verified with `0` errors / `0` warnings) is live and bundled with the app. At runtime, `KoniAvatar` automatically mounts `RiveAnimationView` and binds live telemetry to `KoniStateMachine`.
  - `rive/koni/scene.rml` (Rive CLI `1.10.0` RML source) and `rive/koni/koni.rev` (editable Rive Editor file) are tracked in the repository.
  - Inside Android Studio `@Preview` (`LocalInspectionMode`)—or as a resilient fallback—`KoniAvatar` renders a built-in 60fps Jetpack Compose animated Koni with breathing, natural periodic blinking, waving, rising `z Z` sleep glyphs, signal-reactive concentric ripples, and tap squash-and-stretch physics.
- **Rive CLI Commands**:
  ```powershell
  # Live preview of rive/koni/scene.rml
  rive rive/koni

  # Verify RML source (0 errors / 0 warnings)
  rive rive/koni --verify

  # Publish compiled koni.riv to app/src/main/res/raw/ and update koni.rev
  rive rive/koni --publish --output-dir=../../app/src/main/res/raw --rev=koni.rev
  ```

---

## Project Structure

```text
konek/
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   │   ├── MainActivity.kt
│       │   │   ├── data/
│       │   │   │   ├── KonekDatabase.kt
│       │   │   │   ├── KonekRepository.kt
│       │   │   │   ├── SpotDao.kt
│       │   │   │   └── SwitchLogDao.kt
│       │   │   ├── domain/
│       │   │   │   ├── HotColdTracker.kt
│       │   │   │   ├── Models.kt
│       │   │   │   └── ScoringEngine.kt
│       │   │   ├── network/
│       │   │   │   ├── LatencyProbe.kt
│       │   │   │   ├── NetworkReader.kt
│       │   │   │   └── NetworkSwitchMonitor.kt
│       │   │   └── ui/
│       │   │       ├── KonekViewModel.kt
│       │   │       ├── components/KoniAvatar.kt
│       │   │       ├── screens/
│       │   │       │   ├── CheckScreen.kt
│       │   │       │   ├── DetailsScreen.kt
│       │   │       │   ├── HotAndColdScreen.kt
│       │   │       │   ├── MySpotsScreen.kt
│       │   │       │   ├── OnboardingScreen.kt
│       │   │       │   └── SwitchLogScreen.kt
│       │   │       └── theme/
│       │   │           ├── Color.kt
│       │   │           ├── Theme.kt
│       │   │           └── Type.kt
│       │   └── res/
│       │       ├── drawable/{koni_app_icon.png,koni_mini_logo.png}
│       │       ├── raw/koni.riv                   # Bundled 9.1 KB interactive Rive state machine
│       │       └── values/{strings.xml,themes.xml}
│           └── ScoringAndTrackerTest.kt
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/{gradle-wrapper.jar,gradle-wrapper.properties}
├── rive/
│   └── koni/
│       ├── rive.yaml
│       ├── scene.rml                              # Rive CLI 1.10.0 RML source (8 moods + TapBounceRig)
│       └── koni.rev                               # Editable Rive Editor project file
├── web-preview/
│   └── index.html                                 # Interactive browser preview
├── build.gradle.kts
├── gradle.properties
├── gradlew / gradlew.bat
├── settings.gradle.kts
└── README.md
```

---

## Build & Run Instructions (Android Studio / Gradle)

- **Requirements**: Android Studio (Ladybug or newer), JDK 17+ (or Android Studio JBR 21), Android SDK 35 (`minSdk = 26`, `targetSdk = 35`), Gradle `8.10.2`, AGP `8.7.3`, Kotlin `2.0.21`.

1. Open the cloned `konek` folder in Android Studio (**File > Open...**) and allow Gradle sync to complete.
2. Connect an Android 8.0+ phone (with USB debugging enabled) or launch an Android Emulator, then click **Run** (`app`).
3. **Optional Permissions**: On Onboarding Step 3 (*Before we start*)—or anytime from **Details > Grant permission**—grant `READ_PHONE_STATE` (shows `LTE`/`5G`) and `ACCESS_FINE_LOCATION` (shows Wi-Fi SSID). Core signal readings (`RSSI`/`RSRP`) and HTTPS probes work even without optional permissions.
4. **Command-line unit tests & debug APK build**:

```powershell
# Run JUnit 4 unit tests and assemble the debug APK
.\gradlew.bat testDebugUnitTest assembleDebug
```
