# Konek: Connection Quality Checker for Wi-Fi and Mobile Data


Konek is an Android app built with **Kotlin**, **Jetpack Compose**, **Room**, **OkHttp**, and **Rive**. It tells students in plain terms whether their current Wi-Fi or prepaid mobile data connection is **Good**, **Fair**, or **Poor** for a specific activity, before they start an online quiz, a video class, or an LMS submission.

---

---

## What the App Does

Konek has four tabs in a Material 3 bottom navigation bar: **Check**, **Spots**, **History**, and **Network**.

| Where | Feature |
|---|---|
| **Check** | Pick one of five activities (Chat, Quiz, Video, Games, Upload) and tap Check. In about 5 seconds Konek shows a verdict for that activity ("Good for your online quiz"), a score from 0 to 100, Good / Fair / Poor for all five activities, and the measured latency, jitter, and lost requests. **What do these numbers mean?** opens a sheet that explains the metrics. The share button sends a plain-text summary through the Android share sheet. Recovery states cover No connection (airplane mode, radios off, no signal), No internet (not validated, or a captive portal), Network switched, and Error. |
| **Spots** | Save a Fair or Good result under a building and spot name. Spots are ranked per building for the chosen activity (grade, then score, then latency). When a spot was measured on both networks, an advice card says whether Wi-Fi or mobile data is better there. |
| **History** | Every check where the probe ran (finished, interrupted, no internet, error), with its duration and KB used. The list is grouped by day and has filters (All, Wi-Fi, Mobile data, Trials), summary tiles, a score trend chart, delete and clear, and **CSV export** through the share sheet. Trial rows are left out of the summary. |
| **Network** | Live readings that use no data (Wi-Fi RSSI, band, link speed, standard, and SSID, the mobile network type and RSRP, and the IP address), the last check, the **Switch log**, the **Test lab**, optional-permission chips, and App & data settings (replay onboarding, clear spots, switch log, or history). |
| **Hot and Cold** | Opened from Result or Spots. A signal meter that uses no data and polls every 1 s while you walk. |
| **Test lab** | Network > Test lab runs 5, 10, or 20 checks back to back. It reports the R1 (6 s or less) and R2 (20 KB or less) pass counts, the median, fastest, and slowest time, the average and highest KB, and a per-trial table. **Share report** sends a CSV file and a text summary. |
| **Outside the app** | A **Quick Settings tile** shows the current connection ("Wi-Fi · -58 dBm", "Mobile · LTE", "Offline") and starts a check when tapped. A static **launcher shortcut** ("Check connection") does the same. |

---

## How Konek Meets the Communication Requirements (R1 to R4)

| ID | Requirement | Measurable Target | Implementation in Konek |
|---|---|---|---|
| **R1** | Fast check result | `<= 6 seconds` in 10/10 runs | `LatencyProbe.kt` sends up to 10 HTTPS `GET` requests `300 ms` apart inside `withTimeoutOrNull(6000L)` to `https://connectivitycheck.gstatic.com/generate_204`, with `https://clients3.google.com/generate_204` as the fallback if request 1 fails. Each request has a `2 s` call timeout. Request 1 warms up DNS, TCP, and TLS and is left out of the median latency and jitter. Each check's duration is measured on `SystemClock.elapsedRealtime()` and stored in `check_history.durationMs`. The **Test lab** counts R1 passes, and a failed check never passes. |
| **R2** | Minimal mobile data usage | `<= 20 KB` per check | One shared `OkHttpClient` with `ConnectionPool(2, 60s)`, `Cache-Control: no-store`, and `followRedirects(false)`, expecting empty `HTTP 204` replies. Data used is the `TrafficStats.getUidRxBytes` + `getUidTxBytes` change for Konek's UID across the probe. If the phone reports `TrafficStats.UNSUPPORTED`, a fixed estimate is used instead. The `NetworkReader` pre-check sends nothing (`0 KB`) when the phone is offline or the network is not validated. The value is stored as `check_history.dataUsedKb`, and the Test lab counts R2 passes. |
| **R3** | Vertical handoff detection and Switch Log | Recorded within `2 seconds` in >= 9/10 trials | `NetworkSwitchMonitor.kt` uses `ConnectivityManager.registerDefaultNetworkCallback` while the app runs. Only a change of transport (`Wi-Fi ↔ Mobile data`) is logged, with the old and new network, the old and new IP (`LinkProperties.linkAddresses`), the gap in seconds (`onLost` to `onAvailable`, 0.1 s resolution), and a badge (`Check interrupted` or `Seamless`) in `switch_logs`. A running probe watches `probeInterrupt`, cancels the call in flight, and returns `ProbeOutcome.Interrupted`, so metrics from two networks are never scored. |
| **R4** | Hot and Cold signal meter with no data use | Updates `<= 3s`, `0` mobile data | `KonekViewModel` polls `NetworkReader` every `1.0 s` and sends no packets. Wi-Fi RSSI comes from `WifiManager.connectionInfo`, and cellular RSRP comes from the SIM that carries mobile data. `HotColdTracker.kt` maps RSSI or RSRP from `-100 dBm .. -40 dBm` to `1..10` segments and `0..100` for Koni. It tracks `SignalTrend` (±2 dB) and the session peak (`isNewPeak` haptic pulse), and it classifies `COLD` (`< -78 dBm`), `WARM` (`-78..-66 dBm`), and `HOT` (`>= -65 dBm`). |

Measurement notes: jitter is the mean absolute difference between consecutive round-trip times. This is a simplified form of the RFC 3550 idea and not RTP's smoothed estimator. The *Submit a file* grade is an estimate, because Konek does not run a bandwidth test (to save prepaid data).

---

## Testing on a Real Phone

We tested Konek on 2026-11-28 to 2026-11-29 on a **TECNO CN7c** running **Android 16 (API 36)**. The phone used a home router (2.4 GHz, later 5 GHz, both Wi-Fi 6) and dual SIM (Globe and Smart, LTE, with mobile data on Smart and a weak signal). It stayed still on a desk, and the tests were driven and logged over adb. The raw numbers, the method for each test, and every CSV, log, and screenshot are in [`evidence/RESULTS.md`](evidence/RESULTS.md).

| Req | Result on the test phone | Verdict |
|---|---|---|
| **R1** | Wi-Fi 10/10 within 6 s (median 3170.5 ms, slowest 3203 ms). Mobile data 10/10 (median 3880 ms, slowest 5265 ms). | Pass |
| **R2** | Wi-Fi 10/10 at 20 KB or less (mean 5.57 KB, highest 10.2 KB). Mobile data 10/10 (mean 4.47 KB, highest 6.5 KB). Android's per-app counter read 45.1 KB for the mobile run, against 44.7 KB in the app. | Pass |
| **R3** | 20/20 switches logged within 82 ms of Android's default-network switch. A check that ran into a switch stopped at 1111 ms, marked INTERRUPTED and not scored. | Pass |
| **R4** zero data | 0 bytes in and out for Konek's UID over about 60 s on Wi-Fi and 60 s on LTE. | Pass |
| **R4** update rate | Failed as first measured. On Wi-Fi the meter stayed at -47 dBm for 56.5 s while Android's RSSI changed 12 times. The cause was the copy of `WifiInfo` inside `NetworkCapabilities`, which Android re-sends only when the signal level changes. RSSI is now read from `WifiManager.connectionInfo` on each poll. | Fixed in code, retest pending |

The device test also found these problems. Each one is fixed in code, and none has been retested on the phone yet:

- On a dual-SIM phone, RSRP was read from the default (voice) SIM instead of the data SIM.
- The History header counted trial rows ("25 checks") while the list hid them.
- A saved spot showed the time it was saved instead of the time of the check.
- The Quick Settings tile used a Wi-Fi glyph and looked like the system Wi-Fi tile on phones that hide tile labels. It now uses a gauge icon.
- Tapping the tile during a Test lab run moved the app to the Check tab. The screen now changes only when a check actually starts.

Not run yet: the walking parts of the Hot and Cold test, the grade accuracy test with real video calls and uploads, a captive portal, "Maybe later" in onboarding, and a stopwatch cross-check of the check time.

---

## Architecture (MVVM + Room v3 + Jetpack Compose + Rive)

- **UI layer (`ui/`)**
  - `MainActivity.kt`: the single activity. It holds the launch splash, onboarding, the 4-tab `NavigationBar`, Hot and Cold, and the Switch log and Test lab sub-screens. It handles the `konek.start_check` extra from the tile and shortcut (`LaunchRequests.kt`), and it changes the screen only when a check actually starts.
  - Screens: `CheckScreen.kt` + `screens/check/` (`CheckIdleChecking.kt`, `CheckResult.kt`, `MetricsExplainer.kt`, `CheckRecoveryStates.kt`, `SaveSpotSheet.kt`, `CheckParts.kt`), `MySpotsScreen.kt`, `HistoryScreen.kt`, `DetailsScreen.kt` (the **Network** tab), `SwitchLogScreen.kt`, `TrialsScreen.kt` (Test lab), `HotAndColdScreen.kt`, `OnboardingScreen.kt` (3 pages and the runtime request for `READ_PHONE_STATE` and `ACCESS_FINE_LOCATION`), and `LaunchSplashScreen.kt`.
  - `KonekViewModel.kt`: the `CheckState` machine (`Idle`, `Checking`, `Result`, `NoInternet`, `NoConnection`, `Switched`, `Error`), the trial runner (`TrialState`: `Idle` → `Running` → `Done`, trials 1.5 s apart), the 1 s Hot and Cold loop, the history and spot flows, and SharedPreferences for onboarding and the last check. A saved spot keeps the time of the check it came from.
  - Components and theme: `components/KonekUi.kt`, `components/KonekMotion.kt`, `components/KoniAvatar.kt`, `theme/KonekColors.kt`, `theme/Theme.kt`, `theme/Type.kt`.
- **Domain layer (`domain/`)**
  - `ScoringEngine.kt`: grades the five activities (*Messaging*, *Online quiz*, *Video call*, *Mobile games*, *Submit a file (estimate)*) and computes the score from 0 to 100. Calibration examples: `48 ms, 9 ms jitter, 0/10 lost, -58 dBm` gives **82**, and `420 ms, 160 ms, 2/10, -82 dBm` gives **34**. It also writes the short Taglish banners.
  - `HotColdTracker.kt`, `Models.kt` (activities, grades, `ProbeMetrics`, `NetworkSnapshot`, entities, date helpers), `History.kt` (`CheckRecordEntity`, `CheckOutcome`, `HistorySummary`, which leaves trial rows out), and `Trials.kt` (`Requirements` with R1 = 6000 ms and R2 = 20 KB, plus `TrialSummary` and `TrialMath`).
- **Network layer (`network/`)**: `NetworkReader.kt` builds a snapshot that uses no data from ConnectivityManager, WifiManager (`connectionInfo` for RSSI, band, link speed, and standard), and a TelephonyManager bound to the active data subscription. `LatencyProbe.kt` and `NetworkSwitchMonitor.kt` complete the layer.
- **Data layer (`data/`, Room database v3)**
  - `KonekDatabase.kt`: `@Database(version = 3, exportSchema = true)` with `saved_spots`, `switch_logs`, and `check_history`. `MIGRATION_2_3` adds `check_history` and keeps existing spots and switch logs. Only development databases older than v2 (`fallbackToDestructiveMigrationFrom(1)`) and downgrades are reset. The exported schema is in `app/schemas/`. The database starts empty, with no demo rows.
  - `SpotDao.kt`, `SwitchLogDao.kt`, `CheckHistoryDao.kt`, and `KonekRepository.kt` (spot upsert keyed by building + spot + network type, per-activity ranking, Wi-Fi vs mobile advice, today's switch count).
  - `ShareHelpers.kt`: RFC 4180 CSV for the history and trial reports, the result share text, and share-sheet intents. CSV files go to `cacheDir/exports/` (deleted after 24 h) and are shared through the `FileProvider` declared in the manifest.
- **System (`system/`)**: `KonekTileService.kt` (Quick Settings tile). The launcher shortcut is `res/xml/shortcuts.xml`.

---

## Design System: "Signal field"

The UI follows the light and dark **"Signal field"** design system described in [DESIGN.md](DESIGN.md). The connection grade is shown as a full-width color field. Surfaces are tonal and have no borders, and each screen has one primary action. Text uses Plus Jakarta Sans with Material type roles only, and motion respects the reduced-motion setting. Colors come only from `KonekTheme.colors`, and both themes follow the system dark mode setting.

---


Koni uses the official **Rive Android runtime** (`app.rive:rive-android:9.12.0`, started through `androidx.startup.InitializationProvider` in `AndroidManifest.xml`). `KoniAvatar.kt` also has a Jetpack Compose vector version, which is used in Android Studio previews (`LocalInspectionMode`) and whenever the Rive file cannot load.

- **Contract (`KoniRiveContract` in `KoniAvatar.kt`)**
  - Raw resource `app/src/main/res/raw/koni.riv`, artboard `Koni`, state machine `KoniStateMachine`.
  - Inputs: `mood` (Number `0..7`: `0`=Wave, `1`=Checking, `2`=Good, `3`=Fair, `4`=Poor, `5`=NoInternet, `6`=Switched, `7`=HotCold), `signalLevel` (Number `0..100`, from `HotColdTracker`), `probeProgress` (Number `0..100`, live probe progress), and `tap` (Trigger, fired with haptic feedback).
- **Source files**: `rive/koni/scene.rml` (Rive CLI RML source) and `rive/koni/koni.rev` (editable Rive Editor file), compiled to `app/src/main/res/raw/koni.riv`.
- **Rive CLI commands**
  ```powershell
  # Live preview of rive/koni/scene.rml
  rive rive/koni

  # Verify the RML source
  rive rive/koni --verify

  # Publish compiled koni.riv to app/src/main/res/raw/ and update koni.rev
  rive rive/koni --publish --output-dir=../../app/src/main/res/raw --rev=koni.rev
  ```

---

## Permissions and Data Protection

| Permission | Why | If denied |
|---|---|---|
| `INTERNET` | HTTPS probe requests | (normal permission, granted at install) |
| `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE` | Active network, validated internet, IP, network callbacks, Wi-Fi RSSI, band, and link speed | (normal permissions, granted at install) |
| `READ_PHONE_STATE` (optional) | Mobile network type (LTE / 5G) and the mobile-data switch | The Network type row shows a "Grant permission" chip. Checks, scoring, RSRP (Android 10+), and Hot and Cold still work. |
| `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` (optional) | Android only reveals the Wi-Fi SSID with location. On Android 8 and 9 the cellular dBm comes from cell info, which also needs it. | The Wi-Fi name row shows a "Grant permission" chip. On Android 8 and 9 the cellular dBm may show N/A. |

All data stays on the phone. There are no accounts, no server, and no analytics. `android:allowBackup="false"` keeps app data out of Android cloud backup. Data leaves the device only when the user taps Share or Export.

---

## Project Structure

```text
konek/
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   │   ├── MainActivity.kt
│       │   │   ├── data/      CheckHistoryDao, KonekDatabase, KonekRepository, ShareHelpers, SpotDao, SwitchLogDao
│       │   │   ├── domain/    History, HotColdTracker, Models, ScoringEngine, Trials
│       │   │   ├── network/   LatencyProbe, NetworkReader, NetworkSwitchMonitor
│       │   │   ├── system/    KonekTileService
│       │   │   └── ui/
│       │   │       ├── KonekViewModel.kt, LaunchRequests.kt
│       │   │       ├── components/  KonekMotion, KonekUi, KoniAvatar
│       │   │       ├── screens/     CheckScreen, DetailsScreen (Network tab), HistoryScreen, HotAndColdScreen,
│       │   │       │                LaunchSplashScreen, MySpotsScreen, OnboardingScreen, SwitchLogScreen, TrialsScreen
│       │   │       │   └── check/   CheckIdleChecking, CheckParts, CheckRecoveryStates, CheckResult, MetricsExplainer, SaveSpotSheet
│       │   │       └── theme/       KonekColors, Theme, Type
│       │   └── res/
│       │       ├── drawable/  koni_app_icon.png, koni_mini_logo.png, ic_tile_konek.xml, ic_shortcut_check.xml
│       │       ├── font/      Plus Jakarta Sans (5 weights)
│       │       ├── raw/koni.riv
│       │       ├── values/, values-v31/
│       │       └── xml/       shortcuts.xml, file_paths.xml
│       └── test/
│           │                            CheckScreenSnapshotTest, AppScreensSnapshotTest, ScreenSnapshotTest (Paparazzi)
│           └── snapshots/images/        recorded Paparazzi screenshots (light and dark)
├── evidence/  RESULTS.md, data/ (CSV, logs), screens/ (phone screenshots), media/ (screen recording)
├── gradle/  libs.versions.toml, gradle-daemon-jvm.properties, wrapper/
├── rive/koni/  rive.yaml, scene.rml, koni.rev
├── web-preview/index.html
└── build.gradle.kts, settings.gradle.kts, gradle.properties, gradlew, gradlew.bat
```

---

## Build, Install, and Test

- **Requirements**: Android Studio with Android SDK 35 (`minSdk = 26`, `targetSdk = 35`), AGP `8.7.3`, Kotlin `2.0.21`, and the Gradle wrapper `8.14.3`. The Gradle daemon is pinned to JDK 21 (`gradle/gradle-daemon-jvm.properties`) and is downloaded automatically if it is missing.

1. Open the cloned `konek` folder in Android Studio (**File > Open...**) and let Gradle sync.
2. Build the debug APK:
   ```powershell
   .\gradlew.bat assembleDebug
   # APK: app\build\outputs\apk\debug\app-debug.apk
   ```
3. Turn on USB debugging on an Android 8.0+ phone and install:
   ```powershell
   adb install -r app\build\outputs\apk\debug\app-debug.apk
   ```
4. **Optional permissions**: on the last onboarding page (*Before we start*), or later from **Network > Optional permissions**, grant `READ_PHONE_STATE` (LTE / 5G) and `ACCESS_FINE_LOCATION` (Wi-Fi SSID). Checks, RSSI and RSRP readings, and Hot and Cold work without them.
5. **Evidence for R1 and R2**: Network > Test lab > 10 > *Start 10 trials*, keep the screen on, then *Share report*. History > Export saves every check as CSV. Real signal, handoff, and data readings need a real phone, because the emulator has no Wi-Fi or cellular radio.

**Automated tests** (21 JVM unit tests and 51 Paparazzi screenshot tests):

```powershell
# JVM unit tests (scoring, Hot and Cold, ranking, trial math, History summary, CSV, tile text) and Paparazzi renders
.\gradlew.bat testDebugUnitTest

# Compare every screen with the recorded images in app/src/test/snapshots/images
.\gradlew.bat verifyPaparazziDebug

# Record the screenshots again after an intended UI change
.\gradlew.bat recordPaparazziDebug
```
