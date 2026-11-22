# Konek — Connection Quality Checker for Wi-Fi and Mobile Data


Konek is an Android (Kotlin + Jetpack Compose) application—paired with a standalone interactive browser simulator—that tells students in plain terms whether their current Wi-Fi or prepaid mobile data connection is **Good**, **Fair**, or **Poor** for a specific activity before they start an online quiz, video class, or LMS submission.

---

---

## How Konek Satisfies Communication Requirements (R1–R4)

| ID | Requirement | Measurable Target | Implementation in Konek |
|---|---|---|---|
| **R1** | Fast check result | `<= 6 seconds` in 10/10 runs | `LatencyProbe.kt` runs up to 10 lightweight `GET` requests (`300 ms` apart) inside `withTimeoutOrNull(6000L)` against `https://connectivitycheck.gstatic.com/generate_204` (fallback `https://clients3.google.com/generate_204`). Request #1 warms DNS/TCP/TLS and is excluded; remaining samples yield median latency (ms), RFC 3550 consecutive-delta jitter (ms), and failed count (`0..10`). |
| **R2** | Minimal mobile data usage | `<= 20 KB` per check | Reuses one `OkHttpClient` `ConnectionPool(2, 60s)` returning empty `HTTP 204` responses (`Cache-Control: no-store`, `followRedirects(false)`). Measures UID Rx/Tx deltas via `TrafficStats.getUidRxBytes` / `TrafficStats.getUidTxBytes`. Pre-check `NetworkReader` blocks probing (`0 KB` sent) when no validated internet is available. |
| **R3** | Vertical handoff detection & Switch Log | Recorded within `2 seconds` in >= 9/10 trials | `NetworkSwitchMonitor.kt` registers `ConnectivityManager.registerDefaultNetworkCallback` to detect `Wi-Fi ↔ Mobile data` handoffs, capture old/new IPv4 addresses and gap seconds, and emit `SwitchLogEntity` entries (`Check interrupted` / `Seamless`). Active `LatencyProbe` runs watch `probeInterrupt` and abort immediately (`ProbeOutcome.Interrupted`) so mixed-network metrics are never scored. |
| **R4** | Zero-data Hot & Cold signal meter | Updates `<= 3s`, `0` mobile data | `HotColdTracker.kt` reads local Wi-Fi RSSI / cellular RSRP (`-100 dBm .. -40 dBm`) without sending packets, maps strength to `1..10` thermal segments, remembers `strongestDbm`, and transitions between `COLD` (`< -78 dBm`), `WARM` (`-78..-66 dBm`), and `HOT` (`>= -65 dBm`). |

### Architecture Overview (MVVM + Room + Jetpack Compose)

- **UI Layer (`ui/`)**: Jetpack Compose + Material 3 screens (`OnboardingScreen`, `CheckScreen`, `MySpotsScreen`, `HotAndColdScreen`, `DetailsScreen`, `SwitchLogScreen`) driven by `KonekViewModel` and its `CheckState` finite state machine (`Idle`, `Checking`, `Result`, `NoInternet`, `NoConnection`, `Switched`, `Error`), plus a `DemoMode` switcher (`Live`, `Good 82`, `Poor 34`, `No Internet`, `Network Switch`) for live presentations.
- **Domain Layer (`domain/`)**: Pure Kotlin models (`Models.kt`), calibrated 5-activity evaluation (`ScoringEngine.kt` — calibrated so `(48 ms, 9 ms, 0 failed, -58 dBm) -> 82` and `(420 ms, 160 ms, 2 failed, -82 dBm) -> 34`, with Taglish banners), and `HotColdTracker.kt`.
- **Network Layer (`network/`)**: `NetworkReader.kt` (`ConnectivityManager`, `WifiManager`, `TelephonyManager`, `LinkProperties`), `LatencyProbe.kt` (`OkHttpClient` + `TrafficStats`), and `NetworkSwitchMonitor.kt`.
- **Data Layer (`data/`)**: Local Room SQLite database (`KonekDatabase.kt`, `SpotDao.kt`, `SwitchLogDao.kt`, `KonekRepository.kt`) pre-populated with spots (`Main Building` — *Library corner*, *3rd floor lobby*, *Room 304* — and `Boarding house` spots) and 3 sample Switch Log entries, plus per-activity spot ranking and dynamic `RoomNetworkAdvice` (Wi-Fi vs. Mobile data).

---

## Koni Mascot Assets (GIF & PNG Pipeline Replacing Rive)


- **Shared & Web Simulator Assets**: `assets/koni/` (10 files)
- **Android Bundled Assets**: `app/src/main/assets/koni/` (10 files, loaded via `file:///android_asset/koni/...`)
- **Android Drawables**: `app/src/main/res/drawable/koni_app_icon.png` and `app/src/main/res/drawable/koni_mini_logo.png`

| Asset Filename | `KoniMood` Enum | Screen Usage |
|---|---|---|
| `koni_wave.gif` | `KoniMood.WAVE` | Onboarding Step 1 (`Hi, I’m Koni!`) & Check (Idle) |
| `koni_checking.gif` | `KoniMood.CHECKING` | Onboarding Step 2 & Checking (5-dot probe) |
| `koni_good.gif` | `KoniMood.GOOD` | Result screen (Good score, e.g., `82`) |
| `koni_fair.gif` | `KoniMood.FAIR` | Result screen (Fair score) |
| `koni_poor.gif` | `KoniMood.POOR` | Result screen (Poor score, e.g., `34`) |
| `koni_no_internet.gif` | `KoniMood.NO_INTERNET` | Connected without internet (`Connected ka, pero walang internet`) |
| `koni_switched.gif` | `KoniMood.SWITCHED` | Check interrupted by handoff (`Nag-switch ang network mo`) |
| `koni_hot_cold.gif` | `KoniMood.HOT_COLD` | Zero-data Hot & Cold signal meter |
| `koni_app_icon.png` / `koni_mini_logo.png` | `KoniMood.MINI_LOGO` | Launcher icon & top-left Konek header badge |

- **Android rendering (`KoniAvatar.kt`)**: Uses Coil (`coil-compose` + `coil-gif` `2.7.0`) with `ImageDecoderDecoder.Factory()` on Android 9+ (API 28+) and `GifDecoder.Factory()` on Android 8.0–8.1 (API 26–27), automatically falling back to a matching Compose `Canvas` illustration in Android Studio Previews (`LocalInspectionMode`) or while loading/on error.
- **Web simulator rendering (`web-preview/index.html`)**: Loads `../assets/koni/<name>.gif` and `../assets/koni/koni_app_icon.png` with automatic `onerror` animated inline SVG fallbacks so every screen renders cleanly even offline or before assets are placed.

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
│       │   ├── assets/koni/                       # Animated GIF/PNG Koni mascot assets (10 files)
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
│       │       └── values/{strings.xml,themes.xml}
│           └── ScoringAndTrackerTest.kt
├── assets/koni/                                   # Shared GIF/PNG Koni assets (used by web-preview)
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/{gradle-wrapper.jar,gradle-wrapper.properties}
├── web-preview/
│   └── index.html                                 # Self-contained interactive phone simulator
├── build.gradle.kts
├── gradle.properties
├── gradlew / gradlew.bat
├── settings.gradle.kts
└── README.md
```

---

## Build & Run Instructions (Android Studio)

- **Requirements**: Android Studio (Ladybug or newer), JDK 17, Android SDK 35 (`minSdk = 26`, `targetSdk = 35`), Gradle `8.10.2`, AGP `8.7.3`, Kotlin `2.0.21`.

1. Open the cloned `konek` folder in Android Studio (**File > Open...**) and let Gradle sync complete.
2. Connect an Android 8.0+ device (with USB debugging) or start an Android Emulator, then click **Run** (`app`).
3. **Optional Permissions**: On Onboarding Step 3 (*Before we start*), you can grant `READ_PHONE_STATE` (shows `LTE`/`5G`) and `ACCESS_FINE_LOCATION` (shows Wi-Fi SSID), or tap **Maybe later** (`Wi-Fi name` safely shows `Hidden (needs Location)` while signal strength and probes still work).
4. **Command-line builds & unit tests**:

```powershell
# Run JUnit 4 domain tests (ScoringEngine + HotColdTracker + ranking/advice)
.\gradlew.bat testDebugUnitTest

# Build debug APK
.\gradlew.bat assembleDebug
```

---

## Running the Interactive Web Simulator (`web-preview/index.html`)

`web-preview/index.html` requires **no build step, Node server, or bundler**.

1. Open `web-preview/index.html` directly in Chrome, Edge, or Firefox (double-click the file, or run a quick local static server from the repo root so relative paths resolve cleanly):
   ```powershell
   python -m http.server 8080
   # Then open http://localhost:8080/web-preview/index.html
   ```
2. **Desktop Demo Console** (right panel outside the phone bezel) provides:
   - **Scenario Triggers**: `Live Browser Probe` (real browser `fetch()` latency & RFC 3550 jitter check with warm-up request #1 excluded), `Demo: Good (82)`, `Demo: Poor (34)`, `Demo: No Internet`, `Demo: Network Switch`, and `Reset Onboarding`.
   - **1-Click Jump Grid**: Jump straight to any of the mockup screens (Onboarding 1–3, Check Idle, Checking 5-dot, Result Good 82, Result Poor 34, No Internet, Switch Interrupted, Save Spot Sheet, My Spots, Hot & Cold Meter, Connection Details, and Switch Log).
   - **Interactive Controls**: Drag the Hot & Cold dBm slider (`-100` to `-40 dBm`) or start `Auto-walk demo`, toggle optional permissions (`Hidden (needs Location)` vs. SSID), and save spots dynamically into `My Spots`.
