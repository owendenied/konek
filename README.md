<img src="docs/brand/koni_app_icon.png" width="72" align="right" alt="Konek app icon">

# Konek

Konek tells you, before you start, whether your Wi-Fi or mobile data is Good, Fair or Poor for what you are about to do. A check takes about 5 seconds and uses under 20 KB.

[![Android CI](https://github.com/owendenied/konek/actions/workflows/android.yml/badge.svg)](https://github.com/owendenied/konek/actions/workflows/android.yml)
![minSdk 26](https://img.shields.io/badge/minSdk-26-3DDC84?logo=android&logoColor=white)
![targetSdk 35](https://img.shields.io/badge/targetSdk-35-3DDC84?logo=android&logoColor=white)
![Kotlin 2.0.21](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white)

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/check.png" width="200" alt="Check screen with the activity picker"><br>Pick an activity</td>
    <td align="center"><img src="docs/screenshots/result.png" width="200" alt="Result screen showing Good for your online quiz, 90 out of 100"><br>Get a verdict</td>
    <td align="center"><img src="docs/screenshots/hot-and-cold.png" width="200" alt="Hot and Cold signal meter at -43 dBm"><br>Find a stronger spot</td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/switch-log.png" width="200" alt="Switch log listing Wi-Fi and mobile data handoffs"><br>Switch log</td>
    <td align="center"><img src="docs/screenshots/test-lab.png" width="200" alt="Test lab showing 10 of 10 checks under 6 seconds and under 20 KB"><br>Test lab</td>
    <td align="center"><img src="docs/screenshots/dark-result.png" width="200" alt="Result screen in the dark theme"><br>Dark theme</td>
  </tr>
</table>

Screenshots from a TECNO CN7c running Android 16.

## What it does

Speed test apps answer "how fast is this connection?" and spend megabytes doing it. Konek answers a narrower question: "will my video call, online quiz or upload work here, right now?" You pick the activity, tap Check, and get a plain answer such as "Good for your online quiz", a score from 0 to 100, and a grade for each of the five activities. The check costs a few kilobytes, so it is cheap to run on prepaid mobile data.

## Features

- Checks for five activities: messaging, online quiz, video call, mobile games and uploading a file.
- A result screen with the verdict, a 0 to 100 score, the measured latency, jitter and lost requests, and a short explainer for each number.
- Clear states for airplane mode, radios off, no internet (including captive portals), a network switch during a check, and errors. When the phone is offline, nothing is sent.
- Spots: save a result under a building and spot name, see spots ranked for the chosen activity, and get advice when a spot was measured on both Wi-Fi and mobile data.
- History: every check grouped by day, with filters, a score trend chart and CSV export.
- Network tab: live Wi-Fi and mobile readings that use no data (RSSI, band, link speed, network type, RSRP, IP address).
- Hot and Cold: a signal meter that uses no data, for walking toward a better spot.
- Switch log: every change between Wi-Fi and mobile data, with old and new IP and the gap.
- Test lab: run 5, 10 or 20 checks back to back and see how many met the time and data targets, with a shareable CSV report.
- A Quick Settings tile and a launcher shortcut that start a check from outside the app.
- Light and dark themes, and Koni, an animated mascot that reacts to the result.

## How a check works

`LatencyProbe` sends 10 HTTPS `GET` requests, 300 ms apart, to `https://connectivitycheck.gstatic.com/generate_204`. If the first request fails it switches to `https://clients3.google.com/generate_204`. Each request has a 2 second timeout and the whole check is capped at 6 seconds.

The first request opens DNS, TCP and TLS, so it is treated as a warm-up and left out of the statistics. From the remaining samples Konek takes the median round-trip time as latency, the mean difference between consecutive round trips as jitter (a simplified form of the RFC 3550 idea), and the number of failed requests as loss. `ScoringEngine` grades each activity against its own thresholds; a video call needs 150 ms or less with 40 ms jitter or less and no loss to be Good, while messaging tolerates 250 ms. The upload grade is marked as an estimate because Konek does not run a bandwidth test.

Konek measures the data each check uses. It reads `TrafficStats.getUidRxBytes` and `getUidTxBytes` for its own UID before and after the probe and stores the difference. If the phone reports `TrafficStats.UNSUPPORTED`, a fixed estimate is used instead.

A check stays under 20 KB because each reply is an empty `HTTP 204`. One shared `OkHttpClient` keeps the connection pooled (`ConnectionPool(2, 60s)`), sends `Cache-Control: no-store` and does not follow redirects. On the test phone, a check on a fresh connection used 10.2 KB including the TLS handshake, and checks that reused the connection used about 5 KB.

### Hot and Cold

Hot and Cold reads the radio every second and sends nothing. Wi-Fi RSSI comes from `WifiManager.connectionInfo`, and mobile RSRP comes from the SIM that carries mobile data. `HotColdTracker` maps -100 to -40 dBm onto a 10-segment meter, labels the reading Cold (below -78 dBm), Warm (-78 to -66 dBm) or Hot (-65 dBm and up), shows whether the signal is getting stronger or weaker, and gives a short haptic pulse at a new peak.

### Handoff detection

`NetworkSwitchMonitor` listens with `ConnectivityManager.registerDefaultNetworkCallback` while the app is open. It logs only real transport changes (Wi-Fi to mobile data or back), with the old and new network, the old and new IP address, and the gap between losing one network and gaining the other. If a check is running when the network changes, the probe cancels the request in flight and the check ends without a score, so numbers from two different networks are never mixed. Its switch log entry is marked "Check interrupted". A switch with no measurable gap is marked "Seamless".

## Performance targets and measured results

Konek has four performance targets. They were measured on a TECNO CN7c running Android 16 (API 36), over adb, on 2026-11-28 and 2026-11-29. The method, raw data and screenshots for every number are in [`evidence/RESULTS.md`](evidence/RESULTS.md).

| | Target | Measured on the device | Verdict |
|---|---|---|---|
| R1 | Result in 6 s or less, 10 of 10 checks | Wi-Fi 10/10 (median 3170.5 ms, max 3203 ms). Mobile LTE 10/10 (median 3880 ms, max 5265 ms). | Pass |
| R2 | 20 KB or less per check | Wi-Fi 10/10 (mean 5.57 KB, max 10.2 KB). Mobile 10/10 (mean 4.47 KB, max 6.5 KB). Kernel counters read 45.1 KB for the mobile run, against 44.7 KB in the app. | Pass |
| R3 | Handoff logged within 2 s in at least 9 of 10 trials | Measured from Android's default-network change: Wi-Fi to mobile 10/10 (35 to 82 ms), mobile to Wi-Fi 10/10 (11 to 37 ms before Android's own log line, because Konek reacts to the callback first). A check running during a switch stopped after 1111 ms, marked INTERRUPTED and not scored. | Pass |
| R4 | Hot and Cold updates within 3 s and uses no data | No data: 0 bytes in and out over 63 s on Wi-Fi and 61 s on LTE. Update rate: failed as first measured (the reading stayed the same for up to 56.5 s). After the fix, 20 of 20 paired samples over 61.4 s matched Android's own RSSI, and the counters again read 0 bytes. | Pass after fix |

Timed from the adb command instead of Android's switch, mobile to Wi-Fi reads 2774 to 3034 ms, because Android takes about 3 seconds to bring Wi-Fi up and validate it before making it the default. `RESULTS.md` covers this and the tests that still need someone to walk with the phone.

## Architecture

Konek is a single-activity Compose app using MVVM. Screens observe `StateFlow`s from one `KonekViewModel`, which calls into three lower layers.

```text
ui/        Compose screens, components, theme          observe StateFlow
  └─ KonekViewModel   check state machine, Test lab runner, Hot and Cold loop
domain/    ScoringEngine, HotColdTracker, models       plain Kotlin, unit tested
network/   NetworkReader, LatencyProbe, NetworkSwitchMonitor
data/      Room database (spots, switch log, check history), repository, CSV export
system/    Quick Settings tile
```

A check runs like this: `NetworkReader` takes a snapshot that uses no data and stops early if the phone is offline. `LatencyProbe` runs the 10 requests and reports progress after each one. `ScoringEngine` grades the result. The ViewModel writes a row to `check_history` and moves the screen to the result.

The Room database is at version 3, with the schema exported to `app/schemas/`. It starts empty.

## Tech stack

| | Version |
|---|---|
| Kotlin | 2.0.21 (KSP 2.0.21-1.0.27) |
| Android Gradle Plugin | 8.7.3, Gradle 8.14.3 |
| Jetpack Compose | BOM 2024.10.01, Material 3, Navigation Compose 2.8.4 |
| Lifecycle | 2.8.7 |
| Room | 2.6.1 |
| OkHttp | 4.12.0 |
| Kotlin Coroutines | 1.9.0 |
| Rive Android | 9.12.0 |
| Paparazzi | 1.3.5 |
| JUnit | 4.13.2 |

Versions are managed in [`gradle/libs.versions.toml`](gradle/libs.versions.toml).

## Permissions and privacy

All data stays on the phone. There are no accounts, no server and no analytics. `android:allowBackup="false"` keeps app data out of Android cloud backup. Data leaves the device only when you tap Share or Export.

| Permission | Used for | If denied |
|---|---|---|
| `INTERNET` | The HTTPS probe | Granted at install |
| `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE` | Active network, validation, IP address, network callbacks, Wi-Fi RSSI, band and link speed | Granted at install |
| `READ_PHONE_STATE` (optional) | Mobile network type (LTE, 5G) and the mobile data setting | The network type row shows a "Grant permission" chip. Checks, scoring, RSRP on Android 10+ and Hot and Cold still work. |
| `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` (optional) | Android shows the Wi-Fi name only with location. On Android 8 and 9, mobile signal also needs it. | The Wi-Fi name row shows a "Grant permission" chip. On Android 8 and 9 mobile signal may show N/A. |

Onboarding asks for the optional permissions once and can be skipped with "Maybe later". They can be granted later from the Network tab.

## Build and run

You need Android Studio with Android SDK 35. The Gradle daemon is pinned to JDK 21 in `gradle/gradle-daemon-jvm.properties`; if JDK 21 is missing, Gradle downloads it through the Foojay resolver.

1. Clone the repository and open the folder in Android Studio (File > Open). Let Gradle sync.
2. Build a debug APK:

   ```sh
   ./gradlew assembleDebug
   ```

   On Windows use `gradlew.bat`. The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.
3. Install it on a phone running Android 8.0 or later with USB debugging on:

   ```sh
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

Use a real phone. The emulator has no Wi-Fi or cellular radio, so signal readings, handoffs and data counters do not behave like a device.

## Tests

```sh
# JVM unit tests (scoring, Hot and Cold, spot ranking, Test lab math, history summary, CSV, tile text).
# Also renders the Paparazzi snapshots without comparing them.
./gradlew testDebugUnitTest

# Compare every screen with the recorded images in app/src/test/snapshots/images
./gradlew verifyPaparazziDebug

# Record the images again after an intended UI change
./gradlew recordPaparazziDebug
```

The Paparazzi tests cover the main screens in light and dark themes. CI runs `testDebugUnitTest` and `assembleDebug` on every push and pull request to `main` and uploads the debug APK. Snapshot comparison runs locally only, since font rendering differs between operating systems.

## Project structure

```text
konek/
├── .github/workflows/android.yml   CI: unit tests and debug APK
├── app/
│   ├── build.gradle.kts
│   ├── schemas/app.konek.data.KonekDatabase/   exported Room schema
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/app/konek/
│       │   │   ├── MainActivity.kt
│       │   │   ├── data/      KonekDatabase, DAOs, KonekRepository, ShareHelpers
│       │   │   ├── domain/    ScoringEngine, HotColdTracker, History, Trials, Models
│       │   │   ├── network/   NetworkReader, LatencyProbe, NetworkSwitchMonitor
│       │   │   ├── system/    KonekTileService
│       │   │   └── ui/        KonekViewModel, LaunchRequests, components/, screens/, theme/
│       │   └── res/           drawables, fonts, raw/koni.riv, xml/shortcuts.xml
│       └── test/
│           ├── java/app/konek/       unit tests and Paparazzi snapshot tests
│           └── snapshots/images/     recorded snapshots
├── docs/
│   ├── brand/                app icon
│   ├── screenshots/          README screenshots
│   └── koni-animation.md     how the mascot is built in Rive
├── evidence/                 device test results, raw data and screenshots
├── gradle/                   version catalog, daemon JVM settings, wrapper
├── rive/koni/                Rive source for the mascot (scene.rml, koni.rev)
├── DESIGN.md                 design system
└── build.gradle.kts, settings.gradle.kts, gradle.properties, gradlew, gradlew.bat
```

## Design and mascot

The UI follows the "Signal field" design system in [`DESIGN.md`](DESIGN.md): the grade fills a full-width color panel, surfaces are tonal with no borders, each screen has one primary action, and both themes follow the system setting.

Koni is a Rive animation with an eight-mood state machine and a Compose fallback. [`docs/koni-animation.md`](docs/koni-animation.md) covers the RML source, the state machine inputs and the Rive CLI commands to preview and publish it.
