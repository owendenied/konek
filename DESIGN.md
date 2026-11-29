# Konek Design System: "Signal field"

The answer to "Can I take my quiz here?" is a color field. The connection grade is not a small badge; on the result screen it fills a panel edge to edge, and Hot and Cold turns the whole screen into a thermal field. Everything else stays quiet so that field reads instantly.

Code: `ui/theme/KonekColors.kt`, `ui/theme/Theme.kt`, `ui/theme/Type.kt`, `ui/components/KonekUi.kt`, `ui/components/KonekMotion.kt`.

## Principles

1. **Verdict first.** Every result leads with a plain sentence for the activity the user picked ("Good for your online quiz"), then the number, then the evidence.
2. **One primary action per screen.** Orange 56dp pill (`KonekPrimaryButton`). Everything else is tonal (`KonekSecondaryButton`) or text.
3. **Tonal layers, no borders.** Separation comes from `background` → `surface` → `surfaceHigh` tone steps. Never wrap a card in a 1dp border. Never nest cards.
4. **Light and dark are both first-class.** Read colors only from `KonekTheme.colors` (or `MaterialTheme.colorScheme`). No raw hex in screens.
5. **Koni carries the emotion, the type carries the facts.** Koni appears once per screen at most. Copy stays plain English with a light Taglish touch in headlines and Koni lines only.

## Color (`KonekTheme.colors`)

| Token | Light | Dark | Use |
|---|---|---|---|
| background | #F4F2ED | #0E1116 | Screen |
| surface | #FFFFFF | #171B22 | Groups, tiles, sheets |
| surfaceHigh | #EAE6DE | #222833 | Tonal buttons, chips, inputs, tracks |
| ink / muted | #12161D / #5A6270 | #F1EEE7 / #A0A8B6 | Text |
| primary / onPrimary | #EA6F2E / #1A0F08 | #FF8B4D / #1A0F08 | Primary button, selection, brand |
| good · goodField · onGoodField | #17855A · #D5F2E3 · #0B4D33 | #4CD495 · #123A29 · #B8F3D6 | Good grade |
| fair · fairField · onFairField | #A86A0C · #FCEBC4 · #5C3A04 | #F2B544 · #3D2C0B · #FBE2AE | Fair grade |
| poor · poorField · onPoorField | #C9402E · #FBDCD5 · #6E1C11 | #FF7B67 · #45180F · #FFD0C7 | Poor grade |
| cold / hot (+Field) | #4D8FD1 / #EA6F2E | #7DB6EE / #FF8B4D | Thermal meter |

Helpers: `grade.tone()`, `grade.field()`, `grade.onField()`. Text on a field uses `on*Field`, never gray.

## Type (Plus Jakarta Sans, Material roles only)

display (64/48/36, ExtraBold, tabular): score and dBm numerals · headlineLarge 30: verdict sentence · headlineMedium 26: tab screen titles · headlineSmall 22: metric values · title (19/16/14): sections and rows · body (16/14/12) · label (15/13/11): buttons, chips, captions. Never set a fontSize in a screen; pick a role. Numbers that update live use `.tabular()`. Display, headline and title roles break lines balanced (`LineBreak.Heading`); use `.balanced()` for short centered or supporting copy. Keep numbers with their units and metadata on separators with `metaLine()` / `glueNumbers()` (no-break spaces), so a wrap never reads "1240" / "ms". Long text wraps rather than truncating; only very long names in single rows get `maxLines` plus an ellipsis.

## Shape and space

`KonekShape.Field` 32dp (verdict/thermal fields) · `Group` 24dp (lists, sheets) · `Tile` 18dp · `Pill` (buttons, chips). Spacing `KonekSpace` 4/8/12/16/24/32/48, gutter 20dp. Touch targets ≥ 48dp. More space above a section title (24) than below (8).

## Components (`KonekUi.kt`)

`KonekTopBar`, `KonekSectionTitle`, `KonekGroup` + `KonekListRow`, `KonekPrimaryButton`, `KonekSecondaryButton`, `KonekTextButton`, `KonekIconButton`, `GradeChip`, `KonekPill`, `KonekMetricTile`, `KonekEmptyState`, `KoniAvatar`.

## Motion (`KonekMotion.kt`)

Ease-out `cubic(0.23, 1, 0.32, 1)` for entrances and presses; ease-in-out `cubic(0.77, 0, 0.175, 1)` for on-screen morphs. Press scale 0.96 (never below 0.95). UI transitions run 160 to 240 ms. One authored moment per screen: the result's verdict field rising in, the probe bars filling, the thermal field warming. Respect `isReducedMotionEnabled()` with crossfades. No looping decoration next to the primary button.

## Navigation

Material 3 `NavigationBar`, four destinations: **Check**, **Spots**, **History**, **Network**. Sub-screens (Switch log, Test lab) get a `KonekTopBar` with back; system Back always works.

## Refused

Bordered white cards everywhere, two competing hero circles, eyebrow labels above headings, gradient text, progress rings as decoration, per-screen font sizes, hardcoded light colors.
