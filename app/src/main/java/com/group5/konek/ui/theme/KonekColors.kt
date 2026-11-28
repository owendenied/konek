package com.group5.konek.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Konek "Signal field" palette. Every screen reads color from [KonekTheme.colors]
 * (never raw hex) so the light and dark schemes stay correct.
 *
 * - `background` / `surface` / `surfaceHigh`: tonal layers, no borders needed between them.
 * - `ink` / `muted`: text on any neutral layer (muted is >= 4.5:1 on background in both schemes).
 * - Grade triads (`good`, `fair`, `poor`): the strong hue for marks and icons, a `*Field` for
 *   full-bleed verdict panels, and an `on*Field` for text placed on that field.
 * - `cold` / `hot`: the thermal pair used by Hot and Cold and signal meters.
 */
@Immutable
data class KonekColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val outline: Color,
    val ink: Color,
    val muted: Color,
    val primary: Color,
    val onPrimary: Color,
    /** Orange for text/links on background or surface (>= 4.5:1). */
    val primaryText: Color,
    val primaryField: Color,
    val onPrimaryField: Color,
    val inverse: Color,
    val onInverse: Color,
    val good: Color,
    val goodField: Color,
    val onGoodField: Color,
    val fair: Color,
    val fairField: Color,
    val onFairField: Color,
    val poor: Color,
    val poorField: Color,
    val onPoorField: Color,
    val cold: Color,
    val coldField: Color,
    val hot: Color,
    val hotField: Color,
    val scrim: Color
)

val KonekLightColors = KonekColors(
    isDark = false,
    background = Color(0xFFF4F2ED),
    surface = Color(0xFFFFFFFF),
    surfaceHigh = Color(0xFFEAE6DE),
    outline = Color(0xFFDCD6CB),
    ink = Color(0xFF12161D),
    muted = Color(0xFF5A6270),
    primary = Color(0xFFEA6F2E),
    onPrimary = Color(0xFF1A0F08),
    primaryText = Color(0xFFA84A16),
    primaryField = Color(0xFFFFE2D1),
    onPrimaryField = Color(0xFF6B2A08),
    inverse = Color(0xFF12161D),
    onInverse = Color(0xFFF4F2ED),
    good = Color(0xFF17855A),
    goodField = Color(0xFFD5F2E3),
    onGoodField = Color(0xFF0B4D33),
    fair = Color(0xFFA86A0C),
    fairField = Color(0xFFFCEBC4),
    onFairField = Color(0xFF5C3A04),
    poor = Color(0xFFC9402E),
    poorField = Color(0xFFFBDCD5),
    onPoorField = Color(0xFF6E1C11),
    cold = Color(0xFF4D8FD1),
    coldField = Color(0xFFDCEBF8),
    hot = Color(0xFFEA6F2E),
    hotField = Color(0xFFFBDCC6),
    scrim = Color(0x6612161D)
)

val KonekDarkColors = KonekColors(
    isDark = true,
    background = Color(0xFF0E1116),
    surface = Color(0xFF171B22),
    surfaceHigh = Color(0xFF222833),
    outline = Color(0xFF2E3541),
    ink = Color(0xFFF1EEE7),
    muted = Color(0xFFA0A8B6),
    primary = Color(0xFFFF8B4D),
    onPrimary = Color(0xFF1A0F08),
    primaryText = Color(0xFFFF9E6A),
    primaryField = Color(0xFF4A220C),
    onPrimaryField = Color(0xFFFFD5BD),
    inverse = Color(0xFFF1EEE7),
    onInverse = Color(0xFF12161D),
    good = Color(0xFF4CD495),
    goodField = Color(0xFF123A29),
    onGoodField = Color(0xFFB8F3D6),
    fair = Color(0xFFF2B544),
    fairField = Color(0xFF3D2C0B),
    onFairField = Color(0xFFFBE2AE),
    poor = Color(0xFFFF7B67),
    poorField = Color(0xFF45180F),
    onPoorField = Color(0xFFFFD0C7),
    cold = Color(0xFF7DB6EE),
    coldField = Color(0xFF15283D),
    hot = Color(0xFFFF8B4D),
    hotField = Color(0xFF47230F),
    scrim = Color(0x99000000)
)

val LocalKonekColors = staticCompositionLocalOf { KonekLightColors }
