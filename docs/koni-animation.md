# Koni animation

Koni is the round mascot on the Check, Result and Hot and Cold screens. It is a Rive animation with a state machine that the app drives from Kotlin. If the Rive file cannot load, the app draws an equivalent Compose version instead.

## Files

| File | What it is |
|---|---|
| `rive/koni/scene.rml` | Source of the animation, written in Rive Markup Language (RML) |
| `rive/koni/rive.yaml` | Rive CLI project file (log paths under `rive/koni/build/`, which is git-ignored) |
| `rive/koni/koni.rev` | Rive Editor backup, written on publish. It can be opened in the Rive editor. |
| `app/src/main/res/raw/koni.riv` | Compiled runtime file the app loads (about 9.6 KB) |
| `app/src/main/java/app/konek/ui/components/KoniAvatar.kt` | Binds the state machine and holds the Compose fallback |

## Artboard

One artboard, `Koni`, 512 x 512. Everything is centered on (256, 256). From back to front:

1. `AuraShape`: a 428 px circle behind Koni at 0.28 opacity. Each mood timeline keys its color.
2. `PulseRing1` to `PulseRing3`: rings that pulse during Checking and Hot and Cold.
3. A soft ground shadow.
4. The body, a 276 px circle, with the forehead highlight and the waving arm.
5. The face: eye sets (open, closed, happy crescents), switched eyebrows, cheeks and six mouths. Each mood shows one set and hides the rest through opacity.
6. The sleep glyphs ("z Z") for Poor and No internet.
7. `TapHitArea`, an invisible circle for the tap listener.

The body sits inside `TapBounceRig` > `CharacterMoveNode`. The mood timelines move `CharacterMoveNode` and the tap timeline moves `TapBounceRig`, so a tap bounce plays on top of any mood.

The aura is translucent on purpose. The Android view is created with `isOpaque = false`, so the screen's own background shows through the aura in both light and dark themes.

## State machine

`KoniStateMachine` has two layers.

`BaseMoodLayer` goes from Any State to one of eight looping timelines when `mood` equals its index, with a 160 ms blend.

`TapReactionLayer` idles on `Timeline_TapIdle` and plays `Timeline_TapBounce` (24 frames at 60 fps) each time `tap` fires, then returns to idle.

### Inputs

| Input | Type | Range | Set from |
|---|---|---|---|
| `mood` | Number | 0 to 7 | `KoniMood.riveMoodIndex` |
| `signalLevel` | Number | 0 to 100, default 75 | `HotColdTracker`: -100 to -40 dBm mapped to 0 to 100 |
| `probeProgress` | Number | 0 to 100 | Share of the 10 probe requests finished |
| `tap` | Trigger | | Tapping Koni, with a light haptic |

`signalLevel` and `probeProgress` are declared and kept up to date by the app, but the current Rive timelines do not read them yet. The Compose fallback does: it draws a progress arc from `probeProgress` and scales the signal rings with `signalLevel`.

### Moods

| `mood` | `KoniMood` | Timeline | Look |
|---|---|---|---|
| 0 | `WAVE` | `Timeline_Wave` | Peach, smiling, waving arm. Idle screen. |
| 1 | `CHECKING` | `Timeline_Checking` | Peach, eyes closed, breathing, pulse rings while the probe runs |
| 2 | `GOOD` | `Timeline_Good` | Mint, happy crescent eyes, bouncing |
| 3 | `FAIR` | `Timeline_Fair` | Yellow, neutral mouth, slow sway |
| 4 | `POOR` | `Timeline_Poor` | Coral, sleepy, floating "z Z" |
| 5 | `NO_INTERNET` | `Timeline_NoInternet` | Lavender, sad, slow sigh |
| 6 | `SWITCHED` | `Timeline_Switched` | Yellow, raised brow, puzzled tilt. Shown when a network switch stops a check. |
| 7 | `HOT_COLD` | `Timeline_HotCold` | Warm peach with signal rings. Hot and Cold screen. |

`KoniMood.MINI_LOGO` also maps to 0, but it never uses Rive. It is the small static badge in the top bar.

## How `KoniAvatar.kt` binds it

The names live in `KoniRiveContract`: resource `koni`, artboard `Koni`, state machine `KoniStateMachine`, and the four input names.

1. `KoniAvatar` looks up the raw resource `koni` by name with `getIdentifier`.
2. If it exists, it creates a `RiveAnimationView` inside `AndroidView` with `isOpaque = false`, `Fit.CONTAIN` and autoplay, then sets `mood`, `signalLevel` and `probeProgress`. The same three values are set again on every recomposition.
3. A tap calls `fireState(KoniStateMachine, "tap")`. The view itself is not clickable; Compose handles the click, the press scale and the haptic.
4. If loading or setting an input throws, `KoniAvatar` flags the failure and switches to `KoniAnimatedVectorRig`.

The Compose rig (`KoniAnimatedVectorRig`) is also used in Android Studio previews (`LocalInspectionMode`) and in Paparazzi snapshot tests, since neither can run the Rive native runtime. It uses the same palette and expressions, and its aura alpha (0.24 to 0.30) matches the 0.28 opacity in the Rive file.

The Rive runtime (`app.rive:rive-android`) is started by `androidx.startup` through the `RiveInitializer` entry in `AndroidManifest.xml`.

## Rive CLI

Run these from the repository root with the Rive CLI installed.

```sh
# Live preview of rive/koni/scene.rml
rive rive/koni

# Check the RML for errors and warnings
rive rive/koni --verify

# Compile to app/src/main/res/raw/koni.riv and update rive/koni/koni.rev
rive rive/koni --publish --output-dir=../../app/src/main/res/raw --rev=koni.rev
```

`--output-dir` is relative to `rive/koni/`. After publishing, rebuild the app; no Kotlin change is needed as long as the artboard, state machine and input names stay the same.
